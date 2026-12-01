"""Kokoro voice-over, one sentence at a time, each checked by transcribing it back."""
import json, re, sys, pathlib
import numpy as np, soundfile as sf
from kokoro import KPipeline
from faster_whisper import WhisperModel

HERE = pathlib.Path(__file__).parent
VOICE, SPEED, SR = sys.argv[1] if len(sys.argv) > 1 else "af_heart", 0.92, 24000
script = json.load(open(HERE / "script.json"))
pipe = KPipeline(lang_code="a")
whisper = WhisperModel("small.en", device="cpu", compute_type="int8")
norm = lambda s: re.sub(r"[^a-z0-9 ]", "", s.lower().replace("-", " ")).split()

def trim(a, thr=0.003, pre=int(0.04 * SR)):
    idx = np.where(np.abs(a) > thr)[0]
    return a if len(idx) == 0 else a[max(0, idx[0] - pre): min(len(a), idx[-1] + pre)]

out = HERE / "clips"; out.mkdir(exist_ok=True)
manifest = []
for scene, lines in script:
    for i, text in enumerate(lines):
        speak = text.replace("RapidRescue", "Rapid Rescue").replace("min-heap", "min heap")
        audio = np.concatenate([np.asarray(a, dtype=np.float32) for _, _, a in pipe(speak, voice=VOICE, speed=SPEED)])
        audio = trim(audio)
        path = out / f"{scene}_{i}.wav"
        sf.write(path, audio, SR)
        segs, _ = whisper.transcribe(str(path), language="en", beam_size=5)
        heard = " ".join(s.text for s in segs)
        want, got = norm(speak), norm(heard)
        missing = [w for w in want if w not in got]
        manifest.append({"scene": scene, "line": i, "text": text, "file": path.name, "dur": round(len(audio) / SR, 3),
                         "heard": heard.strip(), "missing": missing})
        print(f"{'OK ' if not missing else 'CHK'} {scene}_{i} {len(audio)/SR:5.2f}s  missing={missing}  heard='{heard.strip()}'")
json.dump(manifest, open(HERE / "manifest.json", "w"), indent=1)
