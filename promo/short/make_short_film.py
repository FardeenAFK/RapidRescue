import json, pathlib
P = pathlib.Path(__file__).resolve().parent
T = json.load(open(P / "timeline.json")); S = {s["name"]: s for s in T["scenes"]}
steps = ["register", "queue", "dispatch", "complete", "review"]
W0, W1 = S["register"]["start"], S["review"]["end"]
html = r'''<!doctype html><html lang="en"><head><meta charset="UTF-8" /><meta name="viewport" content="width=1920, height=1080" />
<script src="https://cdn.jsdelivr.net/npm/gsap@3.15.0/dist/gsap.min.js"></script>
<style>
@font-face { font-family:"RR"; font-weight:500; src: local("InterDisplay-Medium"); }
@font-face { font-family:"RR"; font-weight:600; src: local("InterDisplay-SemiBold"); }
@font-face { font-family:"RR"; font-weight:700; src: local("InterDisplay-Bold"); }
@font-face { font-family:"RRM"; src: local("Menlo-Regular"); }
*{margin:0;padding:0;box-sizing:border-box}
html,body{width:1920px;height:1080px;overflow:hidden;background:#F5F5F7}
#root{position:relative;width:1920px;height:1080px;font-family:"RR",sans-serif;color:#1D1D1F;background:#F5F5F7;overflow:hidden}
.full{position:absolute;inset:0;display:flex;flex-direction:column;align-items:center;justify-content:center;opacity:0}
.h1{font-size:104px;font-weight:700;letter-spacing:-.04em;text-align:center;max-width:1600px;line-height:1.05}
.w{display:inline-block;opacity:0;white-space:pre}
#slam{position:absolute;inset:0;background:#E0352B;display:flex;align-items:center;justify-content:center;opacity:0;clip-path:inset(46% 44% 46% 44% round 28px)}
#slam div{color:#fff;font-size:160px;font-weight:700;letter-spacing:-.05em}
.title{font-size:60px;font-weight:600;letter-spacing:-.03em;color:#6E6E73}
.row{display:flex;gap:36px;margin-top:70px}
.call{width:430px;padding:30px 34px;background:#fff;border-radius:26px;box-shadow:0 2px 6px rgba(0,0,0,.05),0 24px 60px rgba(0,0,0,.09);opacity:0;position:relative}
.call .id{font-size:30px;font-weight:600;color:#86868B}.call .what{font-size:44px;font-weight:700;letter-spacing:-.03em;margin:6px 0 16px}
.pill{display:inline-flex;align-items:center;gap:10px;font-size:30px;font-weight:700;padding:8px 18px 8px 14px;border-radius:999px}
.pill i{width:12px;height:12px;border-radius:50%;display:inline-block}
.crit{background:#FFECEB;color:#D70015}.crit i{background:#FF3B30}.ser{background:#FFF3E3;color:#B25000}.ser i{background:#FF9500}.min{background:#E8F7EC;color:#1F7A35}.min i{background:#34C759}
.tag{position:absolute;top:-26px;right:26px;background:#1D1D1F;color:#fff;font-size:28px;font-weight:600;padding:8px 16px;border-radius:999px}
#note{margin-top:56px;font-size:46px;font-weight:700;color:#D70015;opacity:0}
#reveal{background:#0071E3;color:#fff}
.logo{width:150px;height:150px;border-radius:42px;background:#fff;position:relative}
.logo:before,.logo:after{content:"";position:absolute;background:#FF3B30;border-radius:8px}
.logo:before{left:60px;top:33px;width:30px;height:84px}.logo:after{left:33px;top:60px;width:84px;height:30px}
.brand{display:flex;align-items:center;gap:40px}.brand .n{font-size:150px;font-weight:700;letter-spacing:-.05em}
#sub{margin-top:40px;font-size:58px;font-weight:600;letter-spacing:-.02em;opacity:0}
.order{display:flex;gap:22px;margin-top:46px}
.order .pill{font-size:34px;background:#fff;opacity:0}
.step{position:absolute;inset:0;transform:translateX(100%)}
.step .lab{position:absolute;left:110px;top:300px;width:520px;color:#fff}
.step .num{width:120px;height:120px;border-radius:50%;background:rgba(255,255,255,.22);display:flex;align-items:center;justify-content:center;font-size:72px;font-weight:700}
.step .txt{margin-top:40px;font-size:84px;font-weight:700;letter-spacing:-.04em;line-height:1.02}
#card{position:absolute;left:660px;top:184px;width:1180px;height:712px;border-radius:26px;overflow:hidden;opacity:0;
 box-shadow:0 30px 80px rgba(0,0,0,.28);background:#fff;z-index:5}
#card video{width:100%;height:100%;object-fit:cover;display:block}
#dots{position:absolute;left:110px;bottom:150px;display:flex;gap:16px;z-index:6;opacity:0}
#dots b{width:18px;height:18px;border-radius:50%;background:rgba(255,255,255,.4)}
#cta{background:#0071E3;color:#fff}
#cta .url{margin-top:34px;font-family:"RRM",monospace;font-size:44px;background:rgba(255,255,255,.18);padding:18px 38px;border-radius:999px;opacity:0}
#cta .l1{margin-top:40px;font-size:64px;font-weight:600;opacity:0}
.stripe{position:absolute;left:0;right:0;bottom:0;height:26px;display:flex}
.stripe i{flex:1}
</style></head><body>
<div id="root" data-composition-id="main" data-start="0" data-duration="__T__" data-width="1920" data-height="1080"
  data-motion-blur="on" data-motion-blur-shutter="180" data-motion-blur-samples="16">
 <div class="full" id="hook"><div class="h1" id="hl"></div><div id="slam"><div id="slt">Every second counts.</div></div></div>
 <div class="full" id="problem"><div class="title" id="pt">A simple queue: first come, first served</div>
  <div class="row"><div class="call" id="c1"><div class="tag">1st to call</div><div class="id">C101</div><div class="what">Sprained ankle</div><span class="pill min"><i></i>Minor</span></div>
  <div class="call" id="c2"><div class="tag">2nd to call</div><div class="id">C102</div><div class="what">Cardiac arrest</div><span class="pill crit"><i></i>Critical</span></div>
  <div class="call" id="c3"><div class="tag">3rd to call</div><div class="id">C103</div><div class="what">Road accident</div><span class="pill ser"><i></i>Serious</span></div></div>
  <div id="note">The cardiac arrest has to wait.</div></div>
 <div class="full" id="reveal"><div class="brand"><div class="logo" id="lg"></div><div class="n" id="nm">RapidRescue</div></div>
  <div id="sub">Most urgent call first. Always.</div>
  <div class="order"><span class="pill crit" id="o1"><i></i>1 Critical</span><span class="pill ser" id="o2"><i></i>2 Serious</span><span class="pill min" id="o3"><i></i>3 Minor</span></div></div>
 __STEPS__
 <div id="card"><video id="sv" class="clip" data-start="__W0__" data-duration="__WD__" data-track-index="0" src="steps.mp4" muted playsinline></video></div>
 <div id="dots"><b></b><b></b><b></b><b></b><b></b></div>
 <div class="full" id="cta"><div class="brand"><div class="logo"></div><div class="n">RapidRescue</div></div>
  <div class="l1" id="cl1">Free on GitHub &middot; Windows &amp; Mac</div><div class="url" id="curl">github.com/FardeenAFK/RapidRescue</div>
  <div class="stripe"><i style="background:#0A84FF"></i><i style="background:#FF9500"></i><i style="background:#FF3B30"></i><i style="background:#1FA34A"></i><i style="background:#AF52DE"></i></div></div>
</div>
<script>
const D=__DATA__, S=D.S, F=1/30, tl=gsap.timeline({paused:true}), $=s=>document.querySelector(s);
function scene(id,t,d,out=true){tl.fromTo(id,{opacity:0,scale:1.02,filter:"blur(12px)"},{opacity:1,scale:1,filter:"blur(0px)",duration:.35,ease:"power2.out"},t);
 if(out)tl.to(id,{opacity:0,filter:"blur(12px)",duration:.3,ease:"power2.in"},t+d-.3);}
function pop(el,t){tl.fromTo(el,{opacity:0,y:24,scale:.92,filter:"blur(8px)"},{opacity:1,y:0,scale:1,filter:"blur(0px)",duration:.4,ease:"back.out(1.5)"},t);}
// hook
const H=S.hook; scene("#hook",H.start,H.end-H.start);
const hw=H.words, cut=hw.findIndex(w=>w[0].toLowerCase().startsWith("every"));
hw.slice(0,cut).forEach(([w,a],i)=>{const sp=document.createElement("span");sp.className="w";sp.textContent=(i?" ":"")+w;$("#hl").appendChild(sp);
 tl.fromTo(sp,{opacity:0,filter:"blur(12px)"},{opacity:1,filter:"blur(0px)",duration:7*F,ease:"power2.out"},a+F);});
const sa=hw[cut][1]-.08;
tl.fromTo("#slam",{opacity:0,clipPath:"inset(46% 44% 46% 44% round 28px)"},{opacity:1,clipPath:"inset(0% 0% 0% 0% round 0px)",duration:.3,ease:"power3.in"},sa);
tl.to("#hl",{opacity:0,duration:.2},sa);
tl.fromTo("#slt",{opacity:0,filter:"blur(16px)"},{opacity:1,filter:"blur(0px)",duration:.35},sa+.22);
// problem
const P=S.problem; scene("#problem",P.start,P.end-P.start);
["#c1","#c2","#c3"].forEach((c,i)=>pop(c,P.start+.3+i*.22));
tl.to("#c2",{boxShadow:"0 0 0 6px #FF3B30, 0 24px 60px rgba(255,59,48,.25)",duration:.3},P.start+1.6);
tl.fromTo("#note",{opacity:0,y:10},{opacity:1,y:0,duration:.35},P.start+1.8);
// reveal
const R=S.reveal; scene("#reveal",R.start,R.end-R.start);
tl.fromTo("#lg",{scale:.5,rotation:-12},{scale:1,rotation:0,duration:.5,ease:"back.out(1.8)"},R.start+.1);
tl.fromTo("#nm",{opacity:0,x:-30,filter:"blur(10px)"},{opacity:1,x:0,filter:"blur(0px)",duration:.45,ease:"power3.out"},R.start+.25);
tl.fromTo("#sub",{opacity:0,y:16},{opacity:1,y:0,duration:.4},R.vo+.9);
["#o1","#o2","#o3"].forEach((o,i)=>pop(o,R.vo+1.5+i*.25));
// five coloured steps
const ST=__STEPLIST__;
tl.fromTo("#card",{opacity:0,x:200,scale:.94},{opacity:1,x:0,scale:1,duration:.45,ease:"power3.out"},S.register.start+.05);
tl.fromTo("#dots",{opacity:0},{opacity:1,duration:.3},S.register.start+.2);
ST.forEach((n,i)=>{const sc=S[n];
 tl.fromTo("#st_"+n,{x:"100%"},{x:"0%",duration:.42,ease:"power3.inOut"},sc.start-.12);
 tl.fromTo("#st_"+n+" .num",{scale:.4,opacity:0},{scale:1,opacity:1,duration:.4,ease:"back.out(2)"},sc.start+.15);
 tl.fromTo("#st_"+n+" .txt",{opacity:0,y:30,filter:"blur(10px)"},{opacity:1,y:0,filter:"blur(0px)",duration:.4,ease:"power2.out"},sc.start+.25);
 tl.to("#dots b",{background:"rgba(255,255,255,.4)",scale:1,duration:.01},sc.start);
 tl.to("#dots b:nth-child("+(i+1)+")",{background:"#fff",scale:1.3,duration:.25},sc.start+.05);
 if(i) tl.fromTo("#card",{scale:.985},{scale:1,duration:.35,ease:"power2.out",immediateRender:false},sc.start);
 if(i) tl.set("#st_"+ST[i-1],{opacity:0},sc.start+.32);
});
const WE=S.review.end;
tl.to(["#card","#dots"],{opacity:0,scale:.9,duration:.3,ease:"power2.in"},WE-.3);
tl.to("#st_review",{opacity:0,duration:.3},WE-.3);
// cta
const C=S.cta; scene("#cta",C.start,C.end-C.start,false);
tl.fromTo("#cl1",{opacity:0,y:14},{opacity:1,y:0,duration:.4},C.vo+1.1);
tl.fromTo("#curl",{opacity:0,y:14},{opacity:1,y:0,duration:.4},C.vo+1.4);
tl.to({}, {duration:.01}, D.T-.01);
window.__timelines["main"]=tl; tl.seek(0);
</script></body></html>'''
col = {"register": "#0A84FF", "queue": "#F08A00", "dispatch": "#FF3B30", "complete": "#1FA34A", "review": "#AF52DE"}
lab = {"register": "Register<br>the call", "queue": "The queue<br>sorts itself", "dispatch": "Dispatch<br>the top call",
       "complete": "Complete<br>the trip", "review": "Search &amp;<br>review"}
st = "".join(f'<div class="step" id="st_{n}" style="background:{col[n]}"><div class="lab"><div class="num">{i+1}</div><div class="txt">{lab[n]}</div></div></div>'
             for i, n in enumerate(steps))
html = (html.replace("__T__", str(T["total"])).replace("__W0__", str(W0)).replace("__WD__", str(round(W1 - W0, 3)))
        .replace("__STEPS__", st).replace("__STEPLIST__", json.dumps(steps)).replace("__DATA__", json.dumps({"T": T["total"], "S": S})))
(P / "film" / "index.html").write_text(html); print("ok")
