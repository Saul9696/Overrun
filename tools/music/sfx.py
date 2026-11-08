"""Original sound effects for Overrun, synthesised from scratch.

  sfx_beam_charge - the flagship's strike node charging: a rising, crackling whine
  sfx_beam_fire   - the lance igniting: a deep roar with a sizzling edge
  sfx_bomb        - Kade's bomb: a deep shockwave thump with a bright ring spreading out
"""
import sys
import wave

import numpy as np

SR = 22050
rng = np.random.default_rng(11)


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


def saw_phase(phase, harmonics=30):
    out = np.zeros_like(phase)
    for k in range(1, harmonics + 1):
        out += np.sin(k * phase) / k
    return out * 0.55


def fade(x, attack, release):
    n = len(x)
    a = int(attack * SR)
    r = int(release * SR)
    e = np.ones(n)
    if a:
        e[:a] = np.linspace(0, 1, a)
    if r:
        e[-r:] *= np.linspace(1, 0, r)
    return x * e


def beam_charge(duration=1.6):
    n = int(duration * SR)
    t = np.arange(n) / SR
    p = t / duration
    # A whine that climbs and speeds up its wobble as it charges.
    pitch = 180 + 720 * p ** 1.6
    wobble = 1 + 0.03 * np.sin(2 * np.pi * (6 + 20 * p) * t)
    phase = np.cumsum(2 * np.pi * pitch * wobble / SR)
    whine = lowpass(saw_phase(phase, 12), 2600, 2) * (0.25 + 0.75 * p)
    # Electrical crackle that grows denser.
    sparks = rng.random(n) < (0.002 + 0.02 * p)
    crackle = highpass(sparks * rng.standard_normal(n), 2500, 2) * 3 * p
    sub = np.sin(2 * np.pi * 55 * t) * 0.3 * p
    return fade(whine + crackle + sub, 0.05, 0.04)


def beam_fire(duration=1.7):
    n = int(duration * SR)
    t = np.arange(n) / SR
    # The roar: a low, distorted, pulsing tone.
    pulse = 1 + 0.25 * np.sin(2 * np.pi * 17 * t)
    phase = np.cumsum(2 * np.pi * 55 * (1 + 0.01 * np.sin(2 * np.pi * 3 * t)) / SR)
    roar = np.tanh(saw_phase(phase, 30) * 2.5) * pulse
    roar = lowpass(roar, 1400, 2)
    # The sizzle along the beam's edge.
    sizzle = lowpass(highpass(rng.standard_normal(n), 900, 2), 6000, 2) * 0.35 * pulse
    # A hard ignition hit at the start.
    ignite = np.sin(np.cumsum(2 * np.pi * (40 + 160 * np.exp(-t * 20)) / SR)) * np.exp(-t * 6) * 1.2
    body = (roar * 0.8 + sizzle + ignite) * np.clip(1.15 - t / duration, 0, 1)
    return fade(body, 0.005, 0.25)


def bomb(duration=1.4):
    n = int(duration * SR)
    t = np.arange(n) / SR
    # A deep thump falling in pitch, felt more than heard.
    thump = np.sin(np.cumsum(2 * np.pi * (35 + 110 * np.exp(-t * 7)) / SR)) * np.exp(-t * 2.6)
    blast = lowpass(rng.standard_normal(n), 1800, 2) * np.exp(-t * 5) * 0.9
    # The shockwave: a bright ring that sweeps outward and fades.
    ring_pitch = 2200 - 1400 * (1 - np.exp(-t * 3))
    ring = np.sin(np.cumsum(2 * np.pi * ring_pitch / SR)) * np.exp(-t * 3.2) * 0.22
    shimmer = highpass(rng.standard_normal(n), 5000, 2) * np.exp(-t * 4) * 0.25
    return fade(np.tanh((thump * 1.3 + blast + ring + shimmer) * 1.2), 0.003, 0.3)


def write(path, x, peak=0.9):
    x = x / max(np.max(np.abs(x)), 1e-9) * peak
    data = (x * 32767).astype(np.int16)
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(data.tobytes())


if __name__ == "__main__":
    out = sys.argv[1]
    for name, fn in (("sfx_beam_charge", beam_charge), ("sfx_beam_fire", beam_fire), ("sfx_bomb", bomb)):
        sound = fn()
        write(f"{out}/{name}.wav", sound)
        print(f"{name}: {len(sound) / SR:.2f}s")
