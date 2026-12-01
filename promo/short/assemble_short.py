"""30-second cut: voice timeline, sped-up app clips for five steps, soft pad and three gentle sounds."""
import json, pathlib, subprocess
import numpy as np, soundfile as sf
from faster_whisper import WhisperModel

P = pathlib.Path(__file__).resolve().parent
FOOT = P.parent / "footage" / "demo-clean.mp4"
SR = 48000
man = json.load(open(P / "voice" / "manifest.json"))
# scene: (lead before voice, total length) ; footage source range for the five app steps
PLAN = {"hook": (0.35, 4.2), "problem": (0.25, 3.5), "reveal": (0.3, 4.0), "register": (0.35, 2.9),
        "queue": (0.3, 2.8), "dispatch": (0.3, 2.8), "complete": (0.3, 4.2), "review": (0.3, 2.9), "cta": (0.35, 3.6)}
SRC = {"register": (9.5, 16.6), "queue": (19.0, 26.0), "dispatch": (30.4, 36.5),
       "complete": (49.4, 58.5), "review": (67.6, 72.5)}
whisper = WhisperModel("small.en", device="cpu", compute_type="int8")
t = 0.0; scenes = []
vo = np.zeros(int(SR * 40), dtype=np.float32)
for m in man:
    lead, length = PLAN[m["scene"]]
    audio, sr = sf.read(P / "voice" / "clips" / m["file"], dtype="float32")
    idx = np.linspace(0, len(audio) - 1, int(len(audio) * SR / sr))
    audio = np.interp(idx, np.arange(len(audio)), audio).astype(np.float32)
    s = int((t + lead) * SR); vo[s:s + len(audio)] += audio
    segs, _ = whisper.transcribe(str(P / "voice" / "clips" / m["file"]), language="en", word_timestamps=True)
    heard = [w for x in segs for w in x.words]; words = m["text"].split()
    times = [(w.start, w.end) for w in heard] if len(heard) == len(words) else \
            [(m["dur"] * i / len(words), m["dur"] * (i + 1) / len(words)) for i in range(len(words))]
    sc = {"name": m["scene"], "start": round(t, 3), "end": round(t + length, 3), "vo": round(t + lead, 3),
          "text": m["text"], "words": [[w, round(t + lead + a, 3), round(t + lead + b, 3)] for w, (a, b) in zip(words, times)]}
    if m["scene"] in SRC:
        a, b = SRC[m["scene"]]; sc["src"] = [a, b]; sc["speed"] = round((b - a) / length, 3)
    scenes.append(sc); t += length
TOTAL = round(t, 3); vo = vo[:int(TOTAL * SR)]
sf.write(P / "vo.wav", vo, SR)

parts = []
for sc in scenes:
    if "src" not in sc: continue
    a, b = sc["src"]; out = P / f"seg_{sc['name']}.mp4"
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-ss", str(a), "-t", str(b - a), "-i", str(FOOT),
                    "-vf", f"setpts=PTS/{sc['speed']},fps=30,scale=1600:-2", "-an", "-c:v", "libx264", "-crf", "14",
                    "-pix_fmt", "yuv420p", str(out)], check=True)
    parts.append(out)
(P / "parts.txt").write_text("".join(f"file '{p}'\n" for p in parts))
subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "concat", "-safe", "0", "-i", str(P / "parts.txt"), "-c", "copy",
                str(P / "steps.mp4")], check=True)

def note(f, dur, amp):
    n = int(dur * SR); x = np.arange(n) / SR
    env = np.minimum(1, x / 1.2) * np.minimum(1, (dur - x) / 1.4)
    return (amp * env * sum(np.sin(2 * np.pi * f * k * x + k) / (k * k) for k in (1, 2, 3))).astype(np.float32)
chords = [[261.63, 329.63, 392.0, 493.88], [220.0, 261.63, 329.63, 392.0], [174.61, 220.0, 261.63, 329.63], [196.0, 246.94, 293.66, 392.0]]
pad = np.zeros(int(TOTAL * SR) + SR * 6, dtype=np.float32); ct = 0.0; i = 0
while ct < TOTAL + 1:
    for f in chords[i % 4] + [chords[i % 4][0] / 2]:
        seg = note(f / 2, 3.8 + 1.4, 0.05); s = int(ct * SR); pad[s:s + len(seg)] += seg[:len(pad) - s]
    ct += 3.8; i += 1
pad = pad[:int(TOTAL * SR)]; pad[-int(2 * SR):] *= np.linspace(1, 0, int(2 * SR)); pad[:SR] *= np.linspace(0, 1, SR)
def whoosh(d=0.45):
    n = int(d * SR); x = np.random.default_rng(3).standard_normal(n).astype(np.float32)
    return 0.35 * np.sin(np.pi * np.arange(n) / n) ** 2 * np.convolve(x, np.ones(70) / 70, mode="same")
def chime():
    n = int(1.6 * SR); x = np.arange(n) / SR
    return (0.16 * (np.sin(2 * np.pi * 880 * x) + 0.6 * np.sin(2 * np.pi * 1318.5 * x)) * np.exp(-x * 2.8)).astype(np.float32)
sfx = np.zeros(int(TOTAL * SR) + SR * 2, dtype=np.float32)
def put(sig, at): s = int(max(0, at) * SR); sfx[s:s + len(sig)] += sig[:len(sfx) - s]
for sc in scenes[1:]: put(whoosh(), sc["start"] - 0.25)
put(chime(), scenes[2]["vo"] + 0.2); put(chime(), scenes[-1]["start"] + 0.4)
sf.write(P / "pad.wav", pad, SR); sf.write(P / "sfx.wav", sfx[:int(TOTAL * SR)], SR)
json.dump({"total": TOTAL, "scenes": scenes}, open(P / "timeline.json", "w"), indent=1)
for sc in scenes: print(f"{sc['name']:9s} {sc['start']:5.2f}-{sc['end']:5.2f}" + (f"  x{sc['speed']}" if "speed" in sc else ""))
print("TOTAL", TOTAL)
