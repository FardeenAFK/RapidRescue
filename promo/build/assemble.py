"""Lays out the voice-over, cuts the app footage to match it, gets word timings,
and synthesises a soft music pad + three gentle sounds. Writes timeline.json for the HTML film."""
import json, pathlib, subprocess, re
import numpy as np, soundfile as sf
from faster_whisper import WhisperModel

P = pathlib.Path(__file__).resolve().parent
VO = P.parent / "voice"
FOOT = P.parent / "footage" / "demo-clean.mp4"
SR = 48000
man = json.load(open(VO / "manifest.json"))
scenes = []
for m in man:
    if not scenes or scenes[-1]["name"] != m["scene"]:
        scenes.append({"name": m["scene"], "lines": []})
    scenes[-1]["lines"].append(m)

# footage source ranges (seconds in demo-clean.mp4) for the walkthrough scenes
SRC = {"register": (4.4, 16.6), "queue": (19.0, 30.2), "dispatch": (30.4, 45.0),
       "fleet": (45.2, 62.8), "history": (63.0, 76.9), "stats": (77.2, 87.6)}
LEAD = {"hook": 0.7, "problem": 0.5, "reveal": 0.6, "usecase": 0.6, "inside": 0.6, "cta": 0.9}
TAIL = {"hook": 0.9, "problem": 1.2, "reveal": 0.9, "usecase": 0.9, "inside": 0.9, "cta": 3.2}
GAP = 0.38

whisper = WhisperModel("small.en", device="cpu", compute_type="int8")
t = 0.0
vo = np.zeros(int(SR * 200), dtype=np.float32)
for sc in scenes:
    name = sc["name"]
    lead = LEAD.get(name, 0.45)
    speech = sum(l["dur"] for l in sc["lines"]) + GAP * (len(sc["lines"]) - 1)
    if name in SRC:
        a, b = SRC[name]
        length = max(lead + speech + 0.9, (b - a) / 1.45)
        sc["src"] = [a, b]
        sc["speed"] = round((b - a) / length, 4)
    else:
        length = lead + speech + TAIL.get(name, 0.9)
    sc["start"], sc["end"] = round(t, 3), round(t + length, 3)
    lt = t + lead
    for l in sc["lines"]:
        audio, sr = sf.read(VO / "clips" / l["file"], dtype="float32")
        if sr != SR:
            idx = np.linspace(0, len(audio) - 1, int(len(audio) * SR / sr))
            audio = np.interp(idx, np.arange(len(audio)), audio).astype(np.float32)
        s = int(lt * SR); vo[s:s + len(audio)] += audio
        # word timings, aligned to the script's own words
        segs, _ = whisper.transcribe(str(VO / "clips" / l["file"]), language="en", word_timestamps=True)
        heard = [w for s_ in segs for w in s_.words]
        words = l["text"].split()
        if len(heard) == len(words):
            times = [(w.start, w.end) for w in heard]
        else:      # fall back: share the clip by character length
            total = sum(len(w) for w in words); acc = 0; times = []
            for w in words:
                times.append((l["dur"] * acc / total, l["dur"] * (acc + len(w)) / total)); acc += len(w)
        l["start"] = round(lt, 3)
        l["words"] = [[w, round(lt + a, 3), round(lt + b, 3)] for w, (a, b) in zip(words, times)]
        lt += l["dur"] + GAP
    t += length
TOTAL = round(t, 3)
vo = vo[:int(TOTAL * SR)]
sf.write(P / "vo.wav", vo, SR)

# ---- walkthrough footage: each scene's range retimed to fit its scene, joined into one clip
parts = []
for sc in scenes:
    if "src" not in sc: continue
    a, b = sc["src"]; out = P / f"seg_{sc['name']}.mp4"
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-ss", str(a), "-t", str(b - a), "-i", str(FOOT),
                    "-vf", f"setpts=PTS/{sc['speed']},fps=30,scale=1920:-2", "-an", "-c:v", "libx264", "-crf", "14",
                    "-preset", "medium", "-pix_fmt", "yuv420p", str(out)], check=True)
    parts.append(out)
(P / "parts.txt").write_text("".join(f"file '{p}'\n" for p in parts))
subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "concat", "-safe", "0", "-i", str(P / "parts.txt"),
                "-c", "copy", str(P / "walkthrough.mp4")], check=True)

# ---- soothing pad: slow chords, soft attack, warm partials
def note(f, dur, amp):
    n = int(dur * SR); x = np.arange(n) / SR
    env = np.minimum(1, x / 1.6) * np.minimum(1, (dur - x) / 1.8)
    tone = sum(np.sin(2 * np.pi * f * k * x + k) / (k * k) for k in (1, 2, 3))
    return (amp * env * tone).astype(np.float32)
chords = [[261.63, 329.63, 392.0, 493.88], [220.0, 261.63, 329.63, 392.0],
          [174.61, 220.0, 261.63, 329.63], [196.0, 246.94, 293.66, 392.0]]
pad = np.zeros(int(TOTAL * SR) + SR * 6, dtype=np.float32)
step = 4.8; i = 0; ct = 0.0
while ct < TOTAL + 2:
    for f in chords[i % 4]:
        seg = note(f / 2, step + 1.8, 0.05); s = int(ct * SR); pad[s:s + len(seg)] += seg[:len(pad) - s]
    sub = note(chords[i % 4][0] / 4, step + 1.8, 0.05); s = int(ct * SR); pad[s:s + len(sub)] += sub[:len(pad) - s]
    ct += step; i += 1
pad = pad[:int(TOTAL * SR)]
fade = int(3.0 * SR); pad[-fade:] *= np.linspace(1, 0, fade); pad[:int(1.5 * SR)] *= np.linspace(0, 1, int(1.5 * SR))

# ---- three gentle sounds
def whoosh(d=0.55):
    n = int(d * SR); rng = np.random.default_rng(7); x = rng.standard_normal(n).astype(np.float32)
    env = np.sin(np.pi * np.arange(n) / n) ** 2
    k = 80; y = np.convolve(x, np.ones(k) / k, mode="same")          # soft, low hiss
    return 0.35 * env * y
def tick():
    n = int(0.06 * SR); x = np.arange(n) / SR
    return (0.18 * np.sin(2 * np.pi * 1760 * x) * np.exp(-x * 70)).astype(np.float32)
def chime():
    n = int(1.8 * SR); x = np.arange(n) / SR
    return (0.16 * (np.sin(2 * np.pi * 880 * x) + 0.6 * np.sin(2 * np.pi * 1318.5 * x)) * np.exp(-x * 2.6)).astype(np.float32)
sfx = np.zeros(int(TOTAL * SR) + SR * 2, dtype=np.float32)
def put(sig, at):
    s = int(max(0, at) * SR); sfx[s:s + len(sig)] += sig[:len(sfx) - s]
cues = []
for sc in scenes[1:]:
    put(whoosh(), sc["start"] - 0.3); cues.append(["whoosh", sc["start"] - 0.3])
rev = next(s for s in scenes if s["name"] == "reveal"); put(chime(), rev["lines"][0]["start"] + 0.9); cues.append(["chime", rev["lines"][0]["start"] + 0.9])
cta = next(s for s in scenes if s["name"] == "cta"); put(chime(), cta["start"] + 0.5); cues.append(["chime", cta["start"] + 0.5])
for name in ("usecase", "inside"):
    sc = next(s for s in scenes if s["name"] == name)
    for k in range(4 if name == "usecase" else 5):
        pass   # ticks are placed by the film (word times) below
sfx = sfx[:int(TOTAL * SR)]
sf.write(P / "pad.wav", pad, SR); sf.write(P / "sfx.wav", sfx, SR)
json.dump({"total": TOTAL, "scenes": scenes, "cues": cues}, open(P / "timeline.json", "w"), indent=1)
for sc in scenes:
    print(f"{sc['name']:9s} {sc['start']:6.2f} -> {sc['end']:6.2f}  ({sc['end']-sc['start']:5.2f}s){'  speed x%.2f' % sc['speed'] if 'speed' in sc else ''}")
print("TOTAL", TOTAL)
