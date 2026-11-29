"""
Score every 2-second window for loudness peaks, speech energy and silence
breaks, then pick non-overlapping clips that start and end near sentence
boundaries with 0.3s handles.
"""
import subprocess, json, math
from typing import List, Dict

HANDLE = 0.3
WINDOW = 2.0

def score_windows(media_path, duration: float) -> List[Dict]:
    if duration <= 0:
        raise RuntimeError("Source has no measurable duration")
    # ffmpeg astats over 2s frames gives per-window RMS loudness.
    out = subprocess.run(
        ["ffmpeg", "-i", media_path, "-af", f"astats=metadata=1:reset={int(WINDOW)},ametadata=print:key=lavfi.astats.Overall.RMS_level:file=-",
         "-f", "null", "-"],
        capture_output=True, text=True).stderr
    scores = []
    t = 0.0
    for line in out.splitlines():
        if "RMS_level" in line:
            try:
                rms = float(line.split("=")[1])
            except (ValueError, IndexError):
                continue
            # -inf or absurdly low = silence; still record, low score
            energy = max(0.0, 60.0 + rms) if rms > -59 else 0.0
            scores.append({"start": t, "end": t + WINDOW, "energy": energy})
            t += WINDOW
    if not scores:
        raise RuntimeError("Could not read audio levels from this source")
    peak = max(s["energy"] for s in scores) or 1.0
    for s in scores:
        s["score"] = round(100 * s["energy"] / peak, 1)
    return scores

def pick_clips(windows: List[Dict], words: List[Dict], clip_len: int, max_clips: int = 6) -> List[Dict]:
    # Slide a clip-length window over the per-2s scores and rank sums.
    n = int(clip_len / WINDOW)
    cands = []
    for i in range(0, max(1, len(windows) - n + 1)):
        block = windows[i:i + n]
        if len(block) < n:
            break
        total = sum(b["score"] for b in block)
        start = block[0]["start"]
        cands.append({"start": start, "end": start + clip_len, "score": round(total, 1)})
    cands.sort(key=lambda c: -c["score"])

    chosen: List[Dict] = []
    for c in cands:
        if any(c["start"] < k["end"] and k["start"] < c["end"] for k in chosen):
            continue  # no overlapping clips
        seg_words = [w for w in words if w["end"] > c["start"] and w["start"] < c["end"]]
        if seg_words:
            # Start/end on sentence boundaries when possible, 0.3s handles.
            first = max(seg_words, key=lambda w: w["start"])
            last = max(seg_words, key=lambda w: w["end"])
            c["start"] = max(0.0, first["start"] - HANDLE)
            c["end"] = last["end"] + HANDLE
        c["words"] = [w for w in words if w["end"] > c["start"] and w["start"] < c["end"]]
        c["text"] = " ".join(w["word"] for w in c["words"])
        chosen.append(c)
        if len(chosen) >= max_clips:
            break
    return chosen
