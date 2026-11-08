"""Original music for Overrun, synthesised from scratch.

Three seamless loops that share one melody, the "lantern theme":
  menu   - Lanterns:     slow and sombre, A minor
  stage  - Hold the Sky: tense and driving, A harmonic minor
  boss   - Overrun:      low droning dread on A, with B-flat grinding against it
"""
import sys
import wave

import numpy as np

SR = 32000
rng = np.random.default_rng(7)


def hz(midi):
    return 440.0 * 2 ** ((midi - 69) / 12)


NOTE = {n: i for i, n in enumerate(["C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"])}


def m(name):
    """'A4' -> midi number."""
    return NOTE[name[:-1]] + 12 * (int(name[-1]) + 1)


# ---------------------------------------------------------------------------------------------
# Building blocks
# ---------------------------------------------------------------------------------------------

def env(n, attack, decay, sustain, release):
    """ADSR envelope over n samples; release happens at the end of the note."""
    a = max(1, int(attack * SR))
    d = max(1, int(decay * SR))
    r = max(1, int(release * SR))
    e = np.full(n, sustain, dtype=np.float64)
    e[:min(a, n)] = np.linspace(0, 1, a)[:min(a, n)]
    if a < n:
        seg = min(d, n - a)
        e[a:a + seg] = np.linspace(1, sustain, d)[:seg]
    e[-min(r, n):] *= np.linspace(1, 0, min(r, n))
    return e


def saw(f, t, harmonics=40):
    out = np.zeros_like(t)
    top = int(min(harmonics, (SR / 2.2) / f))
    for k in range(1, top + 1):
        out += np.sin(2 * np.pi * k * f * t) / k
    return out * 0.55


def square(f, t, harmonics=25):
    out = np.zeros_like(t)
    top = int(min(harmonics, (SR / 2.2) / f))
    for k in range(1, top + 1, 2):
        out += np.sin(2 * np.pi * k * f * t) / k
    return out * 0.75


def tri(f, t):
    return 2 / np.pi * np.arcsin(np.sin(2 * np.pi * f * t))


def lowpass(x, cutoff, order=2):
    spec = np.fft.rfft(x)
    freqs = np.fft.rfftfreq(len(x), 1 / SR)
    spec *= 1 / np.sqrt(1 + (freqs / cutoff) ** (2 * order))
    return np.fft.irfft(spec, len(x))


def highpass(x, cutoff, order=2):
    spec = np.fft.rfft(x)
    freqs = np.fft.rfftfreq(len(x), 1 / SR)
    spec *= 1 / np.sqrt(1 + (cutoff / np.maximum(freqs, 1e-6)) ** (2 * order))
    return np.fft.irfft(spec, len(x))


def bandpass(x, low, high):
    return highpass(lowpass(x, high, 2), low, 2)


class Track:
    def __init__(self, bpm, bars, tail=4.0):
        self.bpm = bpm
        self.beat = 60.0 / bpm
        self.loop = int(round(bars * 4 * self.beat * SR))
        self.n = self.loop + int(tail * SR)
        self.stems = {}

    def stem(self, name):
        if name not in self.stems:
            self.stems[name] = np.zeros((2, self.n))
        return self.stems[name]

    def add(self, name, start_beats, signal, pan=0.0, gain=1.0):
        """Mix a mono signal into a stem at a time in beats. pan -1 (left) .. 1 (right)."""
        s = self.stem(name)
        i = int(round(start_beats * self.beat * SR))
        if i >= self.n:
            return
        sig = signal[: self.n - i] * gain
        left = np.cos((pan + 1) * np.pi / 4)
        right = np.sin((pan + 1) * np.pi / 4)
        s[0, i:i + len(sig)] += sig * left * 1.414
        s[1, i:i + len(sig)] += sig * right * 1.414

    def seconds(self, beats):
        return beats * self.beat


def reverb(stereo, decay=2.4, length=3.0, damp=5000, wet=0.3):
    n = int(length * SR)
    t = np.arange(n) / SR
    out = np.zeros_like(stereo)
    for ch in range(2):
        ir = rng.standard_normal(n) * np.exp(-6.9 * t / decay)
        ir = lowpass(ir, damp, 1)
        ir[: int(0.012 * SR)] = 0
        ir /= np.sqrt(np.sum(ir ** 2))
        size = 1 << int(np.ceil(np.log2(stereo.shape[1] + n)))
        conv = np.fft.irfft(np.fft.rfft(stereo[ch], size) * np.fft.rfft(ir, size), size)
        out[ch] = conv[: stereo.shape[1]]
    return stereo * (1 - wet) + out * wet * 2.2


def sidechain(track, kicks_beats, depth=0.55, release=0.22):
    gain = np.ones(track.n)
    t = np.arange(track.n) / SR
    for b in kicks_beats:
        k = track.seconds(b)
        mask = t >= k
        dt = t[mask] - k
        gain[mask] = np.minimum(gain[mask], 1 - depth * np.exp(-dt / (release / 3)))
    return gain


# ---------------------------------------------------------------------------------------------
# Instruments
# ---------------------------------------------------------------------------------------------

def pad_note(f, dur, attack=0.6, release=1.2, cutoff=1400, detune=0.008, brightness=30):
    n = int((dur + release) * SR)
    t = np.arange(n) / SR
    voices = sum(saw(f * (1 + d), t + rng.random(), brightness) for d in (-detune, 0, detune))
    sig = lowpass(voices / 3, cutoff, 2)
    return sig * env(n, attack, 0.3, 0.85, release)


def pluck(f, dur, decay=1.2, bright=1.0):
    """A soft, felt-piano-like note."""
    n = int((dur + decay) * SR)
    t = np.arange(n) / SR
    sig = (np.sin(2 * np.pi * f * t) +
           0.45 * bright * np.sin(2 * np.pi * 2 * f * t) * np.exp(-t * 3.5) +
           0.2 * bright * np.sin(2 * np.pi * 3 * f * t) * np.exp(-t * 6) +
           0.08 * bright * np.sin(2 * np.pi * 4.01 * f * t) * np.exp(-t * 9))
    hammer = rng.standard_normal(n) * np.exp(-t * 90) * 0.06
    return (sig * np.exp(-t / decay) + hammer) * env(n, 0.004, 0.1, 1.0, 0.08)


def bell(f, dur):
    n = int((dur + 1.6) * SR)
    t = np.arange(n) / SR
    sig = np.sin(2 * np.pi * f * t + 1.6 * np.sin(2 * np.pi * f * 3.5 * t) * np.exp(-t * 2))
    return sig * np.exp(-t * 1.6) * env(n, 0.003, 0.1, 1.0, 0.2)


def bass_note(f, dur, cutoff=700, drive=1.0, harmonics=30):
    n = int((dur + 0.05) * SR)
    t = np.arange(n) / SR
    sig = saw(f, t, harmonics) * 0.7 + np.sin(2 * np.pi * f * t) * 0.6
    sig = lowpass(sig, cutoff, 2)
    if drive > 1:
        sig = np.tanh(sig * drive) / np.tanh(drive)
    return sig * env(n, 0.005, 0.12, 0.7, 0.05)


def sub_note(f, dur):
    n = int((dur + 0.6) * SR)
    t = np.arange(n) / SR
    return np.sin(2 * np.pi * f * t) * env(n, 0.3, 0.4, 0.8, 0.6)


def lead_note(f, dur, cutoff=3200, vibrato=0.004):
    n = int((dur + 0.25) * SR)
    t = np.arange(n) / SR
    wobble = 1 + vibrato * np.sin(2 * np.pi * 5.2 * t) * np.clip(t / 0.25, 0, 1)
    phase = np.cumsum(2 * np.pi * f * wobble / SR)
    sig = np.zeros(n)
    top = int(min(24, (SR / 2.2) / f))
    for k in range(1, top + 1):
        sig += np.sin(k * phase) / k * (1 if k % 2 else 0.6)
    sig = lowpass(sig * 0.5, cutoff, 2)
    return sig * env(n, 0.02, 0.15, 0.75, 0.22)


def arp_note(f, dur, cutoff=2600):
    n = int((dur + 0.08) * SR)
    t = np.arange(n) / SR
    sig = lowpass(square(f, t, 15), cutoff, 2) * 0.6
    return sig * np.exp(-t * 7) * env(n, 0.002, 0.05, 1.0, 0.04)


def brass_stab(f, dur, cutoff=1800):
    n = int((dur + 0.3) * SR)
    t = np.arange(n) / SR
    voices = sum(saw(f * (1 + d), t, 30) for d in (-0.012, -0.004, 0.004, 0.012)) / 4
    sweep = cutoff * (0.35 + 0.65 * np.exp(-t * 6))
    # Time-varying cutoff, approximated by blending a bright and a dark copy.
    bright = lowpass(voices, cutoff, 2)
    dark = lowpass(voices, cutoff * 0.3, 2)
    mix = (sweep - cutoff * 0.35) / (cutoff * 0.65)
    sig = bright * mix + dark * (1 - mix)
    return np.tanh(sig * 1.6) * env(n, 0.012, 0.18, 0.6, 0.25)


def kick(punch=1.0, body_hz=46, decay=7.5):
    n = int(0.45 * SR)
    t = np.arange(n) / SR
    pitch = body_hz + 120 * np.exp(-t * 32)
    phase = np.cumsum(2 * np.pi * pitch / SR)
    body = np.sin(phase) * np.exp(-t * decay)
    click = lowpass(rng.standard_normal(n) * np.exp(-t * 280), 5000, 1) * 0.35 * punch
    return np.tanh((body + click) * 1.4)


def snare():
    n = int(0.32 * SR)
    t = np.arange(n) / SR
    noise = bandpass(rng.standard_normal(n), 1200, 7500) * np.exp(-t * 16)
    tone = np.sin(2 * np.pi * 185 * t) * np.exp(-t * 22) * 0.6
    return (noise * 0.9 + tone)


def hat(open_=False):
    n = int((0.28 if open_ else 0.06) * SR)
    t = np.arange(n) / SR
    noise = highpass(rng.standard_normal(n), 7000, 3)
    return noise * np.exp(-t * (9 if open_ else 70)) * 0.5


def tom(f):
    n = int(0.5 * SR)
    t = np.arange(n) / SR
    pitch = f * (1 + 0.6 * np.exp(-t * 18))
    phase = np.cumsum(2 * np.pi * pitch / SR)
    return np.sin(phase) * np.exp(-t * 6)


def riser(dur):
    n = int(dur * SR)
    t = np.arange(n) / SR
    noise = rng.standard_normal(n)
    sig = highpass(noise, 600, 2) * (t / dur) ** 2
    return sig * env(n, 0.05, 0.1, 1.0, 0.05) * 0.25


def crash():
    n = int(2.2 * SR)
    t = np.arange(n) / SR
    noise = highpass(rng.standard_normal(n), 4000, 2)
    return noise * np.exp(-t * 2.2) * 0.3


# ---------------------------------------------------------------------------------------------
# Harmony helpers
# ---------------------------------------------------------------------------------------------

def triad(root, minor):
    return [root, root + (3 if minor else 4), root + 7]


LANTERN = [("A4", 1), ("C5", 1), ("E5", 1.5), ("D5", 0.5), ("C5", 1), ("B4", 1), ("G4", 1), ("A4", 1)]
LANTERN_ANSWER = [("E5", 1), ("D5", 1), ("C5", 1.5), ("B4", 0.5), ("A4", 1), ("G4", 1), ("E4", 1), ("A4", 1)]


def melody(track, stem, start, phrase, maker, transpose=0, pan=0.0, gain=1.0, length_scale=1.0):
    beat = start
    for name, dur in phrase:
        d = dur * length_scale
        track.add(stem, beat, maker(hz(m(name) + transpose), track.seconds(d)), pan, gain)
        beat += d
    return beat


def master(track, stems_gain, reverb_stems=(), rev_wet=0.3, rev_decay=2.4, target_rms=0.14):
    dry = np.zeros((2, track.n))
    wet_send = np.zeros((2, track.n))
    for name, g in stems_gain.items():
        if name not in track.stems:
            continue
        s = track.stems[name] * g
        dry += s
        if name in reverb_stems:
            wet_send += s
    if reverb_stems:
        rev = reverb(wet_send, decay=rev_decay, wet=1.0) - wet_send
        dry += rev * rev_wet
    # Phone speakers can't play the deepest lows; cutting them leaves room for everything else.
    dry = np.vstack([highpass(dry[0], 38, 2), highpass(dry[1], 38, 2)])
    # Fold the tail back onto the start so the loop is seamless.
    loop = track.loop
    out = dry[:, :loop].copy()
    tail = dry[:, loop:]
    out[:, : tail.shape[1]] += tail
    # Gentle glue and loudness.
    rms = np.sqrt(np.mean(out ** 2))
    out *= target_rms / max(rms, 1e-9)
    out = np.tanh(out * 1.15) / np.tanh(1.15)
    peak = np.max(np.abs(out))
    if peak > 0.95:
        out *= 0.95 / peak
    return out


def write(path, stereo):
    data = (np.clip(stereo, -1, 1) * 32767).astype(np.int16).T.copy()
    with wave.open(path, "wb") as w:
        w.setnchannels(2)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(data.tobytes())


# ---------------------------------------------------------------------------------------------
# 1. Menu: "Lanterns"
# ---------------------------------------------------------------------------------------------

def menu_track():
    tr = Track(bpm=66, bars=16, tail=5.0)
    prog = [("A2", True), ("F2", False), ("D2", True), ("E2", False),
            ("A2", True), ("F2", False), ("E2", False), ("E2", False)]
    for rep in range(2):
        for i, (root, minor) in enumerate(prog):
            bar = rep * 8 + i
            start = bar * 4
            r = m(root)
            for k, note in enumerate(triad(r + 12, minor)):
                tr.add("pad", start, pad_note(hz(note), tr.seconds(4), attack=1.4, release=2.2, cutoff=750),
                       pan=(-0.5, 0, 0.5)[k], gain=0.28)
            tr.add("sub", start, sub_note(hz(r), tr.seconds(4)), gain=0.3)
            # A slow broken chord, like someone playing a music box.
            notes = triad(r + 12, minor) + [r + 24]
            for k, beat in enumerate((0, 1, 2, 3)):
                if rep == 0 and bar < 2 and k % 2:
                    continue
                tr.add("sparkle", start + beat + 0.5, pluck(hz(notes[k % 4]), tr.seconds(0.5), decay=1.4, bright=0.4), pan=(-0.6, 0.6)[k % 2], gain=0.12)
    # The lantern theme on felt piano, answered the second time round.
    melody(tr, "piano", 8, LANTERN, lambda f, d: pluck(f, d, decay=1.8, bright=0.7), transpose=-12, pan=-0.1, gain=0.6, length_scale=2)
    melody(tr, "piano", 40, LANTERN_ANSWER, lambda f, d: pluck(f, d, decay=1.8, bright=0.7), transpose=-12, pan=-0.1, gain=0.6, length_scale=2)
    # A heartbeat, very soft, under the second half.
    for bar in range(8, 16):
        tr.add("beat", bar * 4, kick(0.2) * 0.5, gain=0.28)
    return master(
        tr,
        {"pad": 1.0, "sub": 0.9, "sparkle": 1.0, "piano": 1.0, "beat": 1.0},
        reverb_stems=("pad", "sparkle", "piano"),
        rev_wet=0.55,
        rev_decay=3.6,
        target_rms=0.11,
    )


# ---------------------------------------------------------------------------------------------
# 2. Stage: "Hold the Sky"
# ---------------------------------------------------------------------------------------------

def stage_track():
    tr = Track(bpm=124, bars=32, tail=4.0)
    # A minor, F, D minor, then E major for the harmonic-minor pull back home: tense, not cheerful.
    prog = [("A2", True), ("F2", False), ("D3", True), ("E2", False)]
    kicks = []
    for bar in range(32):
        section = bar // 8                      # 0 intro-drive, 1 theme, 2 breakdown, 3 full
        root, minor = prog[bar % 4]
        r = m(root)
        start = bar * 4
        chord = triad(r + 12, minor)

        for k, note in enumerate(chord):
            tr.add("pad", start, pad_note(hz(note), tr.seconds(4), attack=0.15, release=0.6, cutoff=1100),
                   pan=(-0.6, 0, 0.6)[k], gain=0.2)

        breakdown = section == 2 and bar % 8 < 6
        if not breakdown:
            for b in range(4):
                tr.add("kick", start + b, kick(1.2, body_hz=55, decay=11), gain=0.68)
                kicks.append(start + b)
            for b in range(4):
                tr.add("hat", start + b + 0.5, hat(open_=(b == 3 and bar % 2)), pan=0.25, gain=0.5)
            if section >= 1:
                for b in (1, 3):
                    tr.add("snare", start + b, snare(), gain=0.5)
                for b in range(8):
                    tr.add("hat", start + b * 0.5 + 0.25, hat(), pan=-0.3, gain=0.18)
        # Off-beat bass that drives everything forward.
        for b in range(8):
            octave = 12 if b % 4 == 3 else 0
            if breakdown and b % 2:
                continue
            tr.add("bass", start + b * 0.5 + 0.25, bass_note(hz(r + octave + 12), tr.seconds(0.25), cutoff=1300), gain=0.42)
        # Sixteenth-note arpeggio climbing the chord.
        arp = [chord[0], chord[2], chord[1] + 12, chord[2]]
        for s in range(16):
            if section == 0 and bar < 2:
                break
            tr.add("arp", start + s * 0.25, arp_note(hz(arp[s % 4]), tr.seconds(0.2), cutoff=1500),
                   pan=0.5 if s % 2 else -0.5, gain=0.2 if not breakdown else 0.26)

    # The lantern theme takes the lead, then returns harmonised for the final section.
    lead = lambda f, d: lead_note(f, d, cutoff=2200)
    melody(tr, "lead", 32, LANTERN, lead, gain=0.42)
    melody(tr, "lead", 48, LANTERN_ANSWER, lead, gain=0.42)
    melody(tr, "lead", 96, LANTERN, lead, gain=0.3)
    melody(tr, "lead", 96, LANTERN, lead, transpose=-5, pan=0.4, gain=0.18)
    melody(tr, "lead", 112, LANTERN_ANSWER, lead, gain=0.3)
    melody(tr, "lead", 112, LANTERN_ANSWER, lead, transpose=-5, pan=0.4, gain=0.18)
    # The breakdown builds back up into the last section.
    tr.add("fx", 88, riser(tr.seconds(8)), gain=1.0)
    tr.add("fx", 96, crash(), gain=0.8)
    tr.add("fx", 0, crash(), gain=0.6)

    duck = sidechain(tr, kicks, depth=0.45)
    for name in ("pad", "arp", "bass"):
        if name in tr.stems:
            tr.stems[name] *= duck
    return master(
        tr,
        {"kick": 1.0, "snare": 1.0, "hat": 0.9, "bass": 1.0, "pad": 1.0, "arp": 1.0, "lead": 1.0, "fx": 1.0},
        reverb_stems=("pad", "arp", "lead", "snare"),
        rev_wet=0.28,
        rev_decay=1.8,
        target_rms=0.15,
    )


# ---------------------------------------------------------------------------------------------
# 3. Boss: "Overrun"
# ---------------------------------------------------------------------------------------------

def drone_note(f, dur, cutoff=420, wobble_hz=0.15):
    """A long, dark sustained tone whose filter slowly opens and closes."""
    n = int((dur + 1.5) * SR)
    t = np.arange(n) / SR
    voices = sum(saw(f * (1 + d), t + rng.random(), 18) for d in (-0.006, 0.0, 0.006)) / 3
    dark = lowpass(voices, cutoff * 0.6, 2)
    open_ = lowpass(voices, cutoff * 1.6, 2)
    mix = 0.5 + 0.5 * np.sin(2 * np.pi * wobble_hz * t)
    return (dark * (1 - mix) + open_ * mix) * env(n, 1.5, 0.5, 0.9, 1.5)


def throb_note(f, dur, cutoff=520):
    """One pulse of the throbbing low synth."""
    n = int((dur + 0.04) * SR)
    t = np.arange(n) / SR
    sig = lowpass(saw(f, t, 24) * 0.7 + np.sin(2 * np.pi * f * t) * 0.5, cutoff, 2)
    return np.tanh(sig * 2.2) / np.tanh(2.2) * np.exp(-t * 9) * env(n, 0.004, 0.05, 1.0, 0.03)


def cello_swell(f, dur):
    """A slow bowed swell: rises and falls rather than hitting."""
    n = int((dur + 0.6) * SR)
    t = np.arange(n) / SR
    wobble = 1 + 0.004 * np.sin(2 * np.pi * 5.5 * t)
    phase = np.cumsum(2 * np.pi * f * wobble / SR)
    sig = np.zeros(n)
    for k in range(1, int(min(16, (SR / 2.2) / f)) + 1):
        sig += np.sin(k * phase) / k
    sig = lowpass(sig * 0.6, 900, 2)
    shape = np.sin(np.pi * np.clip(t / (dur + 0.3), 0, 1)) ** 1.5
    return sig * shape


def boom():
    """A deep, slow drum hit that rolls rather than snaps."""
    n = int(1.2 * SR)
    t = np.arange(n) / SR
    pitch = 52 + 60 * np.exp(-t * 18)
    phase = np.cumsum(2 * np.pi * pitch / SR)
    body = np.sin(phase) * np.exp(-t * 3.2)
    thud = lowpass(rng.standard_normal(n) * np.exp(-t * 40), 900, 2) * 0.5
    return np.tanh((body + thud) * 1.6)


def boss_track():
    """Dread rather than speed: a droning A, a throbbing pulse and B-flat grinding against it."""
    tr = Track(bpm=120, bars=32, tail=6.0)
    # Each pair of bars rests on a root; the pulse and swells move while the drone holds A.
    roots = ["A1", "A1", "A#1", "A1", "F1", "E1", "A#1", "A1"]
    kicks = []
    for bar in range(32):
        section = bar // 8
        r = m(roots[bar % 8])
        start = bar * 4
        if bar % 4 == 0:
            tr.add("drone", start, drone_note(hz(m("A1")), tr.seconds(16)), gain=0.5)
            tr.add("drone", start, drone_note(hz(m("A2")), tr.seconds(16), cutoff=520, wobble_hz=0.11), pan=0.3, gain=0.26)
        # The throb: sixteenths that accent like a heartbeat under pressure.
        for s16 in range(16):
            accent = 1.0 if s16 % 4 == 0 else (0.75 if s16 % 4 == 2 else 0.5)
            tr.add("throb", start + s16 * 0.25, throb_note(hz(r + 12), tr.seconds(0.2)), gain=0.34 * accent)
        # The grinding cluster: A against B-flat, with the fifth above.
        if bar % 2 == 0:
            for k, note in enumerate(("A3", "A#3", "E4")):
                tr.add("cluster", start, pad_note(hz(m(note)), tr.seconds(8), attack=2.5, release=2.5, cutoff=650, brightness=14),
                       pan=(-0.6, 0.6, 0)[k], gain=(0.16, 0.13, 0.1)[k])
        # Slow bowed swells from the second section on.
        if section >= 1 and bar % 2 == 1:
            tr.add("cello", start, cello_swell(hz(r + 12), tr.seconds(4)), pan=-0.3, gain=0.32)
            tr.add("cello", start, cello_swell(hz(r + 19), tr.seconds(4)), pan=0.3, gain=0.2)
        # Sparse, booming drums once the fight is under way.
        if section >= 1:
            for b in (0, 2.75):
                tr.add("boom", start + b, boom(), gain=0.7)
                kicks.append(start + b)
            if section >= 2:
                tr.add("snare", start + 2, snare(), gain=0.45)
        if bar % 8 == 7:
            for i, f in enumerate((120, 100, 82, 68)):
                tr.add("tom", start + 2 + i * 0.5, tom(f), pan=(-0.5, -0.15, 0.15, 0.5)[i], gain=0.55)
            tr.add("fx", start, riser(tr.seconds(4)), gain=0.35)

    # The lantern theme, low and in the shadow of the drone.
    dark = [("A3", 1), ("C4", 1), ("E4", 1.5), ("D4", 0.5), ("C4", 1), ("A#3", 1), ("G3", 1), ("A3", 1)]
    dark_answer = [("E4", 1), ("D4", 1), ("C4", 1.5), ("A#3", 0.5), ("A3", 1), ("G3", 1), ("F3", 1), ("A3", 1)]
    lead = lambda f, d: lead_note(f, d, cutoff=1100, vibrato=0.006)
    melody(tr, "lead", 64, dark, lead, gain=0.5, length_scale=2)
    melody(tr, "lead", 96, dark_answer, lead, gain=0.5, length_scale=2)
    melody(tr, "lead", 96, dark_answer, lead, transpose=-12, pan=0.25, gain=0.3, length_scale=2)

    duck = sidechain(tr, kicks, depth=0.3, release=0.3)
    for name in ("throb", "cluster", "cello"):
        if name in tr.stems:
            tr.stems[name] *= duck
    return master(
        tr,
        {"drone": 1.0, "throb": 1.0, "cluster": 1.0, "cello": 1.0, "boom": 1.0, "snare": 1.0,
         "tom": 1.0, "fx": 1.0, "lead": 1.0},
        reverb_stems=("cluster", "cello", "boom", "snare", "tom", "lead"),
        rev_wet=0.4,
        rev_decay=3.4,
        target_rms=0.15,
    )


if __name__ == "__main__":
    out_dir = sys.argv[1]
    for name, fn in (("music_menu", menu_track), ("music_stage", stage_track), ("music_boss", boss_track)):
        audio = fn()
        write(f"{out_dir}/{name}.wav", audio)
        rms = np.sqrt(np.mean(audio ** 2))
        seam = np.max(np.abs(audio[:, 0] - audio[:, -1]))
        print(f"{name}: {audio.shape[1] / SR:.1f}s  peak {np.max(np.abs(audio)):.2f}  rms {rms:.3f}  loop seam jump {seam:.4f}")
