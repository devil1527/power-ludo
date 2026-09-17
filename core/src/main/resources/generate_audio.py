"""
generate_audio.py - Generates all audio assets for Hidden Powers Ludo.
Uses only Python stdlib (wave, math, struct, random) - no numpy needed.

Run from the resources/ directory:  python generate_audio.py
"""

import wave, struct, math, os, random

SAMPLE_RATE = 44100

def write_wav(path, samples, sr=SAMPLE_RATE):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with wave.open(path, 'w') as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(sr)
        data = b''.join(struct.pack('<h', max(-32768, min(32767, int(s * 32767)))) for s in samples)
        wf.writeframes(data)
    print(f"  Written: {path}  ({len(samples)/sr:.2f}s)")

def sine(freq, dur, amp=1.0):
    n = int(dur * SAMPLE_RATE)
    return [amp * math.sin(2 * math.pi * freq * i / SAMPLE_RATE) for i in range(n)]

def noise(dur, amp=1.0):
    n = int(dur * SAMPLE_RATE)
    return [amp * (random.random() * 2 - 1) for _ in range(n)]

def env(samples, attack=0.01, decay=0.05, sustain=0.7, release=0.15):
    n = len(samples)
    sr = SAMPLE_RATE
    a, d, r = int(attack * sr), int(decay * sr), int(release * sr)
    s_len = max(0, n - a - d - r)
    result = []
    for i, s in enumerate(samples):
        if i < a:
            g = i / max(a, 1)
        elif i < a + d:
            g = 1.0 - (i - a) / max(d, 1) * (1.0 - sustain)
        elif i < a + d + s_len:
            g = sustain
        else:
            remaining = n - i
            g = sustain * (remaining / max(r, 1)) if r > 0 else 0
        result.append(s * g)
    return result

def fade_in(samples, duration):
    n = min(int(duration * SAMPLE_RATE), len(samples))
    result = list(samples)
    for i in range(n):
        result[i] *= i / n
    return result

def fade_out(samples, duration):
    n = min(int(duration * SAMPLE_RATE), len(samples))
    result = list(samples)
    for i in range(n):
        result[-(i+1)] *= i / n
    return result

def norm(samples, target=0.88):
    peak = max(abs(x) for x in samples) or 1.0
    return [x / peak * target for x in samples]

# === SFX ===

def make_roar_lion():
    dur = 1.2
    n = int(dur * SAMPLE_RATE)
    raw = []
    for i in range(n):
        t = i / SAMPLE_RATE
        v = (0.6 * math.sin(2*math.pi*80*t) +
             0.3 * math.sin(2*math.pi*120*t) +
             0.4 * math.sin(2*math.pi*60*t) +
             0.25 * (random.random()*2-1))
        raw.append(v)
    return fade_out(env(raw, 0.05, 0.1, 0.75, 0.3), 0.4)

def make_roar_elephant():
    dur = 1.0
    n = int(dur * SAMPLE_RATE)
    raw = []
    for i in range(n):
        t = i / SAMPLE_RATE
        freq = 200 + (350-200) * (t/dur)
        v = (0.5*math.sin(2*math.pi*freq*t) +
             0.25*math.sin(2*math.pi*freq*2*t) +
             0.15*math.sin(2*math.pi*freq*3*t))
        raw.append(v)
    return fade_out(env(raw, 0.02, 0.08, 0.8, 0.2), 0.3)

def make_roar_eagle():
    dur = 0.9
    n = int(dur * SAMPLE_RATE)
    raw = []
    phase = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        vibrato = math.sin(2*math.pi*12*t)*80
        freq = 1800 + vibrato
        phase += 2*math.pi*freq/SAMPLE_RATE
        v = 0.6*math.sin(phase) + 0.2*math.sin(phase*1.5)
        raw.append(v)
    return fade_out(env(raw, 0.01, 0.05, 0.7, 0.25), 0.3)

def make_roar_horse():
    dur = 1.1
    n = int(dur * SAMPLE_RATE)
    raw = []
    phase = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        p = t / dur
        if p < 0.4:
            freq = 400 + p/0.4*600
        else:
            freq = 1000 - (p-0.4)/0.6*700
        phase += 2*math.pi*freq/SAMPLE_RATE
        v = 0.5*math.sin(phase) + 0.2*math.sin(phase*2)
        raw.append(v)
    return fade_out(env(raw, 0.03, 0.1, 0.65, 0.35), 0.4)

def make_dice_roll():
    dur = 0.44
    n_samples = int(dur * SAMPLE_RATE)
    samples = [0.0] * n_samples

    # Physical dice acoustic impact model: resin modal resonance + wood table thump + edge transient
    def add_dice_impact(t_sec, intensity, f_resin=2600.0, f_thud=220.0, decay_resin=0.009, decay_thud=0.035):
        start_idx = int(t_sec * SAMPLE_RATE)
        phase_r1 = random.random() * math.pi * 2
        phase_r2 = random.random() * math.pi * 2
        phase_th = random.random() * math.pi * 2

        impact_len = int(0.06 * SAMPLE_RATE)
        for j in range(impact_len):
            idx = start_idx + j
            if idx >= n_samples:
                break
            t_loc = j / SAMPLE_RATE

            env_resin = math.exp(-t_loc / decay_resin)
            sig_resin = (0.65 * math.sin(2 * math.pi * f_resin * t_loc + phase_r1) +
                         0.35 * math.sin(2 * math.pi * (f_resin * 1.38) * t_loc + phase_r2))

            env_thud = math.exp(-t_loc / decay_thud)
            sig_thud = math.sin(2 * math.pi * f_thud * t_loc + phase_th)

            noise_transient = (random.random() * 2 - 1) * math.exp(-t_loc / 0.004) * 0.35
            samples[idx] += intensity * (sig_resin * env_resin * 0.55 + sig_thud * env_thud * 0.40 + noise_transient)

    # 1. Shaking / pre-roll rattle (quick subtle tumbling taps)
    add_dice_impact(0.02, intensity=0.18, f_resin=3100.0, f_thud=350.0, decay_resin=0.006, decay_thud=0.015)
    add_dice_impact(0.06, intensity=0.25, f_resin=2800.0, f_thud=300.0, decay_resin=0.007, decay_thud=0.018)
    add_dice_impact(0.11, intensity=0.32, f_resin=3300.0, f_thud=280.0, decay_resin=0.008, decay_thud=0.020)
    add_dice_impact(0.16, intensity=0.38, f_resin=2900.0, f_thud=260.0, decay_resin=0.008, decay_thud=0.022)

    # 2. Main landing table impact (satisfying physical board thud + resin tap)
    add_dice_impact(0.22, intensity=0.75, f_resin=2400.0, f_thud=180.0, decay_resin=0.011, decay_thud=0.040)

    # 3. Secondary bounce on board
    add_dice_impact(0.29, intensity=0.35, f_resin=2700.0, f_thud=210.0, decay_resin=0.008, decay_thud=0.025)

    # 4. Tertiary settle tap
    add_dice_impact(0.35, intensity=0.18, f_resin=3100.0, f_thud=240.0, decay_resin=0.006, decay_thud=0.018)

    # 5. Delicate resting final click
    add_dice_impact(0.39, intensity=0.09, f_resin=3400.0, f_thud=280.0, decay_resin=0.005, decay_thud=0.012)

    # Normalize gently to prevent clipping
    max_amp = max(abs(s) for s in samples) if samples else 1.0
    if max_amp > 0:
        norm_factor = 0.72 / max_amp
        samples = [s * norm_factor for s in samples]

    return samples

def make_piece_move():
    dur = 0.25
    base = sine(180, dur, 0.6)
    n = noise(dur, 0.3)
    raw = [base[i]+n[i] for i in range(len(base))]
    return env(raw, 0.005, 0.04, 0.3, 0.2)

def make_button_click():
    dur = 0.08
    n = int(dur * SAMPLE_RATE)
    raw = []
    for i in range(n):
        t = i / SAMPLE_RATE
        tick1 = math.sin(2*math.pi*1400*t) * math.exp(-t*80)
        tick2 = (math.sin(2*math.pi*900*t) if t > 0.02 else 0) * math.exp(-(t-0.02)*90)
        nz = (random.random()*2 - 1) * math.exp(-t*120) * 0.3
        raw.append(tick1 * 0.7 + tick2 * 0.5 + nz)
    return norm(env(raw, 0.002, 0.02, 0.2, 0.03), 0.75)

def make_button_hover():
    dur = 0.04
    n = int(dur * SAMPLE_RATE)
    raw = []
    for i in range(n):
        t = i / SAMPLE_RATE
        v = math.sin(2*math.pi*1800*t) * math.exp(-t*70)
        raw.append(v)
    return norm(env(raw, 0.003, 0.01, 0.3, 0.02), 0.45)

def make_piece_capture():
    dur = 0.45
    n = int(dur * SAMPLE_RATE)
    raw = []
    for i in range(n):
        t = i / SAMPLE_RATE
        freq = 120 * math.exp(-t * 6) + 40
        bass = math.sin(2*math.pi*freq*t) * math.exp(-t * 8)
        impact = (random.random()*2 - 1) * math.exp(-t * 35) * 0.6
        chime = math.sin(2*math.pi*440*t) * math.exp(-t * 12) * 0.3
        raw.append(bass * 0.8 + impact + chime)
    return norm(env(raw, 0.005, 0.08, 0.4, 0.2), 0.92)

def make_power_activate():
    dur = 0.85
    n = int(dur * SAMPLE_RATE)
    raw = []
    for i in range(n):
        t = i / SAMPLE_RATE
        p = t / dur
        sweep_freq = 250 + (1400 - 250) * (p ** 1.8)
        shimmer = (math.sin(2*math.pi*sweep_freq*t) * 0.5 +
                   math.sin(2*math.pi*(sweep_freq*1.5)*t) * 0.25 +
                   math.sin(2*math.pi*(sweep_freq*2.0)*t) * 0.15)
        # Sparkle chords
        sparkle = 0.0
        for f in [659.25, 830.61, 987.77, 1318.51]:
            sparkle += math.sin(2*math.pi*f*t) * math.sin(2*math.pi*8*t) * 0.08
        whoosh = (random.random()*2 - 1) * math.sin(math.pi * p) * 0.25
        raw.append(shimmer + sparkle + whoosh)
    return norm(fade_out(env(raw, 0.04, 0.15, 0.7, 0.3), 0.35), 0.88)

def make_turn_change():
    dur = 0.32
    n = int(dur * SAMPLE_RATE)
    raw = []
    for i in range(n):
        t = i / SAMPLE_RATE
        if t < 0.14:
            f = 523.25 # C5
            amp = math.exp(-t * 12)
        else:
            f = 659.25 # E5
            amp = math.exp(-(t - 0.14) * 10)
        v = (math.sin(2*math.pi*f*t) * 0.7 + math.sin(2*math.pi*f*2*t) * 0.25) * amp
        raw.append(v)
    return norm(env(raw, 0.01, 0.05, 0.6, 0.1), 0.70)

def make_invalid_move():
    dur = 0.20
    n = int(dur * SAMPLE_RATE)
    raw = []
    for i in range(n):
        t = i / SAMPLE_RATE
        freq = 160 - t * 180
        sq = 0.6 if math.sin(2*math.pi*freq*t) > 0 else -0.6
        raw.append(sq * math.exp(-t * 16))
    return norm(env(raw, 0.005, 0.04, 0.3, 0.1), 0.65)

def make_safe_zone():
    dur = 0.40
    n = int(dur * SAMPLE_RATE)
    raw = []
    for i in range(n):
        t = i / SAMPLE_RATE
        bell = (math.sin(2*math.pi*1046.5*t) * 0.5 +
                math.sin(2*math.pi*2093.0*t) * 0.25 +
                math.sin(2*math.pi*3139.5*t) * 0.15) * math.exp(-t * 7)
        raw.append(bell)
    return norm(fade_out(env(raw, 0.005, 0.06, 0.5, 0.2), 0.15), 0.75)

def make_victory():
    notes = [(523, 0.15),(659, 0.15),(784, 0.15),(1047, 0.5)]
    result = []
    for freq, dur in notes:
        s1 = sine(freq, dur, 0.6)
        s2 = sine(freq*1.5, dur, 0.2)
        raw = [s1[i]+s2[i] for i in range(len(s1))]
        result.extend(env(raw, 0.01, 0.05, 0.7, 0.08))
    return fade_out(result, 0.3)

# === MUSIC ===

def make_menu_music():
    dur = 8.0
    n = int(dur * SAMPLE_RATE)
    # Bass drone
    bass, arp, shimmer = [], [], []
    for i in range(n):
        t = i / SAMPLE_RATE
        lfo = 0.8 + 0.2*math.sin(2*math.pi*0.25*t)
        bass.append(math.sin(2*math.pi*55*t)*0.45*lfo + math.sin(2*math.pi*110*t)*0.15*lfo)
        shimmer.append(math.sin(2*math.pi*880*t)*0.06*(0.5+0.5*math.sin(2*math.pi*0.5*t)))
    # Arpeggio
    arp_freqs = [220,261,329,392,440,392,329,261]
    step = dur / len(arp_freqs)
    arp_raw = []
    for freq in arp_freqs:
        seg = sine(freq, step, 0.3)
        s2 = sine(freq*2, step, 0.1)
        raw = [seg[i]+s2[i] for i in range(len(seg))]
        arp_raw.extend(env(raw, 0.02, 0.1, 0.5, 0.3))
    arp_raw = arp_raw[:n]
    combined = [bass[i]+arp_raw[i]+shimmer[i] for i in range(n)]
    combined = fade_in(combined, 0.5)
    combined = fade_out(combined, 0.5)
    return norm(combined)

def make_game_music():
    dur = 8.0
    n = int(dur * SAMPLE_RATE)
    bpm = 120
    beat_dur = 60/bpm
    bar_dur = beat_dur * 4

    kick = [0.0]*n
    snare = [0.0]*n
    bass_t = [0.0]*n
    strings = []

    for b in range(int(dur/beat_dur)+1):
        start = int(b * beat_dur * SAMPLE_RATE)
        klen = int(0.15*SAMPLE_RATE)
        for j in range(min(klen, n-start)):
            t = j/SAMPLE_RATE
            d = math.exp(-t*25)
            kick[start+j] += math.sin(2*math.pi*60*d*t)*0.7*d

    for bar in range(int(dur/bar_dur)+1):
        for sb in [1,3]:
            start = int((bar*bar_dur + sb*beat_dur)*SAMPLE_RATE)
            if start >= n: continue
            for j in range(min(int(0.1*SAMPLE_RATE), n-start)):
                d = math.exp(-j/SAMPLE_RATE*40)
                snare[start+j] += (random.random()*2-1)*0.45*d

    bass_notes = [110,98,110,130]
    for b in range(int(dur/beat_dur)):
        freq = bass_notes[b%len(bass_notes)]
        start = int(b*beat_dur*SAMPLE_RATE)
        seg_len = int(beat_dur*0.8*SAMPLE_RATE)
        for j in range(min(seg_len, n-start)):
            t = j/SAMPLE_RATE
            d = math.exp(-t*5)
            bass_t[start+j] += math.sin(2*math.pi*freq*t)*0.5*d

    for i in range(n):
        t = i/SAMPLE_RATE
        tremolo = 0.5+0.5*math.sin(2*math.pi*8*t)
        v = sum(math.sin(2*math.pi*f*t)*0.12 for f in [329,392,493])*tremolo
        strings.append(v)

    combined = [kick[i]+snare[i]+bass_t[i]+strings[i] for i in range(n)]
    combined = fade_in(combined, 0.3)
    combined = fade_out(combined, 0.5)
    return norm(combined)

if __name__ == '__main__':
    base = os.path.dirname(os.path.abspath(__file__))
    print("Generating Power Ludo audio assets...")
    write_wav(os.path.join(base, "audio/music/menu_music.wav"),  make_menu_music())
    write_wav(os.path.join(base, "audio/music/game_music.wav"),  make_game_music())
    write_wav(os.path.join(base, "audio/sfx/roar_lion.wav"),     make_roar_lion())
    write_wav(os.path.join(base, "audio/sfx/roar_elephant.wav"), make_roar_elephant())
    write_wav(os.path.join(base, "audio/sfx/roar_eagle.wav"),    make_roar_eagle())
    write_wav(os.path.join(base, "audio/sfx/roar_horse.wav"),    make_roar_horse())
    write_wav(os.path.join(base, "audio/sfx/dice_roll.wav"),     make_dice_roll())
    write_wav(os.path.join(base, "audio/sfx/piece_move.wav"),    make_piece_move())
    write_wav(os.path.join(base, "audio/sfx/button_click.wav"),  make_button_click())
    write_wav(os.path.join(base, "audio/sfx/button_hover.wav"),  make_button_hover())
    write_wav(os.path.join(base, "audio/sfx/piece_capture.wav"), make_piece_capture())
    write_wav(os.path.join(base, "audio/sfx/power_activate.wav"),make_power_activate())
    write_wav(os.path.join(base, "audio/sfx/turn_change.wav"),   make_turn_change())
    write_wav(os.path.join(base, "audio/sfx/invalid_move.wav"),  make_invalid_move())
    write_wav(os.path.join(base, "audio/sfx/safe_zone.wav"),     make_safe_zone())
    write_wav(os.path.join(base, "audio/sfx/victory.wav"),       make_victory())
    print("Done!")
