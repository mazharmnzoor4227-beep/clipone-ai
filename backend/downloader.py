"""
Fetch a permitted source with yt-dlp. This module refuses anything protected:
DRM, paywalled or private content, or extractor errors that indicate access
control. It never passes authentication, cookies, or bypass flags.
"""
import subprocess, json
from pathlib import Path
from typing import Tuple

import yt_dlp

class ProtectedSource(Exception):
    pass

def fetch_source(url: str, tmp: Path) -> Tuple[Path, dict]:
    out = tmp / "source.mp4"
    opts = {
        "outtmpl": str(out),
        "format": "best[ext=mp4]/bestvideo*+bestaudio/best",
        "noplaylist": True,
        "quiet": True,
        "noprogress": True,
        # No cookies, no auth, no postprocessors that dodge access control.
    }
    try:
        with yt_dlp.YoutubeDL(opts) as ydl:
            info = ydl.extract_info(url, download=True)
    except yt_dlp.utils.DownloadError as e:
        msg = str(e).lower()
        if any(w in msg for w in ("drm", "private", "login", "sign in", "paywall", "members", "age")):
            raise ProtectedSource(f"This source is protected or private and ClipOne will not bypass it ({e})")
        raise RuntimeError(f"Could not read that link: {e}")
    return out, {"title": info.get("title", ""), "duration": info.get("duration", 0),
                 "thumbnail": info.get("thumbnail"), "chapters": info.get("chapters")}

def fetch_metadata(url: str) -> dict:
    with yt_dlp.YoutubeDL({"quiet": True, "noplaylist": True, "skip_download": True}) as ydl:
        info = ydl.extract_info(url, download=False)
    return {"title": info.get("title"), "duration": info.get("duration"),
            "chapters": info.get("chapters"), "subtitles": list((info.get("subtitles") or {}).keys())}
