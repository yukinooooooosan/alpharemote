#!/usr/bin/env python3
"""Check every bundled clip and optionally make a listening preview. No API calls."""
import argparse
import array
import datetime
import hashlib
import json
from pathlib import Path
import subprocess
import sys
import wave

ROOT = Path(__file__).resolve().parents[1]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--ffmpeg", default="ffmpeg")
    parser.add_argument("--ffprobe", default="ffprobe")
    parser.add_argument("--preview", type=Path)
    args = parser.parse_args()
    manifest = json.loads((ROOT / "docs/kawaii-voice-pack.json").read_text())
    report_path = ROOT / "docs/kawaii-voice-pack-report.json"
    report = json.loads(report_path.read_text())
    generated = {c["id"]: c for c in report["clips"]}
    entries = manifest["clips"] + [{"id": "kw_shutter", "text": None, "max_seconds": .09}]
    raw = ROOT / "app/src/main/res/raw"
    expected = {entry["id"] for entry in entries}
    actual = {p.stem for p in raw.glob("kw_*.ogg")}
    if expected != actual:
        raise ValueError(f"Resource mismatch: missing={sorted(expected-actual)}, extra={sorted(actual-expected)}")
    verified, preview, playlist = [], array.array("h"), []
    for entry in entries:
        path = raw / (entry["id"] + ".ogg")
        recorded = generated[entry["id"]]
        digest = hashlib.sha256(path.read_bytes()).hexdigest()
        if digest != recorded["sha256"]:
            raise ValueError("SHA-256 mismatch: " + entry["id"])
        meta = json.loads(subprocess.check_output([args.ffprobe, "-v", "error", "-show_streams",
            "-show_format", "-of", "json", str(path)], text=True))
        stream = meta["streams"][0]
        if stream["codec_name"] != "opus" or stream["channels"] != 1 or stream["sample_rate"] != "48000":
            raise ValueError("Unexpected audio encoding: " + entry["id"])
        duration = float(meta["format"]["duration"])
        if duration > entry["max_seconds"]:
            raise ValueError(f"Clip exceeds its time slot: {entry['id']} {duration} > {entry['max_seconds']}")
        data = subprocess.check_output([args.ffmpeg, "-v", "error", "-i", str(path),
            "-f", "s16le", "-ac", "1", "-ar", "24000", "-"])
        pcm = array.array("h", data)
        if sys.byteorder != "little":
            pcm.byteswap()
        if not pcm or not any(pcm):
            raise ValueError("Empty or silent audio: " + entry["id"])
        peak = max(abs(v) for v in pcm)
        if peak >= 32767:
            raise ValueError("Clipped audio: " + entry["id"])
        verified.append({"id": entry["id"], "seconds": round(duration, 4), "peak_pcm16": peak})
        if args.preview:
            playlist.append({"id": entry["id"], "text": entry["text"],
                "start_seconds": round(len(preview)/24000, 3), "seconds": round(len(pcm)/24000, 3)})
            preview.extend(pcm)
            preview.extend([0] * 12000)
    report.update({"complete": True, "speech_completed": 68, "speech_total": 68,
        "shutter_completed": True, "missing_speech": [],
        "audio_validation": {"checked_at": datetime.datetime.now(datetime.timezone.utc).isoformat(),
            "checks": ["69 cue IDs", "SHA-256", "OGG/Opus mono 48 kHz", "duration limits", "full decode", "non-silent", "no PCM clipping"],
            "clips": verified}})
    report_path.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n")
    if args.preview:
        args.preview.parent.mkdir(parents=True, exist_ok=True)
        if sys.byteorder != "little":
            preview.byteswap()
        with wave.open(str(args.preview), "wb") as w:
            w.setparams((1, 2, 24000, 0, "NONE", "not compressed"))
            w.writeframes(preview.tobytes())
        args.preview.with_suffix(".json").write_text(json.dumps(playlist, ensure_ascii=False, indent=2) + "\n")
    print(f"Verified {len(verified)} files ({sum(p.stat().st_size for p in raw.glob('kw_*.ogg')):,} bytes)")


if __name__ == "__main__":
    main()
