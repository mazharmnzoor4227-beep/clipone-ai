"""
ClipOne AI render worker.

Responsibilities: fetch permitted-source metadata, transcribe with word
timestamps, score 2-second windows for the strongest moments, cut + reframe +
burn captions with FFmpeg, and expose job status to the app.

Rights rule (enforced here too): no DRM, paywall, private video, or platform
protection is ever bypassed. The worker downloads only what yt-dlp can fetch
from a source the user has confirmed they have permission to clip, and rejects
anything the extractor reports as protected.
"""
import os, uuid, threading, json, subprocess, shutil, math
from pathlib import Path
from typing import Optional

from fastapi import FastAPI, UploadFile, File, HTTPException, BackgroundTasks
from fastapi.responses import FileResponse
from pydantic import BaseModel

from pipeline import run_pipeline
import store

app = FastAPI(title="ClipOne AI worker", version="1.0.0")
WORK = Path(os.environ.get("CLIPONE_WORK", "/data/clipone"))
WORK.mkdir(parents=True, exist_ok=True)
PUBLIC_BASE = os.environ.get("CLIPONE_PUBLIC_BASE", "http://localhost:8000")

class JobIn(BaseModel):
    source_url: Optional[str] = None
    file_id: Optional[str] = None
    duration_sec: int
    frame: str
    layout: str
    caption_template: str
    hook_title: bool = True
    remove_silence: bool = False
    live: bool = False
    ai_key: Optional[str] = None

@app.post("/uploads")
async def upload(file: UploadFile = File(...)):
    file_id = uuid.uuid4().hex[:12]
    dst = WORK / "uploads" / f"{file_id}.mp4"
    dst.parent.mkdir(parents=True, exist_ok=True)
    with dst.open("wb") as out:
        shutil.copyfileobj(file.file, out)
    store.save_upload(file_id, str(dst))
    return {"file_id": file_id}

@app.post("/jobs")
def create_job(job: JobIn):
    if not job.source_url and not job.file_id:
        raise HTTPException(400, "source_url or file_id required")
    if job.duration_sec not in (10, 15, 30, 60):
        raise HTTPException(400, "duration must be 10, 15, 30 or 60")
    job_id = uuid.uuid4().hex[:12]
    store.create(job_id, job.dict())
    threading.Thread(target=run_pipeline, args=(job_id, WORK, PUBLIC_BASE), daemon=True).start()
    return {"job_id": job_id}

@app.get("/jobs/{job_id}")
def job_status(job_id: str):
    j = store.get(job_id)
    if not j:
        raise HTTPException(404, "no such job")
    return {
        "job_id": job_id, "status": j["status"], "step": j["step"],
        "progress": j["progress"], "error": j.get("error"),
    }

@app.get("/jobs/{job_id}/clips")
def clips(job_id: str):
    j = store.get(job_id)
    if not j:
        raise HTTPException(404, "no such job")
    return {
        "job_id": job_id,
        "clips": [
            {
                "id": c["id"], "hook_title": c["hook_title"], "duration": c["duration"],
                "score": c["score"],
                "file_url": f"{PUBLIC_BASE}/files/{c['file']}",
                "thumb_url": f"{PUBLIC_BASE}/files/{c['thumb']}" if c.get("thumb") else None,
            }
            for c in j.get("clips", [])
        ],
    }

@app.get("/files/{name}")
def files(name: str):
    p = (WORK / "out" / name).resolve()
    if WORK / "out" != p.parent or not p.exists():
        raise HTTPException(404)
    return FileResponse(p)

@app.post("/jobs/{job_id}/cancel")
def cancel(job_id: str):
    store.cancel(job_id)
    return {"ok": True}
