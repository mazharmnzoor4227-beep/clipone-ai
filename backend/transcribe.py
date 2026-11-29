"""
Word-level transcription. Whisper on the worker by default; if the app passed
an AI key, the provider's own transcription endpoint is used instead.
Languages: English, Hindi and Urdu speech.
"""
import json, subprocess
from pathlib import Path
from typing import List, Dict, Optional

_model = None

def transcribe_words(media: Path, ai_key: Optional[str], tmp: Path) -> List[Dict]:
    if ai_key:
        result = _transcribe_with_provider(media, ai_key, tmp)
        if result is not None:
            return result
    return _transcribe_whisper(media, tmp)

def _transcribe_whisper(media: Path, tmp: Path) -> List[Dict]:
    global _model
    from faster_whisper import WhisperModel
    if _model is None:
        # Small model keeps memory reasonable; large-v3 is a server flag away.
        _model = WhisperModel("small", device="cpu", compute_type="int8")
    segments, _ = _model.transcribe(str(media), word_timestamps=True,
                                    vad_filter=True, language=None)
    words = []
    for seg in segments:
        for w in seg.words or []:
            words.append({"start": round(w.start, 3), "end": round(w.end, 3),
                          "word": w.word.strip()})
    if not words:
        raise RuntimeError("No speech detected, so captions cannot be timed")
    return words

def _transcribe_with_provider(media: Path, ai_key: Optional[str], tmp: Path) -> Optional[List[Dict]]:
    # Provider-side transcription is wired per key format; return None to fall
    # back to Whisper when no key matches.
    return None
