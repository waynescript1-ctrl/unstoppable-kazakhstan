// v2 motion engine: shots are <section class="shot">, one per narration line.
// window.render(t) draws time t (async: waits for screen images); window.DURATION, window.TIMING.
(function () {
  const NAME = document.body.dataset.video;            // "unstoppable" | "zingo"
  const WPS = 2.3, PAD = 0.9, LEAD = 0.5, HOLD = 2.8, FPS = 30;
  function load(url) { const x = new XMLHttpRequest(); x.open('GET', url, false); x.send(); return JSON.parse(x.responseText); }
  const FACTS = load(`facts.${NAME}.json`);
  const LINES = load(`../narration.${NAME}.json`);
  const A = 'v2assets/';
  const clamp = (x, a = 0, b = 1) => Math.max(a, Math.min(b, x));
  const ease = x => { x = clamp(x); return 1 - Math.pow(1 - x, 3); };
  const inout = x => { x = clamp(x); return x < .5 ? 4 * x * x * x : 1 - Math.pow(-2 * x + 2, 3) / 2; };
  const back = x => { x = clamp(x); const c = 1.7; return 1 + (c + 1) * Math.pow(x - 1, 3) + c * Math.pow(x - 1, 2); };
  const lerp = (a, b, p) => a + (b - a) * p;
  const fmt = v => typeof v === 'number' ? v.toLocaleString('en-US') : String(v);
  const get = k => k.split('.').reduce((o, p) => o == null ? o : o[p], FACTS);

  // facts into text
  document.querySelectorAll('[data-f]').forEach(e => { const v = get(e.dataset.f); if (v === undefined) throw new Error('fact ' + e.dataset.f); e.textContent = fmt(v); });
  // split words for kinetic type
  document.querySelectorAll('[data-a=rise]').forEach(e => {
    const walk = n => [...n.childNodes].forEach(c => {
      if (c.nodeType === 3) {
        const f = document.createDocumentFragment();
        c.textContent.split(/(\s+)/).forEach(s => { if (!s) return; if (/^\s+$/.test(s)) f.appendChild(document.createTextNode(s)); else { const w = document.createElement('span'); w.className = 'w'; const i = document.createElement('span'); i.textContent = s; w.appendChild(i); f.appendChild(w); } });
        c.replaceWith(f);
      } else if (c.nodeType === 1 && !c.classList.contains('w')) walk(c);
    });
    walk(e); e._w = [...e.querySelectorAll('.w > span')];
  });
  document.querySelectorAll('[data-a=type]').forEach(e => { e._txt = e.textContent; });
  window.ORN = 'M 0 120 L 150 120 M 450 120 L 600 120 M 300 160 L 300 96 C 300 50 254 28 220 46 C 188 64 194 108 226 110 C 248 112 254 90 240 82 M 300 96 C 300 50 346 28 380 46 C 412 64 406 108 374 110 C 352 112 346 90 360 82 M 300 160 C 270 160 240 150 220 132 C 200 114 172 112 160 126 M 300 160 C 330 160 360 150 380 132 C 400 114 428 112 440 126';
  document.querySelectorAll('svg.orn').forEach(o => { if (!o.innerHTML.trim()) o.innerHTML = `<path data-a="draw" data-d="${o.dataset.d || 0}" data-t="${o.dataset.t || 1.6}" d="${ORN}"/>`; });
  document.querySelectorAll('svg path').forEach(p => { p._len = p.getTotalLength(); if (p.closest('svg.wires') || p.dataset.a === 'draw') p.style.strokeDasharray = p._len; });

  // timeline
  const SH = [...document.querySelectorAll('section.shot')];
  if (SH.length !== LINES.length) throw new Error(`shots ${SH.length} != narration lines ${LINES.length}`);
  let t0 = 0; const TIMING = [];
  SH.forEach((s, i) => {
    const words = LINES[i].split(/\s+/).filter(Boolean).length;
    let d = Math.max(Number(s.dataset.min || 0), words / WPS + PAD + Number(s.dataset.extra || 0));
    if (s.dataset.insert) d += 1.1;                       // chapter card before the voice
    if (i === 0) d += LEAD;
    if (i === SH.length - 1) d += HOLD;
    s._t = t0; s._d = d; s._voice = t0 + (s.dataset.insert ? 1.1 : 0) + (i === 0 ? LEAD : 0) + 0.25;
    TIMING.push({ shot: i + 1, id: s.id, chapter: s.dataset.ch, start: +t0.toFixed(2), voice_at: +s._voice.toFixed(2), dur: +d.toFixed(2), words, text: LINES[i] });
    t0 += d;
  });
  const DUR = t0;
  window.DURATION = DUR; window.TIMING = TIMING; window.FACTS = FACTS;

  // chapters
  const CH = []; SH.forEach(s => { const c = s.dataset.ch; if (c && !CH.includes(c)) CH.push(c); });
  const chap = document.getElementById('chap');
  chap.innerHTML = '<span class="n"></span><span class="nm"></span><span class="dots">' + CH.map(() => '<i></i>').join('') + '</span>';
  const nav = document.getElementById('nav');
  const NAV = (document.body.dataset.nav || '').split(',').map(x => { const [l, id] = x.split(':'); return { l, s: SH.find(q => q.id === id) }; });
  NAV.forEach((n, i) => { n.t0 = n.s._t; n.t1 = i + 1 < NAV.length ? NAV[i + 1].s._t : SH[SH.length - 1]._t; });
  nav.innerHTML = NAV.map(n => `<div class="s"><div class="b"><div class="f"></div></div><div class="l">${n.l}</div></div>`).join('');
  const NS = [...nav.querySelectorAll('.s')];
  const prog = document.getElementById('prog');
  prog.innerHTML = '<div class="f"></div>' + SH.filter(s => s.dataset.insert).map(s => `<div class="t" style="left:${(s._t / DUR * 100).toFixed(3)}%"></div>`).join('');
  SH.forEach(s => {
    if (!s.dataset.insert) return;
    const [no, nm] = s.dataset.insert.split('|');
    const d = document.createElement('div'); d.className = 'insert';
    d.innerHTML = `<div class="bg"></div><div class="ln"></div><div class="in"><div class="no">${no}</div><div class="nm">${nm}</div></div>` + (NAME === 'unstoppable' ? `<svg class="orn" viewBox="0 0 600 200" style="left:1180px;top:330px;width:600px;height:200px"><path d="${window.ORN}"/></svg>` : '');
    s.appendChild(d); s._ins = d; const op = d.querySelector('svg.orn path'); if (op) { op._len = op.getTotalLength(); op.style.strokeDasharray = op._len; }
  });

  // phone poses and screen events
  const phone = document.getElementById('phone'), psh = document.getElementById('pshadow'), cap = document.getElementById('cap');
  const imgs = [...phone.querySelectorAll('.screen img')];
  const hls = [...phone.querySelectorAll('.hl')];
  const OFF = null;
  const pose = s => { const p = s.dataset.phone; if (!p || p === 'off') return OFF; const [x, y, sc, ry, rz] = p.split(/\s+/).map(Number); return { x, y, sc, ry: ry || 0, rz: rz || 0 }; };
  SH.forEach(s => { s._pose = pose(s); });
  const EV = [];   // {t, src|clip, n}
  const HL = [];   // {t0, t1, x, y, w, h}
  SH.forEach(s => {
    const base = s._t + (s.dataset.insert ? 1.1 : 0);
    (s.dataset.screen || '').split(',').filter(Boolean).forEach(it => { const [src, at] = it.trim().split('@'); EV.push({ t: base + Number(at || 0), src }); });
    (s.dataset.clip || '').split(',').filter(Boolean).forEach(it => { const [nm, at] = it.trim().split('@'); const [c, n] = nm.split(':'); EV.push({ t: base + Number(at || 0), clip: c, n: Number(n) }); });
    (s.dataset.hl || '').split(';').filter(Boolean).forEach(it => { const [r, tm] = it.trim().split('@'); const [x, y, w, h] = r.split(/\s+/).map(Number); const [a, b] = (tm || '0').split('-').map(Number); HL.push({ t0: base + a, t1: b ? base + b : s._t + s._d, x, y, w, h }); });
  });
  EV.sort((a, b) => a.t - b.t);
  const srcAt = (e, t) => e.clip ? `${A}${e.clip}/${String(clamp(Math.floor((t - e.t) * FPS) + 1, 1, e.n)).padStart(4, '0')}.jpg` : `${A}${e.src}.png`;
  // lens crops
  document.querySelectorAll('.lens[data-crop]').forEach(e => {
    const [src, x, y, w, h] = e.dataset.crop.split(/\s+/); const [X, Y, W, H] = [x, y, w, h].map(Number);
    e.style.backgroundImage = `url("${A}${src}.png")`;
    e.style.backgroundSize = `${100 / W}% ${100 / H}%`;
    e.style.backgroundPosition = `${W < 1 ? X / (1 - W) * 100 : 0}% ${H < 1 ? Y / (1 - H) * 100 : 0}%`;
    const wd = parseFloat(e.style.width); e.style.height = (wd * (H * 2400) / (W * 1080)) + 'px';
  });

  // background
  const flies = document.getElementById('flies'); const FL = [];
  for (let i = 0; i < 34; i++) { const f = document.createElement('div'); f.className = 'fly'; const r = Math.sin(i * 91.7) * 43758.5453; const q = r - Math.floor(r); const z = Math.sin(i * 12.9) * 9999; const u = z - Math.floor(z); const far = i % 3 === 0; const sz = far ? 3 + q * 4 : 8 + q * 22; f.style.width = f.style.height = sz + 'px'; if (!far) f.style.filter = `blur(${(2 + q * 5).toFixed(1)}px)`; flies.appendChild(f); FL.push({ f, x: u * 1920, y: q * 1080, v: far ? 4 + q * 6 : 8 + q * 12, o: far ? .35 + u * .4 : .12 + u * .25, d: far ? .6 : 1.6 }); }
  const orb1 = document.getElementById('orb1'), orb2 = document.getElementById('orb2'), floor = document.getElementById('floor');

  function anim(e, l) {
    const a = e.dataset.a, d = Number(e.dataset.d || 0), T = Number(e.dataset.t || (a === 'rise3' ? .8 : a === 'count' ? 1.8 : a === 'type' ? 1.2 : a === 'draw' ? .9 : .7));
    const p = clamp((l - d) / T);
    switch (a) {
      case 'rise': { const n = e._w.length, st = Number(e.dataset.s || .055); e._w.forEach((w, i) => { const q = ease((l - d - i * st) / .6); w.style.transform = `translateY(${(1 - q) * 70}%)`; w.style.opacity = q; w.style.filter = q < .99 ? `blur(${((1 - q) * 9).toFixed(2)}px)` : 'none'; }); break; }
      case 'rise3': { const q = ease(p); e.style.opacity = clamp(p * 1.6); e.style.transform = `translateY(${(1 - q) * 70}px) scale(${.97 + .03 * q})`; e.style.filter = q < .99 ? `blur(${((1 - q) * 10).toFixed(2)}px)` : 'none'; break; }
      case 'drawp': e.style.strokeDashoffset = 1 - inout(p); break;
      case 'fade': e.style.opacity = ease(p); e.style.transform = `translateY(${(1 - ease(p)) * 26}px)`; break;
      case 'in': e.style.opacity = ease(p); break;
      case 'left': case 'right': { const q = ease(p), s = a === 'left' ? -1 : 1; e.style.opacity = q; e.style.transform = `translateX(${s * (1 - q) * 90}px)`; break; }
      case 'pop': { const q = back(p); e.style.opacity = clamp(p * 2.5); e.style.transform = `scale(${.55 + .45 * q})`; break; }
      case 'zoom': { const q = ease(p); e.style.opacity = clamp(p * 2); e.style.transform = `scale(${1.6 - .6 * q})`; break; }
      case 'wipe': { const q = inout(p); e.style.clipPath = `inset(0 ${(1 - q) * 100}% 0 0)`; break; }
      case 'bar': e.style.transform = `scaleX(${inout(p) * Number(e.dataset.v || 1)})`; break;
      case 'draw': e.style.strokeDashoffset = e._len * (1 - inout(p)); break;
      case 'count': { const v = Number(get(e.dataset.f) ?? e.dataset.to); e.textContent = fmt(Math.round(v * ease(p))); break; }
      case 'type': { const n = Math.round(e._txt.length * p); e.textContent = e._txt.slice(0, n); e.classList.toggle('caret', l > d - .3 && Math.floor(l * 2.2) % 2 === 0); break; }
      case 'strike': e.style.transform = `scaleX(${inout(p)})`; break;
      case 'glow': e.style.opacity = ease(p) * (.75 + .25 * Math.sin(l * 4)); break;
      case 'dot': { const path = document.getElementById(e.dataset.path); const q = inout(p); const pt = path.getPointAtLength(path._len * q); e.style.left = pt.x + 'px'; e.style.top = pt.y + 'px'; e.style.opacity = p > 0 && p < 1 ? Number(e.dataset.o || 1) : 0; break; }
      case 'snap': { const q = back(p); e.style.transform = `translateY(${(1 - q) * -38}px)`; break; }
      case 'out': e.style.opacity = 1 - ease(p); break;
    }
  }

  let cur = ['', ''];
  async function setImg(i, src) {
    if (cur[i] === src) return; cur[i] = src; imgs[i].src = src;
    try { await imgs[i].decode(); } catch (e) { /* missing frame stays black */ }
  }

  window.render = async function (t) {
    // background drift
    orb1.style.transform = `translate(${-340 + Math.sin(t * .11) * 220}px, ${-300 + Math.cos(t * .09) * 120}px)`;
    orb2.style.transform = `translate(${700 + Math.cos(t * .07) * 260}px, ${200 + Math.sin(t * .1) * 140}px)`;
    // parallax camera: each shot shifts the world a little, eased between shots
    let cam = 0; SH.forEach((s, i) => { cam += inout((t - s._t) / 1.1) * (i % 2 ? -1 : 1) * 70; });
    floor.style.transform = `perspective(700px) rotateX(78deg) translate(${cam * .9}px, ${(t * 40) % 140}px)`;
    document.getElementById('warp').style.transform = `translateX(${cam * .35}px)`;
    
    document.getElementById('dots').style.transform = `translate(${cam * .6}px, ${-t * 6 % 44}px)`;
    const gr = document.getElementById('grain'); if (gr) gr.style.backgroundPosition = `${(Math.sin(t * 977) * 150) | 0}px ${(Math.cos(t * 613) * 150) | 0}px`;
    FL.forEach(o => { o.f.style.transform = `translate(${o.x + Math.sin(t * .3 + o.y) * 30 + cam * o.d}px, ${((o.y - t * o.v) % 1080 + 1080) % 1080}px)`; o.f.style.opacity = o.o * (.6 + .4 * Math.sin(t * 1.3 + o.x)); });

    let active = 0;
    SH.forEach((s, i) => {
      const l = t - s._t, d = s._d;
      const vis = l >= -0.01 && l < d + 0.75;
      if (!vis) { s.style.opacity = 0; s.style.visibility = 'hidden'; return; }
      if (l < d) active = i;
      s.style.visibility = 'visible';
      const fin = inout(clamp((l - .12) / .75)), zo = i === SH.length - 1 ? 0 : inout(clamp((l - d) / .75));
      const fout = i === SH.length - 1 ? 1 : 1 - ease(clamp((l - d) / .38));
      s.style.opacity = Math.min(fin, fout);
      const bl = (1 - fin) * 10 + zo * 10;
      s.style.filter = bl > .05 ? `blur(${bl.toFixed(2)}px)` : 'none';
      s.style.transform = `scale(${0.955 + .045 * fin + zo * .07})`;
      s.style.setProperty('--shp', (130 - clamp((l - (s._ins ? 1.6 : .7)) / 1.5) * 230) + '%');
      const off = s._ins ? 1.1 : 0, ll = l - off;
      s.querySelectorAll('[data-a]').forEach(e => anim(e, ll));
      if (s._ins) {
        const q = clamp(l / 1.1); const ins = s._ins;
        ins.style.opacity = q < .82 ? 1 : 1 - (q - .82) / .18;
        ins.querySelector('.bg').style.opacity = q < .7 ? 1 : 1 - (q - .7) / .3;
        ins.querySelector('.ln').style.transform = `scaleX(${inout(l / .5)})`;
        const inn = ins.querySelector('.in'); const e1 = ease(l / .45);
        inn.style.transform = `translateY(${(1 - e1) * 60 - ease((l - .7) / .4) * 80}px)`; inn.style.opacity = e1;
        ins.style.display = l > 1.15 ? 'none' : 'block';
        const op = ins.querySelector('svg.orn path'); if (op) op.style.strokeDashoffset = op._len * (1 - inout(l / .85));
      }
    });

    // chrome
    const s = SH[active]; const ci = CH.indexOf(s.dataset.ch);
    const chOn = s.dataset.ch && active > 0 && active < SH.length - 1;
    chap.style.opacity = chOn ? clamp((t - s._t - (s._ins ? 1.0 : 0)) / .4 + (SH[active - 1] && SH[active - 1].dataset.ch === s.dataset.ch ? 1 : 0)) : 0;
    chap.querySelector('.n').textContent = String(ci + 1).padStart(2, '0');
    chap.querySelector('.nm').textContent = (s.dataset.ch || '');
    chap.querySelectorAll('.dots i').forEach((d, j) => { d.className = j < ci ? 'past' : j === ci ? 'now' : ''; });
    prog.querySelector('.f').style.transform = `scaleX(${clamp(t / DUR)})`;
    const navOn = t > NAV[0].t0 - .3 && t < SH[SH.length - 1]._t + .2;
    nav.style.opacity = navOn ? Math.min(clamp((t - NAV[0].t0 + .3) / .6), 1 - clamp((t - SH[SH.length - 1]._t) / .4)) : 0;
    NAV.forEach((n, i) => { const p = clamp((t - n.t0) / (n.t1 - n.t0)); NS[i].querySelector('.f').style.transform = `scaleX(${inout(p)})`; NS[i].className = 's' + (t >= n.t0 && t < n.t1 ? ' on' : t >= n.t1 ? ' past' : ''); });
    document.getElementById('brand').style.opacity = nav.style.opacity * .9;

    // phone pose: ease from previous shot's pose
    const P0 = s._pose, prev0 = active > 0 ? SH[active - 1]._pose : OFF; const PU = .035;
    const P = P0 && { ...P0, sc: P0.sc * (1 + PU * inout(clamp((t - s._t) / s._d))) }, prev = prev0 && { ...prev0, sc: prev0.sc * (1 + PU) };
    const l = t - s._t; const q = inout((l - (s._ins ? .7 : 0)) / .9);
    const offOf = p => p ? { ...p, y: p.y + 1250, ry: p.ry - 25 } : null;
    const from = prev || offOf(P), to = P || offOf(prev);
    let pv = null;
    if (from && to) pv = { x: lerp(from.x, to.x, q), y: lerp(from.y, to.y, q), sc: lerp(from.sc, to.sc, q), ry: lerp(from.ry, to.ry, q), rz: lerp(from.rz, to.rz, q) };
    if (pv && s.dataset.zoom) {
      const base = s._t + (s.dataset.insert ? 1.1 : 0);
      s.dataset.zoom.split(';').forEach(z => { const [tt, k, fy] = z.trim().split(/\s+/); const [a0, a1] = tt.split('-').map(Number);
        const w = inout(clamp((t - base - a0) / .7)) * (1 - inout(clamp((t - base - a1) / .7))); if (w <= 0) return;
        const K = 1 + (Number(k) - 1) * w; pv.y -= (Number(fy) - .5) * 926 * pv.sc * (K - 1); pv.x -= 30 * w; pv.sc *= K; pv.ry *= (1 - w); });
    }
    if (pv) {
      const fl = Math.sin(t * .6) * 3, rr = Math.sin(t * .35) * 2.2;
      phone.style.display = 'block';
      phone.style.transform = `translate(${pv.x}px, ${pv.y + fl}px) scale(${pv.sc}) rotateY(${pv.ry + rr}deg) rotateZ(${pv.rz}deg)`;
      psh.style.left = pv.x + 'px'; psh.style.top = (pv.y + 463 * pv.sc + 10) + 'px'; psh.style.transform = `scale(${pv.sc})`; psh.style.opacity = clamp(1 - Math.abs(pv.y - 540) / 500);
      phone.querySelector('.glass').style.backgroundPosition = `${100 - ((t * 9) % 300)}% 0`;
      cap.style.left = (pv.x - 150) + 'px'; cap.style.top = (pv.y + 463 * pv.sc + 26) + 'px';
      cap.style.opacity = clamp(1 - Math.abs(pv.y - 540) / 300) * (pv.sc > .75 ? 1 : 0) * .95;
    } else { phone.style.display = 'none'; psh.style.opacity = 0; cap.style.opacity = 0; }

    // screen content: crossfade prev -> current event
    let k = -1; for (let i = 0; i < EV.length; i++) if (EV[i].t <= t) k = i;
    const waits = [];
    if (k < 0 && EV.length) k = 0;
    if (k >= 0) {
      const e = EV[k], pe = EV[k - 1];
      const p = pe ? clamp((t - e.t) / .35) : 1;
      waits.push(setImg(1, srcAt(e, t)));
      if (pe) waits.push(setImg(0, srcAt(pe, Math.min(t, e.t))));
      imgs[0].style.opacity = pe ? 1 : 0; imgs[1].style.opacity = p;
      imgs[1].style.transform = e.clip ? '' : `scale(${1 + .0 * p})`;
    }
    // highlights
    let hi = 0;
    HL.forEach(h => { if (t >= h.t0 - .1 && t < h.t1 + .3 && hi < hls.length) { const e = hls[hi++]; const q = ease((t - h.t0) / .4) * (1 - ease((t - h.t1) / .3)); e.style.left = h.x * 100 + '%'; e.style.top = h.y * 100 + '%'; e.style.width = h.w * 100 + '%'; e.style.height = h.h * 100 + '%'; e.style.opacity = q * (.8 + .2 * Math.sin(t * 5)); e.style.transform = `scale(${1.15 - .15 * ease((t - h.t0) / .4)})`; } });
    for (; hi < hls.length; hi++) hls[hi].style.opacity = 0;

    document.getElementById('fade').style.opacity = Math.max(1 - clamp(t / .5), clamp((t - (DUR - .6)) / .6));
    await Promise.all(waits);
  };
})();
