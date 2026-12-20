"""Music bed and sound effects for the Unstoppable motion video, synthesized from scratch.

usage: python3 sound.py out.wav [duration]
Every sound is generated here; no samples are loaded. Event times follow
unstoppable.template.html.
"""
import sys
import numpy as np
from scipy.signal import butter, sosfilt, fftconvolve

SR = 48000
DUR = float(sys.argv[2]) if len(sys.argv) > 2 else 90.0
N = int(SR * DUR)
rng = np.random.default_rng(7)


def t_axis(sec):
    return np.arange(int(SR * sec)) / SR


def lp(x, f, order=2):
    return sosfilt(butter(order, f, 'low', fs=SR, output='sos'), x)


def hp(x, f, order=2):
    return sosfilt(butter(order, f, 'high', fs=SR, output='sos'), x)


def bp(x, lo, hi, order=2):
    return sosfilt(butter(order, [lo, hi], 'band', fs=SR, output='sos'), x)


def env(n, a, r, hold=0.0):
    e = np.ones(n)
    ai, ri = max(int(a * SR), 1), max(int(r * SR), 1)
    e[:ai] = np.linspace(0, 1, ai) ** 2
    start = min(n, ai + int(hold * SR))
    tail = n - start
    e[start:] = np.exp(-np.arange(tail) / ri * 5)
    return e


def place(buf, x, at, gain=1.0, pan=0.0):
    i = int(at * SR)
    if i >= buf.shape[1]:
        return
    x = x[: buf.shape[1] - i]
    buf[0, i:i + len(x)] += x * gain * np.sqrt((1 - pan) / 2) * np.sqrt(2)
    buf[1, i:i + len(x)] += x * gain * np.sqrt((1 + pan) / 2) * np.sqrt(2)


def midi(m):
    return 440.0 * 2 ** ((m - 69) / 12)


def reverb(x, sec=3.2, mix=0.35):
    n = int(sec * SR)
    ir = rng.standard_normal((2, n)) * np.exp(-np.arange(n) / n * 7)
    ir = np.stack([lp(ir[0], 6000), lp(ir[1], 5500)])
    wet = np.stack([fftconvolve(x[0], ir[0])[: x.shape[1]], fftconvolve(x[1], ir[1])[: x.shape[1]]])
    wet /= np.max(np.abs(wet)) + 1e-9
    wet *= np.max(np.abs(x)) + 1e-9
    return x * (1 - mix) + wet * mix


# Music: four-bar chords at 96 bpm, D minor colour, pad + sub + soft plucked arpeggio.
BPM = 96
BAR = 4 * 60 / BPM
CHORDS = [[50, 57, 60, 64, 65], [46, 53, 57, 60, 62], [41, 53, 57, 60, 64], [48, 55, 59, 62, 67]]
music = np.zeros((2, N))
section_gain = lambda tt: np.interp(tt, [0, 3, 55, 56.5, 70.5, 71.5, 81.5, 83, 88.5, 90], [0, .8, .8, .55, .9, 1.0, 1.0, .45, .45, 0])

n_bars = int(DUR / BAR) + 2
for b in range(n_bars):
    start = b * BAR
    chord = CHORDS[(b // 2) % 4]
    length = 2 * BAR if b % 2 == 0 else 0
    if not length:
        continue
    tt = t_axis(length + 1.5)
    pad = np.zeros_like(tt)
    for m in chord[1:]:
        for det in (-0.07, 0.0, 0.07):
            ph = rng.uniform(0, 2 * np.pi)
            f = midi(m) * 2 ** (det / 12)
            pad += np.sign(np.sin(2 * np.pi * f * tt + ph)) * 0.25 + np.sin(2 * np.pi * f * tt + ph)
    pad = lp(pad, 2400) * env(len(tt), 1.6, 1.4, hold=length - 1.6) * 0.014
    sub = np.sin(2 * np.pi * midi(chord[0] - 12) * tt) * env(len(tt), .4, .9, hold=length - .6) * 0.07
    place(music, pad, start, pan=-.25)
    place(music, pad * .9, start + .011, pan=.25)
    place(music, sub, start)

step = 60 / BPM / 2
pattern = [0, 2, 3, 4, 2, 3, 1, 3]
for i in range(int(DUR / step)):
    at = i * step
    if at < 5.6 or 81.6 < at:
        continue
    chord = CHORDS[(int(at / BAR) // 2) % 4]
    m = chord[1:][pattern[i % 8] % 4] + 24
    tt = t_axis(1.2)
    f = midi(m)
    tone = (np.sin(2 * np.pi * f * tt) + .3 * np.sin(2 * np.pi * 2 * f * tt) + .1 * np.sin(2 * np.pi * 3 * f * tt))
    tone *= env(len(tt), .003, .45) * (0.11 if i % 2 == 0 else 0.075)
    place(music, lp(tone, 4200), at, pan=.35 if i % 2 else -.35)

# Soft kick and shaker from the tenge section to the stats section.
for i in range(int(DUR / (60 / BPM))):
    at = i * 60 / BPM
    if 20.4 <= at < 55 or 71.2 <= at < 81.4:
        tt = t_axis(.4)
        kick = np.sin(2 * np.pi * (48 + 60 * np.exp(-tt * 35)) * tt) * env(len(tt), .002, .22) * .14
        place(music, kick, at)
    if 29.6 <= at < 55 or 71.2 <= at < 81.4:
        sh = hp(rng.standard_normal(int(.08 * SR)), 7000) * env(int(.08 * SR), .002, .05) * .06
        place(music, sh, at + 60 / BPM / 2, pan=.2)

gain = section_gain(np.arange(N) / SR)
music *= gain
music = reverb(music, 3.6, .38)

# Sound effects.
fx = np.zeros((2, N))


def whoosh(sec, up=True, gain=.25):
    n = int(sec * SR)
    noise = rng.standard_normal(n)
    out = np.zeros(n)
    edges = np.linspace(0, 1, 24)
    for k in range(23):
        a, b = int(edges[k] * n), int(edges[k + 1] * n)
        c = 300 + 3500 * (edges[k] if up else 1 - edges[k])
        out[a:b] = bp(noise, c * .7, min(c * 1.4, 20000))[a:b]
    shape = np.sin(np.linspace(0, np.pi, n)) ** 2
    return out * shape * gain


def tick(f=2400, gain=.18):
    tt = t_axis(.12)
    return np.sin(2 * np.pi * f * tt) * env(len(tt), .001, .05) * gain


def pop(gain=.3):
    tt = t_axis(.35)
    f = 320 + 520 * np.exp(-tt * 18)
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * env(len(tt), .004, .16) * gain


def shimmer(gain=.12, base=88):
    out = np.zeros(int(1.8 * SR))
    tt = t_axis(1.8)
    for k, m in enumerate([base, base + 7, base + 12]):
        part = np.sin(2 * np.pi * midi(m) * tt) * env(len(tt), .005, .9)
        out[int(k * .06 * SR):] += part[: len(out) - int(k * .06 * SR)]
    return out * gain


def bell(m, gain=.2):
    tt = t_axis(4)
    f = midi(m)
    x = sum(a * np.sin(2 * np.pi * f * r * tt) * np.exp(-tt * d) for a, r, d in [(1, 1, 1.1), (.5, 2.01, 1.8), (.25, 3.0, 2.6), (.15, 4.2, 3.5)])
    return x * gain


def scan(sec, gain=.12):
    n = int(sec * SR)
    tt = t_axis(sec)
    f = 900 + 2600 * tt / sec
    tone = np.sin(2 * np.pi * np.cumsum(f) / SR) * .4 + bp(rng.standard_normal(n), 2500, 9000) * .6
    return tone * np.sin(np.linspace(0, np.pi, n)) * gain


for at, sec, gain in [(3.9, 2.1, .32), (8.6, 1.0, .16), (16.2, 2.0, .26), (18.2, 2.0, .2), (37.5, 1.2, .24), (38.7, 1.3, .22), (53.5, 2.5, .3)]:
    place(fx, whoosh(sec, True, gain), at, pan=-.2)
    place(fx, whoosh(sec, True, gain), at + .015, pan=.2)
for at in [11.2, 17.4, 21.4, 29.6, 38.6, 43.0, 47.0, 50.6]:
    place(fx, tick(1800, .08), at)
for at in [7.2, 12.6, 23.6, 31.0, 32.8, 40.6]:
    place(fx, tick(2600, .14), at, pan=.3)
for at in [7.6, 12.9, 24.0]:
    place(fx, pop(.28), at, pan=.25)
for at in [44.0, 48.0, 51.6]:
    place(fx, scan(1.1, .14), at)
    place(fx, shimmer(.05, 93), at + 1.0)
uri_len = 6 + 23 + 8 + 4 + 6 + 23 + 7 + 18
for i in range(uri_len):
    k = i / uri_len
    at = 31.4 + 3.0 * (1 - (1 - k) ** (1 / 5))
    place(fx, hp(rng.standard_normal(int(.02 * SR)), 3000) * env(int(.02 * SR), .0005, .01) * .06, at, pan=rng.uniform(-.3, .3))
for k in range(5):
    place(fx, tick(1500 + 200 * k, .07), 56.4 + k * .3)
for at in [60.4, 62.0, 65.2]:
    place(fx, shimmer(.09, 86), at)
for at, f in [(72.2, 2000), (72.5, 2200), (72.8, 2400)]:
    for j in range(10):
        place(fx, tick(f, .05 * (1 - j / 12)), at + 1.6 * (1 - (1 - j / 10) ** (1 / 5)))
for at in [.4, 5.6, 17.6, 20.4, 29.6, 40.4, 56.2, 71.2]:
    place(fx, whoosh(.7, False, .07), at)
place(fx, bell(74, .16), 82.0)
place(fx, bell(81, .08), 82.35, pan=.3)
place(fx, bell(69, .1), 83.0, pan=-.3)
place(fx, bell(74, .12), 86.8)
place(fx, shimmer(.06, 86), 86.9)

place(fx, shimmer(.09, 86), 55.85)
place(fx, bell(62, .14), 55.9)
place(fx, bell(74, .08), 55.95, pan=.2)
place(fx, whoosh(1.3, True, .24), 67.3)
place(fx, pop(.2), 68.0)
place(fx, whoosh(.6, False, .12), 69.0)
fx = reverb(fx, 1.8, .22)
mix = music * 0.9 + fx
mix = np.stack([hp(mix[0], 40, 4), hp(mix[1], 40, 4)])
COLD = 3.5
cold = np.zeros((2, int(COLD * SR)))
for i in range(17):
    k = (i + 1) / 17
    at = .3 + 1.4 * (1 - (1 - k) ** (1 / 5))
    place(cold, hp(rng.standard_normal(int(.025 * SR)), 2500) * env(int(.025 * SR), .0005, .012) * .16, at, pan=rng.uniform(-.2, .2))
tt = t_axis(COLD)
place(cold, np.sin(2 * np.pi * midi(38) * tt) * np.sin(np.linspace(0, np.pi, len(tt))) ** 2 * .05, 0)
place(cold, bell(86, .05), 1.9, pan=.2)
place(cold, scan(.7, .08), 1.85)
place(cold, whoosh(1.0, True, .22), 2.7)
mix = np.concatenate([cold, mix], axis=1)
N = mix.shape[1]
fade = np.ones(N)
fade[-int(1.2 * SR):] = np.linspace(1, 0, int(1.2 * SR)) ** 2
mix *= fade
mix /= np.max(np.abs(mix)) + 1e-9
mix *= 0.89
pcm = (mix.T * 32767).astype(np.int16)

import wave
with wave.open(sys.argv[1], 'wb') as w:
    w.setnchannels(2)
    w.setsampwidth(2)
    w.setframerate(SR)
    w.writeframes(pcm.tobytes())
print('seconds', DUR)
