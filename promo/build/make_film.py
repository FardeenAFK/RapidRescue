"""Writes promo/film/index.html from timeline.json, plus the tick sounds for card pops."""
import json, pathlib, shutil
import numpy as np, soundfile as sf

B = pathlib.Path(__file__).resolve().parent
FILM = B.parent / "film"
T = json.load(open(B / "timeline.json"))
S = {s["name"]: s for s in T["scenes"]}
shutil.copy(B / "walkthrough.mp4", FILM / "walkthrough.mp4")

def word_time(scene, line, word_prefix):
    for w, a, b in S[scene]["lines"][line]["words"]:
        if w.lower().strip(",.").startswith(word_prefix.lower()):
            return a
    return S[scene]["lines"][line]["start"]

pops = {
    "uc": [word_time("usecase", 0, "ambulance"), word_time("usecase", 0, "hospital"),
           word_time("usecase", 0, "campus"), word_time("usecase", 0, "event")],
    "in": [word_time("inside", 0, "priority"), word_time("inside", 0, "linked"), word_time("inside", 0, "array"),
           word_time("inside", 0, "linear"), word_time("inside", 0, "insertion")],
}
# tick sounds on every card pop, added to the sound-effects track
SR = 48000
sfx, _ = sf.read(B / "sfx.wav", dtype="float32")
n = int(0.06 * SR); x = np.arange(n) / SR
tick = (0.2 * np.sin(2 * np.pi * 1760 * x) * np.exp(-x * 70)).astype(np.float32)
for t in pops["uc"] + pops["in"]:
    s = int(t * SR); sfx[s:s + n] += tick[:len(sfx) - s]
sf.write(B / "sfx_all.wav", sfx, SR)

data = {"T": T["total"], "S": S, "pops": pops}
html = r'''<!doctype html>
<html lang="en">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=1920, height=1080" />
<script src="https://cdn.jsdelivr.net/npm/gsap@3.15.0/dist/gsap.min.js"></script>
<style>
  @font-face { font-family:"RR Display"; font-weight:400; src: local("InterDisplay-Regular"), local("Inter Display"); }
  @font-face { font-family:"RR Display"; font-weight:500; src: local("InterDisplay-Medium"), local("Inter Display Medium"); }
  @font-face { font-family:"RR Display"; font-weight:600; src: local("InterDisplay-SemiBold"), local("Inter Display SemiBold"); }
  @font-face { font-family:"RR Display"; font-weight:700; src: local("InterDisplay-Bold"), local("Inter Display Bold"); }
  @font-face { font-family:"RR Mono"; src: local("Menlo-Regular"), local("Menlo"); }
  :root { --bg:#F5F5F7; --ink:#1D1D1F; --muted:#6E6E73; --faint:#86868B; --line:#E5E5EA;
          --blue:#0071E3; --red:#E0352B; --crit:#FF3B30; --ser:#FF9500; --mod:#FFCC00; --min:#34C759;
          --font: "RR Display", sans-serif; }
  * { margin:0; padding:0; box-sizing:border-box; }
  html, body { width:1920px; height:1080px; overflow:hidden; background:var(--bg); }
  #root { position:relative; width:1920px; height:1080px; font-family:var(--font); color:var(--ink); background:var(--bg); }
  .scene { position:absolute; inset:0; display:flex; flex-direction:column; align-items:center; justify-content:center; opacity:0; }
  .w { display:inline-block; opacity:0; white-space:pre; }
  .h1 { font-size:96px; font-weight:600; letter-spacing:-0.035em; line-height:1.08; text-align:center; max-width:1500px; }
  .h2 { font-size:58px; font-weight:600; letter-spacing:-0.03em; text-align:center; }
  .muted { color:var(--muted); }
  /* hook slam */
  #slam { position:absolute; inset:0; background:var(--red); display:flex; align-items:center; justify-content:center;
          clip-path: inset(46% 44% 46% 44% round 28px); opacity:0; }
  #slam .t { color:#fff; font-size:150px; font-weight:700; letter-spacing:-0.045em; }
  /* call cards */
  .row { display:flex; gap:36px; margin-top:64px; }
  .call { width:420px; padding:30px 32px; background:#fff; border-radius:24px;
          box-shadow:0 2px 6px rgba(0,0,0,.05), 0 24px 60px rgba(0,0,0,.08); opacity:0; position:relative; }
  .call .id { font-size:28px; font-weight:600; color:var(--faint); letter-spacing:-0.01em; }
  .call .what { font-size:40px; font-weight:600; letter-spacing:-0.03em; margin:8px 0 18px; }
  .pill { display:inline-flex; align-items:center; gap:10px; font-size:28px; font-weight:700; padding:7px 16px 7px 14px; border-radius:999px; }
  .pill i { width:11px; height:11px; border-radius:50%; display:inline-block; }
  .p-crit { background:#FFECEB; color:#D70015; } .p-crit i { background:var(--crit); }
  .p-ser  { background:#FFF3E3; color:#B25000; } .p-ser i { background:var(--ser); }
  .p-mod  { background:#FFF8DC; color:#8A6100; } .p-mod i { background:var(--mod); }
  .p-min  { background:#E8F7EC; color:#1F7A35; } .p-min i { background:var(--min); }
  .tag { position:absolute; top:-24px; right:24px; background:var(--ink); color:#fff; font-size:28px; font-weight:600;
         padding:8px 14px; border-radius:999px; }
  .note { margin-top:54px; font-size:40px; font-weight:600; letter-spacing:-0.02em; color:#D70015; opacity:0; }
  .amb { position:absolute; left:0; top:-96px; display:flex; align-items:center; gap:14px; background:var(--red); color:#fff; font-size:28px;
         font-weight:700; padding:12px 22px 12px 14px; border-radius:999px; opacity:0; box-shadow:0 12px 30px rgba(224,53,43,.35); }
  .amb .x { width:34px; height:34px; border-radius:10px; background:#fff; position:relative; }
  .amb .x:before, .amb .x:after { content:""; position:absolute; background:var(--red); border-radius:2px; }
  .amb .x:before { left:14px; top:7px; width:6px; height:20px; } .amb .x:after { left:7px; top:14px; width:20px; height:6px; }
  /* logo */
  .logo { width:150px; height:150px; border-radius:40px; background:var(--crit); position:relative;
          box-shadow:0 20px 50px rgba(255,59,48,.35); }
  .logo:before, .logo:after { content:""; position:absolute; background:#fff; border-radius:8px; }
  .logo:before { left:60px; top:33px; width:30px; height:84px; } .logo:after { left:33px; top:60px; width:84px; height:30px; }
  .brand { display:flex; align-items:center; gap:40px; }
  .name { font-size:150px; font-weight:700; letter-spacing:-0.05em; }
  .name span { opacity:0; }
  /* walkthrough */
  #device { position:absolute; left:270px; top:118px; width:1380px; height:833px; border-radius:22px; overflow:hidden;
            background:#fff; box-shadow:0 3px 10px rgba(0,0,0,.06), 0 40px 90px rgba(0,0,0,.16); opacity:0; }
  #device video { width:100%; height:100%; object-fit:cover; display:block; }
  #chiprow { position:absolute; left:270px; top:44px; display:flex; align-items:center; gap:16px; opacity:0; }
  #chip { background:var(--blue); color:#fff; font-size:32px; font-weight:700; letter-spacing:-0.01em; padding:12px 24px; border-radius:999px; }
  #step { font-size:28px; font-weight:600; color:var(--faint); }
  #cap { position:absolute; left:160px; right:160px; top:972px; text-align:center; font-size:36px; font-weight:600;
         letter-spacing:-0.015em; line-height:1.3; color:var(--ink); }
  /* use cases */
  .grid { display:grid; grid-template-columns:repeat(4, 360px); gap:30px; margin-top:70px; }
  .uc { background:#fff; border-radius:26px; padding:36px 32px; height:250px; opacity:0;
        box-shadow:0 2px 6px rgba(0,0,0,.05), 0 24px 60px rgba(0,0,0,.08); display:flex; flex-direction:column; justify-content:space-between; }
  .uc .dot { width:64px; height:64px; border-radius:18px; }
  .uc .lab { font-size:36px; font-weight:600; letter-spacing:-0.025em; line-height:1.15; }
  /* inside */
  #dark { width:1560px; height:780px; border-radius:36px; background:#1D1D1F; color:#fff; padding:70px 80px; opacity:0;
          box-shadow:0 40px 90px rgba(0,0,0,.25); }
  #dark .k { font-size:28px; font-weight:700; color:#8E8E93; letter-spacing:.08em; margin-bottom:26px; }
  .chips { display:grid; grid-template-columns:repeat(3, 1fr); gap:26px; margin-bottom:56px; }
  .chips.two { grid-template-columns:repeat(2, 1fr); width:66%; }
  .ch { background:#2C2C2E; border-radius:22px; padding:28px 30px; opacity:0; border-left:6px solid var(--blue); }
  .ch b { display:block; font-size:38px; font-weight:600; letter-spacing:-0.02em; }
  .ch span { display:block; margin-top:8px; font-size:28px; color:#AEAEB2; }
  .ch code { font-family:"RR Mono", monospace; font-size:28px; color:#64D2FF; display:block; margin-top:14px; }
  /* cta */
  #cta { position:absolute; inset:0; background:var(--blue); clip-path:circle(0px at 50% 50%); display:flex; flex-direction:column;
         align-items:center; justify-content:center; color:#fff; opacity:0; }
  #cta .logo { background:#fff; box-shadow:none; width:120px; height:120px; border-radius:32px; }
  #cta .logo:before { background:var(--crit); left:48px; top:26px; width:24px; height:68px; }
  #cta .logo:after { background:var(--crit); left:26px; top:48px; width:68px; height:24px; }
  #cta .nm { font-size:120px; font-weight:700; letter-spacing:-0.05em; }
  #cta .l1 { font-size:58px; font-weight:600; letter-spacing:-0.03em; margin-top:36px; }
  #cta .url { margin-top:28px; font-family:"RR Mono", monospace; font-size:40px; background:rgba(255,255,255,.16);
              padding:16px 34px; border-radius:999px; }
  #cta .l2 { margin-top:30px; font-size:34px; font-weight:500; color:rgba(255,255,255,.88); }
  .fade { opacity:0; }
</style>
</head>
<body>
<div id="root" data-composition-id="main" data-start="0" data-duration="__TOTAL__" data-width="1920" data-height="1080"
     data-motion-blur="on" data-motion-blur-shutter="180" data-motion-blur-samples="16">

  <!-- 1 hook -->
  <div class="scene" id="s-hook"><div class="h1" id="hookline"></div>
    <div id="slam"><div class="t" id="slamt">Every second counts.</div></div></div>

  <!-- 2 problem + 3 reveal -->
  <div class="scene" id="s-problem">
    <div class="h2 muted" id="probtitle"></div>
    <div class="row" id="row1" style="margin-top:150px">
      <div class="call" id="c1"><div class="amb" id="amb1"><span class="x"></span>Ambulance</div><div class="tag">1st to call</div><div class="id">C101</div><div class="what">Sprained ankle</div><span class="pill p-min"><i></i>Minor</span></div>
      <div class="call" id="c2"><div class="tag">2nd to call</div><div class="id">C102</div><div class="what">Cardiac arrest</div><span class="pill p-crit"><i></i>Critical</span></div>
      <div class="call" id="c3"><div class="tag">3rd to call</div><div class="id">C103</div><div class="what">Road accident</div><span class="pill p-ser"><i></i>Serious</span></div>
    </div>
    <div class="note" id="probnote">Help goes to the sprained ankle first. The cardiac arrest waits.</div>
  </div>

  <div class="scene" id="s-reveal">
    <div class="brand" id="brand"><div class="logo" id="logo"></div><div class="name" id="name"></div></div>
    <div class="row" id="row2" style="margin-top:20px">
      <div class="call" id="d1"><div class="tag" style="background:var(--blue)">Helped 1st</div><div class="id">C102</div><div class="what">Cardiac arrest</div><span class="pill p-crit"><i></i>Critical</span></div>
      <div class="call" id="d2"><div class="tag" style="background:var(--blue)">2nd</div><div class="id">C103</div><div class="what">Road accident</div><span class="pill p-ser"><i></i>Serious</span></div>
      <div class="call" id="d3"><div class="tag" style="background:var(--blue)">3rd</div><div class="id">C101</div><div class="what">Sprained ankle</div><span class="pill p-min"><i></i>Minor</span></div>
    </div>
  </div>

  <!-- 4-9 walkthrough of the real app -->
  <div class="scene" id="s-walk" style="display:block">
    <div id="chiprow"><div id="chip">Register a call</div><div id="step">1 of 6</div></div>
    <div id="device">
      <video id="wt" class="clip" data-start="__WSTART__" data-duration="__WDUR__" data-track-index="0" src="walkthrough.mp4" muted playsinline></video>
    </div>
    <div id="cap"></div>
  </div>

  <!-- 10 use cases -->
  <div class="scene" id="s-uc">
    <div class="h2" id="uctitle">Made for the people who send help</div>
    <div class="grid">
      <div class="uc" id="u0"><div class="dot" style="background:#FFECEB;border:3px solid var(--crit)"></div><div class="lab">Ambulance services</div></div>
      <div class="uc" id="u1"><div class="dot" style="background:#E8F1FD;border:3px solid var(--blue)"></div><div class="lab">Hospital emergency desks</div></div>
      <div class="uc" id="u2"><div class="dot" style="background:#FFF3E3;border:3px solid var(--ser)"></div><div class="lab">Campus emergency desks</div></div>
      <div class="uc" id="u3"><div class="dot" style="background:#E8F7EC;border:3px solid var(--min)"></div><div class="lab">Event medical teams</div></div>
    </div>
  </div>

  <!-- 11 inside -->
  <div class="scene" id="s-in">
    <div id="dark">
      <div class="k">INSIDE RAPIDRESCUE</div>
      <div class="chips">
        <div class="ch" id="i0" style="border-color:var(--crit)"><b>Priority queue</b><span>Min-heap for waiting calls</span><code>insert O(log n)</code></div>
        <div class="ch" id="i1" style="border-color:var(--ser)"><b>Linked list</b><span>History of finished trips</span><code>append O(1)</code></div>
        <div class="ch" id="i2" style="border-color:var(--min)"><b>Array</b><span>The fleet of ambulances</span><code>access O(1)</code></div>
      </div>
      <div class="k">TWO ALGORITHMS</div>
      <div class="chips two">
        <div class="ch" id="i3" style="border-color:#64D2FF"><b>Linear Search</b><span>Find any call by its ID</span><code>O(n)</code></div>
        <div class="ch" id="i4" style="border-color:#BF5AF2"><b>Insertion Sort</b><span>Trips, fastest first</span><code>O(n&sup2;)</code></div>
      </div>
    </div>
  </div>

  <!-- 12 call to action -->
  <div id="cta">
    <div class="brand" style="gap:30px"><div class="logo"></div><div class="nm">RapidRescue</div></div>
    <div class="l1 fade" id="ctal1">Free on GitHub</div>
    <div class="url fade" id="ctaurl">github.com/FardeenAFK/RapidRescue</div>
    <div class="l2 fade" id="ctal2">Windows &middot; macOS &middot; press &#9654; Play demo</div>
  </div>
</div>

<script>
const D = __DATA__;
const S = D.S, F = 1 / 30;
const tl = gsap.timeline({ paused: true });
const $ = s => document.querySelector(s);

function showScene(id, t, dur) {             // soft blur cross-fade in and out
  tl.fromTo(id, { opacity: 0, filter: "blur(14px)" }, { opacity: 1, filter: "blur(0px)", duration: 0.45, ease: "power2.out" }, t);
  if (dur !== null) tl.to(id, { opacity: 0, filter: "blur(14px)", duration: 0.4, ease: "power2.in" }, t + dur - 0.4);
}
function wordsInto(el, words, kill) {           // each word arrives out of a blur as it is spoken
  const box = $(el);
  words.forEach(([w, a], i) => {
    const sp = document.createElement("span");
    sp.className = "w"; sp.textContent = (i ? " " : "") + w; box.appendChild(sp);
    tl.fromTo(sp, { opacity: 0, filter: "blur(12px)" }, { opacity: 1, filter: "blur(0px)", duration: 7 * F, ease: "power2.out" }, a + F);
  });
  if (kill !== undefined) tl.set(box.children, { opacity: 0 }, kill);
}
function pop(el, t) {
  tl.fromTo(el, { opacity: 0, y: 26, scale: 0.94, filter: "blur(10px)" },
               { opacity: 1, y: 0, scale: 1, filter: "blur(0px)", duration: 0.5, ease: "back.out(1.4)" }, t);
}

// 1 hook
const H = S.hook, hw = H.lines[0].words;
const cut = hw.findIndex(w => w[0].toLowerCase().startsWith("every"));
showScene("#s-hook", H.start, H.end - H.start);
wordsInto("#hookline", hw.slice(0, cut));
const slamAt = hw[cut][1] - 0.08;
tl.fromTo("#slam", { opacity: 0, clipPath: "inset(46% 44% 46% 44% round 28px)" },
                   { opacity: 1, clipPath: "inset(0% 0% 0% 0% round 0px)", duration: 0.32, ease: "power3.in" }, slamAt);
tl.to("#hookline", { opacity: 0, duration: 0.2 }, slamAt);
tl.fromTo("#slamt", { opacity: 0, filter: "blur(18px)", y: 12 }, { opacity: 1, filter: "blur(0px)", y: 0, duration: 0.4, ease: "power2.out" }, slamAt + 0.25);

// 2 problem
const P = S.problem;
showScene("#s-problem", P.start, P.end - P.start);
wordsInto("#probtitle", [["A",P.lines[0].start],["simple",P.lines[0].start+0.12],["queue:",P.lines[0].start+0.3],["first",P.lines[0].start+0.9],["come,",P.lines[0].start+1.05],["first",P.lines[0].start+1.3],["served.",P.lines[0].start+1.45]]);
["#c1","#c2","#c3"].forEach((c, i) => pop(c, P.lines[0].start + 1.8 + i * 0.35));
const p1 = P.lines[1].start;
tl.fromTo("#amb1", { opacity: 0, x: -260 }, { opacity: 1, x: 0, duration: 1.0, ease: "power3.out" }, p1 + 0.3);
tl.to("#c2", { boxShadow: "0 0 0 5px #FF3B30, 0 24px 60px rgba(255,59,48,.25)", duration: 0.4 }, p1 + 2.2);
tl.fromTo("#probnote", { opacity: 0, filter: "blur(10px)" }, { opacity: 1, filter: "blur(0px)", duration: 0.5 }, p1 + 1.6);

// 3 reveal
const R = S.reveal;
showScene("#s-reveal", R.start, R.end - R.start);
const nm = "RapidRescue", nameBox = $("#name");
const rr = R.lines[0].words.findIndex(w => w[0].startsWith("RapidRescue"));
const rt = R.lines[0].words[Math.max(0, rr)][1];
tl.fromTo("#logo", { opacity: 0, scale: 0.5, filter: "blur(16px)" }, { opacity: 1, scale: 1, filter: "blur(0px)", duration: 0.45, ease: "back.out(1.6)" }, rt - 0.35);
[...nm].forEach((ch, i) => { const sp = document.createElement("span"); sp.textContent = ch; nameBox.appendChild(sp);
  tl.fromTo(sp, { opacity: 0, filter: "blur(8px)" }, { opacity: 1, filter: "blur(0px)", duration: 4 * F }, rt + i * 1.5 * F); });
const r1 = R.lines[1].start;
tl.to("#brand", { y: -150, scale: 0.72, duration: 0.7, ease: "power3.inOut" }, r1 - 0.1);
["#d1","#d2","#d3"].forEach((c, i) => pop(c, r1 + 0.35 + i * 0.3));

// 4-9 walkthrough
const W = ["register","queue","dispatch","fleet","history","stats"];
const chips = ["Register a call","The priority queue","Dispatch next call","Fleet · Complete trip","History · Sort & search","Statistics"];
const ws = S.register.start, we = S.stats.end;
tl.set("#s-walk", { opacity: 1 }, ws - 0.01);
tl.fromTo("#device", { opacity: 0, y: 70, scale: 0.96, filter: "blur(16px)" }, { opacity: 1, y: 0, scale: 1, filter: "blur(0px)", duration: 0.7, ease: "power3.out" }, ws);
tl.fromTo("#device", { scale: 1 }, { scale: 1.03, duration: we - ws - 1.2, ease: "none" }, ws + 0.7);
tl.fromTo("#chiprow", { opacity: 0, x: -20 }, { opacity: 1, x: 0, duration: 0.5, ease: "power2.out" }, ws + 0.3);
W.forEach((n, i) => {
  const sc = S[n];
  tl.call(() => { $("#chip").textContent = chips[i]; $("#step").textContent = (i + 1) + " of 6"; }, null, Math.max(ws + 0.3, sc.start));
  if (i) tl.fromTo("#chip", { scale: 0.9, filter: "blur(6px)" }, { scale: 1, filter: "blur(0px)", duration: 0.35, ease: "back.out(2)", immediateRender: false }, sc.start);
  sc.lines.forEach((l, j) => {
    const end = j + 1 < sc.lines.length ? sc.lines[j + 1].start - 0.02 : sc.end - 0.05;
    const holder = document.createElement("div"); holder.id = "cap_" + n + j; holder.style.position = "absolute";
    holder.style.left = "0"; holder.style.right = "0"; $("#cap").appendChild(holder);
    wordsInto("#cap_" + n + j, l.words, end);
  });
});
tl.to(["#device", "#chiprow", "#cap"], { opacity: 0, filter: "blur(14px)", duration: 0.4, ease: "power2.in" }, we - 0.4);

// 10 use cases
const U = S.usecase;
showScene("#s-uc", U.start, U.end - U.start);
tl.fromTo("#uctitle", { opacity: 0, y: 16 }, { opacity: 1, y: 0, duration: 0.5 }, U.start + 0.1);
D.pops.uc.forEach((t, i) => pop("#u" + i, t - 0.05));

// 11 inside
const I = S.inside;
showScene("#s-in", I.start, I.end - I.start);
tl.fromTo("#dark", { opacity: 0, scale: 0.96 }, { opacity: 1, scale: 1, duration: 0.6, ease: "power3.out" }, I.start + 0.05);
D.pops.in.forEach((t, i) => pop("#i" + i, t - 0.05));

// 12 call to action: the blue card grows from a dot
const C = S.cta;
tl.set("#cta", { opacity: 1 }, C.start);
tl.fromTo("#cta", { clipPath: "circle(0px at 50% 50%)" }, { clipPath: "circle(1200px at 50% 50%)", duration: 0.75, ease: "power3.inOut" }, C.start);
tl.fromTo("#ctal1", { opacity: 0, filter: "blur(12px)" }, { opacity: 1, filter: "blur(0px)", duration: 0.5 }, C.lines[0].words[4][1]);
tl.fromTo("#ctaurl", { opacity: 0, y: 14 }, { opacity: 1, y: 0, duration: 0.5 }, C.lines[0].words[4][1] + 0.35);
tl.fromTo("#ctal2", { opacity: 0, filter: "blur(10px)" }, { opacity: 1, filter: "blur(0px)", duration: 0.5 }, C.lines[1].start + 0.6);

tl.to({}, { duration: 0.01 }, D.T - 0.01);
window.__timelines["main"] = tl;
tl.seek(0);
</script>
</body>
</html>
'''
W0 = S["register"]["start"]; W1 = S["stats"]["end"]
html = (html.replace("__TOTAL__", str(T["total"])).replace("__WSTART__", str(W0))
            .replace("__WDUR__", str(round(W1 - W0, 3))).replace("__DATA__", json.dumps(data)))
(FILM / "index.html").write_text(html)
print("ok", T["total"], "walk", W0, W1)
