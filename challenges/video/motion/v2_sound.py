"""Music bed + sound effects for the v2 videos, timed from ../v2/timing.<video>.json.
usage: python3 v2_sound.py unstoppable|zingo out.wav
Reuses the synth helpers of sound.py (everything is synthesized; no samples)."""
import sys, json, wave
import numpy as np
name, out = sys.argv[1], sys.argv[2]
T = json.load(open(f'../v2/timing.{name}.json'))
DUR = T['duration']
src = open('sound.py').read()
helpers = src.split('# Music:')[0].replace("float(sys.argv[2]) if len(sys.argv) > 2 else 90.0", repr(DUR))
fxdefs = src[src.index('def whoosh'):src.index('for at, sec, gain in')]
g = {}
exec(helpers, g); g['midi'] = g['midi']; exec(fxdefs, g)
globals().update({k: g[k] for k in ['SR', 'N', 'rng', 't_axis', 'lp', 'hp', 'env', 'place', 'midi', 'reverb', 'whoosh', 'tick', 'pop', 'shimmer', 'bell', 'scan']})

shots = T['shots']
ins = [s for s in shots if s['voice_at'] - s['start'] > 1.0 and s['shot'] > 1]
BPM = 96 if name == 'unstoppable' else 100
BAR = 4 * 60 / BPM
CH = ([[50, 57, 60, 64, 65], [46, 53, 57, 60, 62], [41, 53, 57, 60, 64], [48, 55, 59, 62, 67]] if name == 'unstoppable'
      else [[45, 52, 57, 60, 64], [41, 48, 53, 57, 60], [43, 50, 55, 59, 62], [40, 47, 52, 55, 59]])
music = np.zeros((2, N))
for b in range(0, int(DUR / BAR) + 2, 2):
    start, length, chord = b * BAR, 2 * BAR, CH[(b // 2) % 4]
    tt = t_axis(length + 1.5); pad = np.zeros_like(tt)
    for m in chord[1:]:
        for det in (-0.07, 0.0, 0.07):
            ph = rng.uniform(0, 2 * np.pi); f = midi(m) * 2 ** (det / 12)
            pad += np.sign(np.sin(2 * np.pi * f * tt + ph)) * 0.25 + np.sin(2 * np.pi * f * tt + ph)
    pad = lp(pad, 2200) * env(len(tt), 1.6, 1.4, hold=length - 1.6) * 0.014
    sub = np.sin(2 * np.pi * midi(chord[0] - 12) * tt) * env(len(tt), .4, .9, hold=length - .6) * 0.07
    place(music, pad, start, pan=-.25); place(music, pad * .9, start + .011, pan=.25); place(music, sub, start)
first_ch = shots[1]['start']
step = 60 / BPM / 2; pat = [0, 2, 3, 4, 2, 3, 1, 3]
for i in range(int(DUR / step)):
    at = i * step
    if at < first_ch or at > DUR - 6: continue
    chord = CH[(int(at / BAR) // 2) % 4]; m = chord[1:][pat[i % 8] % 4] + 24
    tt = t_axis(1.2); f = midi(m)
    tone = (np.sin(2 * np.pi * f * tt) + .3 * np.sin(2 * np.pi * 2 * f * tt)) * env(len(tt), .003, .45) * (0.1 if i % 2 == 0 else 0.07)
    place(music, lp(tone, 4000), at, pan=.35 if i % 2 else -.35)
beat_on = [s['start'] for s in shots if s.get('chapter') in ('How it works', 'Proof')]
lo, hi = min(beat_on), max(s['start'] + s['dur'] for s in shots if s.get('chapter') in ('How it works', 'Proof'))
for i in range(int(DUR / (60 / BPM))):
    at = i * 60 / BPM
    if lo <= at < hi:
        tt = t_axis(.4)
        place(music, np.sin(2 * np.pi * (48 + 60 * np.exp(-tt * 35)) * tt) * env(len(tt), .002, .22) * .12, at)
        place(music, hp(rng.standard_normal(int(.08 * SR)), 7000) * env(int(.08 * SR), .002, .05) * .05, at + 60 / BPM / 2, pan=.2)
tg = np.arange(N) / SR
music *= np.interp(tg, [0, 2.5, DUR - 4, DUR], [.0, .85, .85, 0])
music = reverb(music, 3.6, .38)

fx = np.zeros((2, N))
for s in shots[1:]:
    place(fx, whoosh(.9, True, .16), max(0, s['start'] - .5), pan=-.2)
    place(fx, whoosh(.9, True, .16), max(0, s['start'] - .5) + .015, pan=.2)
for s in ins:
    place(fx, whoosh(1.4, True, .26), s['start'] - .2)
    place(fx, bell(74, .1), s['start'] + .3); place(fx, shimmer(.05, 86), s['start'] + .35)
for s in shots:
    if s['id'] in ('tests',):
        for j in range(14): place(fx, tick(1800 + 60 * j, .06 * (1 - j / 16)), s['voice_at'] + .05 + 2.2 * (1 - (1 - j / 14) ** (1 / 3)))
        place(fx, pop(.22), s['voice_at'] + 2.3)
    if s['id'] in ('scen',):
        for j in range(8): place(fx, tick(2400, .09), s['voice_at'] - .25 + .8 + .3 * j, pan=.3)
    if s['id'] in ('problem', 'solution'):
        for j, d in enumerate([1.4, 2.9, 4.6] if s['id'] == 'problem' else [1.0, 1.6, 2.2, 2.8, 3.4]):
            place(fx, pop(.16), s['start'] + 1.1 + d, pan=-.3 + .15 * j)
    if s['id'] == 'bugs':
        place(fx, pop(.3), s['start'] + 5.0); place(fx, whoosh(.5, False, .15), s['start'] + 7.6); place(fx, bell(79, .14), s['start'] + 8.2)
end = shots[-1]['start']
place(fx, bell(74, .16), end + .2); place(fx, bell(81, .08), end + .55, pan=.3); place(fx, bell(69, .1), end + 1.2, pan=-.3)
fx = reverb(fx, 1.8, .22)
mix = music * .9 + fx
mix = np.stack([hp(mix[0], 40, 4), hp(mix[1], 40, 4)])
fade = np.ones(N); fade[-int(1.2 * SR):] = np.linspace(1, 0, int(1.2 * SR)) ** 2
mix *= fade; mix /= np.max(np.abs(mix)) + 1e-9; mix *= .89
with wave.open(out, 'wb') as w:
    w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR); w.writeframes((mix.T * 32767).astype(np.int16).tobytes())
print('seconds', DUR)
