"""
One clip job, end to end. Everything here stays honest: when a step fails,
the job fails with a real error the app shows. No fake or demo clips.
"""
import json, subprocess, shutil, os
from pathlib import Path
from typing import List

import store
from downloader import fetch_source, fetch_metadata
from transcribe import transcribe_words
from scorer import score_windows, pick_clips
from render import render_clip, export_specs, generate_hook

DURATIONS = (10, 15, 30, 60)

def run_pipeline(job_id: str, work: Path, public_base: str):
    job = store.get(job_id)
    if not job:
        return
    spec = job["spec"]

    def set_step(step: str, pct: int):
        store.update(job_id, step=step, progress=pct)
        j = store.get(job_id)
        if j and j.get("canceled"):
            raise Canceled()

    class Canceled(Exception):
        pass

    out_dir = work / "out"
    out_dir.mkdir(parents=True, exist_ok=True)
    tmp = work / "tmp" / job_id
    tmp.mkdir(parents=True, exist_ok=True)

    try:
        store.update(job_id, status="running")

        # 1. Source
        set_step("Reading link", 5)
        if spec.get("file_id"):
            uploads = work / "uploads"
            src_path = uploads / f"{spec['file_id']}.mp4"
            if not src_path.exists():
                raise RuntimeError("Uploaded file is missing on the worker")
            meta = probe_duration(src_path)
        else:
            src_path, meta = fetch_source(spec["source_url"], tmp)

        # 2. Transcription with word timestamps
        set_step("Finding best moments", 20)
        words = transcribe_words(src_path, spec.get("ai_key"), tmp)
        set_step("Finding best moments", 45)

        # 3. Scoring: 2-second windows across loudness, speech energy, scene change
        windows = score_windows(src_path, meta["duration"])
        ranked = pick_clips(windows, words, spec["duration_sec"], max_clips=6)

        if not ranked:
            raise RuntimeError("No strong moments found in this source")

        # 4. Render each selected moment
        exports = export_specs(spec["frame"])
        clips = []
        total = len(ranked)
        for i, seg in enumerate(ranked):
            set_step("Editing clips", 50 + int(35 * i / total))
            clip_id = f"{job_id}_{i}"
            hook = generate_hook(seg["text"]) if spec.get("hook_title", True) else ""
            name = f"{clip_id}.mp4"
            render_clip(
                src=src_path, start=seg["start"], end=seg["end"],
                out_path=out_dir / name, exports=exports,
                layout=spec["layout"], caption=spec["caption_template"],
                words=seg["words"], hook=hook,
                remove_silence=spec.get("remove_silence", False),
                tmp=tmp,
            )
            thumb = f"{clip_id}.jpg"
            subprocess.run([
                "ffmpeg", "-y", "-ss", str(seg["start"] + 0.5), "-i", str(out_dir / name),
                "-frames:v", "1", "-q:v", "3", str(out_dir / thumb)
            ], check=True, capture_output=True)
            clips.append({
                "id": clip_id, "hook_title": hook or "Best moment",
                "duration": round(seg["end"] - seg["start"], 2),
                "score": seg["score"], "file": name, "thumb": thumb,
            })

        store.update(job_id, status="done", step="Done", progress=100, clips=clips)
    except Exception as e:
        if isinstance(e, store.__class__):  # never
            raise
        store.update(job_id, status="failed", error=str(e), step="Failed")
    finally:
        shutil.rmtree(tmp, ignore_errors=True)

def probe_duration(path: Path) -> dict:
    out = subprocess.run(
        ["ffprobe", "-v", "quiet", "-print_format", "json", "-show_format", str(path)],
        capture_output=True, text=True, check=True).stdout
    return {"duration": float(json.loads(out)["format"]["duration"])}
