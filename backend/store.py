import json, os, time, threading
from pathlib import Path

_LOCK = threading.Lock()
_DB = Path(os.environ.get("CLIPONE_DB", "/data/clipone/jobs.json"))

def _load():
    if _DB.exists():
        return json.loads(_DB.read_text())
    return {}

def _save(d):
    _DB.parent.mkdir(parents=True, exist_ok=True)
    tmp = _DB.with_suffix(".tmp")
    tmp.write_text(json.dumps(d, indent=1))
    tmp.replace(_DB)

def create(job_id, spec):
    with _LOCK:
        d = _load()
        d[job_id] = {"spec": spec, "status": "queued", "step": "Queued",
                     "progress": 0, "created": time.time(), "canceled": False}
        _save(d)

def update(job_id, **kw):
    with _LOCK:
        d = _load()
        j = d.setdefault(job_id, {})
        j.update(kw)
        _save(d)

def get(job_id):
    with _LOCK:
        return _load().get(job_id)

def cancel(job_id):
    update(job_id, canceled=True)
