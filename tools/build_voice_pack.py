#!/usr/bin/env python3
"""Generate the offline kawaii voice pack with gemini-api and encode it with FFmpeg.

Credentials stay in gemini-api's normal credential store. No secrets are read here.
API responses/original WAVs are cached under the ignored build/voice-pack directory.
"""
import argparse
import array
import base64
import concurrent.futures
import datetime
import hashlib
import io
import json
import math
from pathlib import Path
import re
import shutil
import subprocess
import sys
import threading
import time
import wave

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = ROOT / "docs/kawaii-voice-pack.json"
CACHE = ROOT / "build/voice-pack"
OUTPUT = ROOT / "app/src/main/res/raw"
STOP = threading.Event()
API_LOCK = threading.Lock()
LAST_REQUEST = 0.0
MIN_INTERVAL = 8.0


class QuotaExceeded(RuntimeError):
    pass


class RateLimited(RuntimeError):
    pass


def save_json(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, ensure_ascii=False, indent=2) + "\n")


def command(args):
    result = subprocess.run(args, capture_output=True, timeout=180)
    if result.returncode:
        # Inspect structured error codes; never echo raw request diagnostics/headers.
        for stream in (result.stderr, result.stdout):
            try:
                error = json.loads(stream)
                if error.get("status_code") in (402, 429) or error.get("error_type") == "rate_limit_error":
                    message = str(error.get("message", "")).lower()
                    if error.get("status_code") == 402 or any(s in message for s in ("per day", "daily", "depleted")):
                        STOP.set()
                        raise QuotaExceeded("API daily quota/billing limit reached; generation stopped. Resume after credits or quota reset.")
                    raise RateLimited("Temporary API rate limit; waiting 60 seconds before retrying.")
            except (ValueError, AttributeError):
                pass
        raise RuntimeError(f"{Path(args[0]).name} exited {result.returncode}")
    return result


def read_wav(data):
    with wave.open(io.BytesIO(data), "rb") as w:
        if (w.getnchannels(), w.getsampwidth()) != (1, 2):
            raise ValueError("Expected 16-bit mono WAV")
        rate = w.getframerate()
        pcm = array.array("h", w.readframes(w.getnframes()))
    if sys.byteorder != "little":
        pcm.byteswap()
    return rate, pcm


def write_wav(path, rate, pcm):
    path.parent.mkdir(parents=True, exist_ok=True)
    data = array.array("h", pcm)
    if sys.byteorder != "little":
        data.byteswap()
    with wave.open(str(path), "wb") as w:
        w.setparams((1, 2, rate, 0, "NONE", "not compressed"))
        w.writeframes(data.tobytes())


def trim(raw, dest):
    rate, pcm = read_wav(raw.read_bytes())
    # Retain quiet consonants: low threshold and a 30 ms lead / 50 ms tail.
    active = [i for i, sample in enumerate(pcm) if abs(sample) > 120]
    if not active:
        raise ValueError("Silent generated clip")
    begin = max(0, active[0] - int(rate * .03))
    end = min(len(pcm), active[-1] + int(rate * .05))
    write_wav(dest, rate, pcm[begin:end])
    return (end - begin) / rate


def audio_blocks(value):
    if isinstance(value, dict):
        if value.get("type") == "audio" and isinstance(value.get("data"), str):
            yield value
        for child in value.values():
            yield from audio_blocks(child)
    elif isinstance(value, list):
        for child in value:
            yield from audio_blocks(child)


def generate(entry, manifest, retry=0):
    global LAST_REQUEST
    if STOP.is_set():
        raise QuotaExceeded("Not requested: stopped after API quota limit")
    suffix = f"-retry{retry}" if retry else ""
    name = entry["id"] + suffix
    request = {
        "model": manifest["model"],
        "input": [{"type": "user_input", "content": [{
            "type": "text", "text": entry["text"],
            "annotations": [{"type": "speech_metadata", "style": (
                manifest["common_style"] + "\n" + entry["direction"] +
                f"\n指定のセリフだけを読み、{entry['max_seconds']}秒以内を目安に短く話す。" +
                (" もっと速いテンポで、一息で言い切る。無音の間と語尾の余韻を省く。" if retry else ""))}]
        }]}],
        "generation_config": {"speech_config": [{"voice": manifest["voice"], "language": "ja-JP"}]},
        "response_format": {"type": "audio", "mime_type": "audio/wav", "sample_rate": 24000},
        "store": False, "stream": False,
    }
    path = CACHE / f"{name}.request.json"
    wav = CACHE / f"{name}.wav"
    old = json.loads(path.read_text()) if path.exists() else None
    if wav.exists() and old == request:
        return wav
    save_json(path, request)
    for attempt in range(3):
        try:
            with API_LOCK:
                if STOP.is_set():
                    raise QuotaExceeded("Not requested: stopped after API quota limit")
                delay = MIN_INTERVAL - (time.monotonic() - LAST_REQUEST)
                if delay > 0:
                    time.sleep(delay)
                LAST_REQUEST = time.monotonic()
            result = command(["gemini-api", "generate", "--body", "@" + str(path), "--output-format", "json"])
            response = json.loads(result.stdout)
            blocks = list(audio_blocks(response))
            if not blocks:
                raise RuntimeError("No generated audio")
            wav.write_bytes(base64.b64decode(blocks[-1]["data"]))
            read_wav(wav.read_bytes())
            save_json(CACHE / f"{name}.generation.json", {
                "created_at": datetime.datetime.now(datetime.timezone.utc).isoformat(),
                "model": manifest["model"], "voice": manifest["voice"],
                "usage": response.get("usage"), "request_sha256": hashlib.sha256(path.read_bytes()).hexdigest(),
            })
            return wav
        except RateLimited:
            if attempt == 2:
                STOP.set()
                raise QuotaExceeded("API rate limit persisted after bounded retries; resume later.")
            print(f"RATE LIMIT {entry['id']}: waiting 60s", flush=True)
            time.sleep(60)
        except (RuntimeError, ValueError, subprocess.TimeoutExpired):
            if STOP.is_set():
                raise
            if attempt == 2:
                raise
            time.sleep(3 * (attempt + 1))


def encode(source, dest, seconds, max_seconds, ffmpeg):
    # Preserve pitch. Keep compression moderate and ask the model for a faster take first.
    tempo = max(1.0, seconds / (max_seconds - .035))
    if tempo > 1.85:
        raise ValueError(f"Needs excessive time compression: {tempo:.2f}x")
    staged = CACHE / (dest.stem + "-paced.wav")
    command([ffmpeg, "-hide_banner", "-loglevel", "error", "-y", "-i", str(source),
             "-af", f"atempo={tempo:.6f}", "-ar", "24000", str(staged)])
    rate, pcm = read_wav(staged.read_bytes())
    length = len(pcm) / rate
    # Analyze with padding so short countdown clips also have a full loudness window.
    analysis = subprocess.run([ffmpeg, "-hide_banner", "-y", "-i", str(staged),
        "-af", "apad=whole_dur=3,loudnorm=I=-16:TP=-1.5:LRA=7:print_format=json",
        "-f", "null", "-"], capture_output=True, text=True, timeout=60)
    if analysis.returncode:
        raise RuntimeError("Loudness analysis failed")
    match = re.search(r'\{\s*"input_i".*?\}', analysis.stderr, re.S)
    measured = json.loads(match.group()) if match else None
    if not measured or not all(math.isfinite(float(measured[k])) for k in ("input_i", "input_tp", "input_lra", "input_thresh", "target_offset")):
        raise ValueError("Invalid loudness measurements")
    norm = ("loudnorm=I=-16:TP=-1.5:LRA=7:linear=true:"
        f"measured_I={measured['input_i']}:measured_TP={measured['input_tp']}:"
        f"measured_LRA={measured['input_lra']}:measured_thresh={measured['input_thresh']}:offset={measured['target_offset']}")
    OUTPUT.mkdir(parents=True, exist_ok=True)
    command([ffmpeg, "-hide_banner", "-loglevel", "error", "-y", "-i", str(staged),
        "-af", f"apad=whole_dur=3,{norm},atrim=duration={length:.6f},afade=t=out:st={max(0,length-.008):.6f}:d=0.008",
        "-ar", "48000", "-ac", "1", "-c:a", "libopus", "-b:a", "64k", str(dest)])
    return {"source_seconds": round(seconds, 4), "seconds": round(length, 4),
        "tempo": round(tempo, 4), "measured_input_lufs": measured["input_i"],
        "sha256": hashlib.sha256(dest.read_bytes()).hexdigest(), "bytes": dest.stat().st_size}


def build_entry(entry, manifest, ffmpeg):
    existing = CACHE / (entry["id"] + ".result.json")
    dest = OUTPUT / (entry["id"] + ".ogg")
    if existing.exists() and dest.exists():
        result = json.loads(existing.read_text())
        if result.get("text") == entry["text"] and result.get("max_seconds") == entry["max_seconds"] and result.get("sha256") == hashlib.sha256(dest.read_bytes()).hexdigest():
            print(f"CACHED {entry['id']}", flush=True)
            return result
    approved = CACHE / "kw_praise_01-approved.wav"
    raw = approved if entry["id"] == "kw_praise_01" and approved.exists() else generate(entry, manifest)
    trimmed = CACHE / (entry["id"] + "-trimmed.wav")
    seconds = trim(raw, trimmed)
    if seconds / (entry["max_seconds"] - .035) > 1.6:
        retry_raw = generate(entry, manifest, retry=1)
        retry_trim = CACHE / (entry["id"] + "-retry-trimmed.wav")
        retry_seconds = trim(retry_raw, retry_trim)
        if retry_seconds < seconds:
            trimmed, seconds = retry_trim, retry_seconds
    result = encode(trimmed, dest, seconds, entry["max_seconds"], ffmpeg)
    result.update({"id": entry["id"], "text": entry["text"], "source_wav": trimmed.name,
                   "max_seconds": entry["max_seconds"]})
    save_json(CACHE / (entry["id"] + ".result.json"), result)
    print(f"OK {entry['id']}: {result['seconds']:.2f}s / {entry['max_seconds']:.2f}s ({result['tempo']:.2f}x)", flush=True)
    return result


def shutter(ffmpeg):
    rate = 24000
    pcm = array.array("h")
    # Original synthesized shutter click + short sparkle, no external sample.
    for i in range(int(.085 * rate)):
        t = i / rate
        click = math.sin(2*math.pi*(1800*t+2800*t*t)) * math.exp(-t*110)
        sparkle = sum(math.sin(2*math.pi*f*t) for f in (2400, 3600, 4800)) / 3 * math.exp(-t*70)
        pcm.append(int(14000 * (.55*click + .45*sparkle)))
    raw = CACHE / "kw_shutter-original.wav"
    write_wav(raw, rate, pcm)
    result = encode(raw, OUTPUT / "kw_shutter.ogg", len(pcm)/rate, .14, ffmpeg)
    result.update({"id": "kw_shutter", "text": None, "max_seconds": .09, "source": "original mathematical synthesis"})
    save_json(CACHE / "kw_shutter.result.json", result)
    return result


def main():
    global MIN_INTERVAL
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--ffmpeg", default=shutil.which("ffmpeg"))
    p.add_argument("--jobs", type=int, default=2)
    p.add_argument("--only", nargs="*")
    p.add_argument("--min-interval", type=float, default=8.0,
                   help="Minimum seconds between API request starts (default: 8)")
    args = p.parse_args()
    MIN_INTERVAL = max(0.0, args.min_interval)
    if not args.ffmpeg or not Path(args.ffmpeg).is_file():
        p.error("Set --ffmpeg to an installed FFmpeg binary")
    manifest = json.loads(MANIFEST.read_text())
    # The in-app preview uses exactly the readings associated with these audio files.
    save_json(ROOT / "app/src/main/assets/voice-lines.json", [
        {key: entry[key] for key in ("id", "text", "category")} for entry in manifest["clips"]
    ])
    entries = [e for e in manifest["clips"] if not args.only or e["id"] in args.only]
    CACHE.mkdir(parents=True, exist_ok=True)
    results, failures = [], []
    with concurrent.futures.ThreadPoolExecutor(max_workers=max(1,min(args.jobs,3))) as pool:
        pending = {pool.submit(build_entry, e, manifest, args.ffmpeg):e for e in entries}
        for future in concurrent.futures.as_completed(pending):
            entry = pending[future]
            try:
                results.append(future.result())
            except Exception as ex:
                failures.append({"id":entry["id"], "error":str(ex)})
                print(f"FAIL {entry['id']}: {ex}", flush=True)
    if not args.only or "kw_shutter" in args.only:
        results.append(shutter(args.ffmpeg))
    report = {"created_at": datetime.datetime.now(datetime.timezone.utc).isoformat(),
              "model":manifest["model"], "voice":manifest["voice"],
              "clips":sorted(results,key=lambda e:e["id"]), "failures":failures}
    save_json(CACHE / "report.json", report)
    if not args.only:
        save_json(ROOT / "docs/kawaii-voice-pack-report.json", report)
    print(f"Finished: {len(results)} files; {len(failures)} failures", flush=True)
    return bool(failures)


if __name__ == "__main__":
    sys.exit(main())
