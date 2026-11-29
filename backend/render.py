"""
FFmpeg render: cut, normalize loudness, apply layout, burn word-timed captions
in the template style, add the 2-second hook title, export H.264 + AAC.
"""
import subprocess, json, os
from pathlib import Path
from typing import List, Dict

# Position -> ffmpeg ASS alignment (2=bottom-center, 5=center, 8=top-center)
ASS_ALIGN = {"bottom_safe": 2, "center_bottom": 2, "lower_third": 2, "center": 5}
# Frame -> safe caption margins, per the plan's safe-zone table
SAFE_MARGIN = {"yt_shorts": 220, "ig_reels": 260, "tiktok": 240, "facebook": 90, "yt_video": 60}

def export_specs(frame: str) -> Dict:
    return {
        "yt_shorts": (1080, 1920), "ig_reels": (1080, 1920), "tiktok": (1080, 1920),
        "facebook": (1080, 1080), "yt_video": (1920, 1080),
    }[frame] + (30,)

def generate_hook(text: str, max_words: int = 6) -> str:
    words = (text or "").split()
    return " ".join(words[:max_words])

def _ass_header(w: int, h: int, font: str, size: int, color: str, stroke: int) -> str:
    def ass_color(hexs: str) -> str:
        hexs = hexs.lstrip("#")
        return f"&H00{hexs[4:6]}{hexs[2:4]}{hexs[0:2]}" if len(hexs) == 6 else "&H00FFFFFF"
    return f"""[Script Info]
ScriptType: v4.00+
PlayResX: {w}
PlayResY: {h}

[V4+ Styles]
Format: Name, Fontname, Fontsize, PrimaryColour, OutlineColour, BackColour, Bold, Outline, Shadow, Alignment, MarginL, MarginR, MarginV
Style: Cap,{font},{size},{ass_color(color)},&H00000000,&H80000000,-1,{stroke},2,2,40,40,{int(h*0.06)}
"""

def _ass_events(words: List[Dict], active_color: str, base_color: str) -> str:
    lines = []
    prev_end = words[0]["start"] if words else 0
    for i, w in enumerate(words):
        nxt = words[i + 1]["start"] if i + 1 < len(words) else w["end"]
        shown = " ".join(x["word"] for x in words[max(0, i - 2):i + 3])
        colored = shown.replace(w["word"], f"{{\\c&H{_bgr(active_color)}&}}{w['word']}{{\\c&H{_bgr(base_color)}&}}", 1)
        lines.append(f"Dialogue: 0,{_ts(prev_end)},{_ts(max(w['end'], prev_end + 0.05))},Cap,,0,0,0,,{colored}")
        prev_end = max(w["end"], prev_end)
    return "\n".join(lines)

def _bgr(hexs: str) -> str:
    hexs = hexs.lstrip("#")
    return f"{hexs[4:6]}{hexs[2:4]}{hexs[0:2]}".upper()

def _ts(sec: float) -> str:
    h = int(sec // 3600); m = int(sec % 3600 // 60); s = sec % 60
    return f"{h}:{m:02d}:{s:05.2f}"

# Caption template registry (matches templates.json ids)
CAPTIONS = {
    "hormozi_bold": {"font": "Montserrat", "size": 64, "color": "#FFFFFF", "active": "#F5D90A", "stroke": 6},
    "karaoke_pop": {"font": "Poppins", "size": 56, "color": "#FFFFFF", "active": "#B8F53D", "stroke": 4},
    "clean_minimal": {"font": "Inter", "size": 44, "color": "#FFFFFF", "active": "#FFFFFF", "stroke": 2},
    "neon_glow": {"font": "Bebas Neue", "size": 72, "color": "#FFFFFF", "active": "#B8F53D", "stroke": 3},
    "roman_urdu": {"font": "Inter", "size": 50, "color": "#FFFFFF", "active": "#B8F53D", "stroke": 4},
}

def render_clip(src: Path, start: float, end: float, out_path: Path, exports,
                layout: str, caption: str, words: List[Dict], hook: str,
                remove_silence: bool, tmp: Path):
    w, h, fps = exports
    cap = CAPTIONS.get(caption, CAPTIONS["hormozi_bold"])
    ass = tmp / "subs.ass"
    header = _ass_header(w, h, cap["font"], cap["size"], cap["color"], cap["stroke"])
    body = _ass_events(words, cap["active"], cap["color"]) if words else ""
    ass.write_text(header + "[Events]\nFormat: Layer, Start, End, Style, Name, MarginL, MarginR, MarginV, Effect, Text\n" + body)

    vf = [f"scale={w}:{h}:force_original_aspect_ratio=decrease",
          f"pad={w}:{h}:(ow-iw)/2:(oh-ih)/2:color=0x0B0B10"]
    if layout in ("blur_fill",):
        vf = [f"split[a][b];[a]scale={w}:{h}:force_original_aspect_ratio=increase,crop={w}:{h},boxblur=40:5[bg];"
              f"[b]scale={w}:-2[fg];[bg][fg]overlay=(W-w)/2:(H-h)/2"]
    elif layout in ("full_video",):
        vf = [f"scale={w}:{h}:force_original_aspect_ratio=decrease",
              f"pad={w}:{h}:(ow-iw)/2:(oh-ih)/2:color=0x0B0B10"]
    vf.append(f"ass={ass}")

    hook_filter = ""
    if hook:
        hook_path = tmp / "hook.txt"
        hook_path.write_text(hook)
        hook_filter = (f",drawtext=textfile={hook_path}:fontcolor=white:fontsize={int(h*0.045)}:"
                       f"box=1:boxcolor=0x0B0B10@0.6:boxborderw=24:x=(w-text_w)/2:y=h*0.08:"
                       f"enable='between(t,0,2)'")

    dur = max(0.1, end - start)
    cmd = ["ffmpeg", "-y", "-ss", f"{start:.3f}", "-t", f"{dur:.3f}", "-i", str(src),
           "-vf", ",".join(vf) + hook_filter,
           "-af", "loudnorm=I=-14:TP=-1.5",
           "-c:v", "libx264", "-preset", "veryfast", "-crf", "20",
           "-r", str(fps), "-c:a", "aac", "-b:a", "160k", "-movflags", "+faststart",
           str(out_path)]
    res = subprocess.run(cmd, capture_output=True, text=True)
    if res.returncode != 0:
        raise RuntimeError(f"Render failed: {res.stderr[-400:]}")
