import os
import sys
import math
import struct
import wave
import random
from PIL import Image

SAMPLE_RATE = 44100

def write_wav(path, samples, sr=SAMPLE_RATE):
    os.makedirs(os.path.dirname(os.path.abspath(path)), exist_ok=True)
    with wave.open(path, 'w') as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(sr)
        data = b''.join(struct.pack('<h', max(-32768, min(32767, int(s * 32767)))) for s in samples)
        wf.writeframes(data)
    print(f"  Written: {path} ({len(samples)/sr:.2f}s)")

def norm(samples, target=0.88):
    peak = max(abs(x) for x in samples) or 1.0
    return [x / peak * target for x in samples]

def fade_in(samples, duration):
    n = min(int(duration * SAMPLE_RATE), len(samples))
    res = list(samples)
    for i in range(n):
        res[i] *= (i / n) ** 1.5
    return res

def fade_out(samples, duration):
    n = min(int(duration * SAMPLE_RATE), len(samples))
    res = list(samples)
    for i in range(n):
        res[-(i+1)] *= (i / n) ** 1.5
    return res

def env(samples, attack=0.01, decay=0.05, sustain=0.7, release=0.15):
    n = len(samples)
    sr = SAMPLE_RATE
    a, d, r = int(attack * sr), int(decay * sr), int(release * sr)
    s_len = max(0, n - a - d - r)
    res = []
    for i, s in enumerate(samples):
        if i < a:
            g = (i / max(a, 1)) ** 1.5
        elif i < a + d:
            g = 1.0 - ((i - a) / max(d, 1)) * (1.0 - sustain)
        elif i < a + d + s_len:
            g = sustain
        else:
            rem = n - i
            g = sustain * ((rem / max(r, 1)) ** 1.5) if r > 0 else 0
        res.append(s * g)
    return res

# -------------------------------------------------------------
# REALISTIC ANIMAL VOCALIZATIONS
# -------------------------------------------------------------

def make_realistic_lion_roar():
    dur = 2.4
    n = int(dur * SAMPLE_RATE)
    samples = [0.0] * n
    
    # Lion roar has 3 phases: 
    # 1. Prowl inhalation / low guttural growl (0.0 - 0.5s)
    # 2. Explosive chest roar with open mouth (0.5 - 1.7s)
    # 3. Resonant throat fade / breathy rumble (1.7 - 2.4s)
    for i in range(n):
        t = i / SAMPLE_RATE
        
        # Growl envelope
        if t < 0.5:
            amp = (t / 0.5) * 0.45
            flutter_rate = 22.0
        elif t < 1.7:
            prog = (t - 0.5) / 1.2
            amp = 0.45 + (1.0 - 0.45) * math.sin(prog * math.pi * 0.85)
            flutter_rate = 28.0 + math.sin(t * 12.0) * 4.0
        else:
            prog = (t - 1.7) / 0.7
            amp = (1.0 - prog) * 0.7
            flutter_rate = 20.0
            
        # Vocal fold flutter (amplitude modulation)
        flutter = 0.65 + 0.35 * math.sin(2 * math.pi * flutter_rate * t)
        
        # Formants (chest, throat, mouth cavity)
        # Deep fundamentals: 55Hz, 110Hz, 165Hz, 240Hz, 380Hz
        f1 = math.sin(2 * math.pi * (55.0 + math.sin(t * 5.0) * 4.0) * t) * 0.50
        f2 = math.sin(2 * math.pi * (110.0 + math.sin(t * 8.0) * 8.0) * t) * 0.35
        f3 = math.sin(2 * math.pi * (165.0 + math.cos(t * 6.0) * 10.0) * t) * 0.25
        f4 = math.sin(2 * math.pi * 240.0 * t) * 0.18
        f5 = math.sin(2 * math.pi * 380.0 * t) * 0.12
        
        # Throaty turbulence noise (filtered)
        noise = (random.random() * 2.0 - 1.0) * 0.28
        
        # Body resonance saturation (soft clipping for guttural power)
        raw_val = (f1 + f2 + f3 + f4 + f5 + noise) * flutter * amp
        sat_val = math.tanh(raw_val * 1.8) * 0.95
        samples[i] = sat_val

    return norm(fade_out(fade_in(samples, 0.08), 0.35), 0.92)

def make_realistic_elephant_trumpet():
    dur = 2.0
    n = int(dur * SAMPLE_RATE)
    samples = [0.0] * n
    
    # Elephant trumpet: brassy lip-reed acoustic with formant sweep from 280Hz up to 580Hz then tapering
    phase = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        
        if t < 0.25:
            amp = (t / 0.25) ** 1.8
            f0 = 240.0 + (t / 0.25) * 120.0
        elif t < 1.3:
            p = (t - 0.25) / 1.05
            amp = 1.0 - p * 0.25
            f0 = 360.0 + math.sin(p * math.pi) * 180.0 + math.sin(2 * math.pi * 18.0 * t) * 14.0
        else:
            p = (t - 1.3) / 0.7
            amp = (1.0 - p) * 0.75
            f0 = 340.0 - p * 120.0
            
        phase += 2 * math.pi * f0 / SAMPLE_RATE
        
        # Brassy harmonics (1st to 6th)
        h1 = math.sin(phase) * 0.55
        h2 = math.sin(phase * 2.0) * 0.38
        h3 = math.sin(phase * 3.0) * 0.24
        h4 = math.sin(phase * 4.0) * 0.16
        h5 = math.sin(phase * 5.0) * 0.10
        h6 = math.sin(phase * 6.0) * 0.06
        
        # Trunk resonance flutter & air breath
        flutter = 0.75 + 0.25 * math.sin(2 * math.pi * 32.0 * t)
        air = (random.random() * 2.0 - 1.0) * 0.08
        
        raw_val = (h1 + h2 + h3 + h4 + h5 + h6 + air) * flutter * amp
        samples[i] = math.tanh(raw_val * 1.6) * 0.90

    return norm(fade_out(fade_in(samples, 0.06), 0.3), 0.90)

def make_realistic_eagle_screech():
    dur = 1.8
    n = int(dur * SAMPLE_RATE)
    samples = [0.0] * n
    
    # Eagle screech: dual-syrinx raptor call with sharp piercing frequency sweep and high vibrato
    phase1 = 0.0
    phase2 = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        
        if t < 0.15:
            amp = (t / 0.15) ** 1.2
            pitch_prog = t / 0.15
            f1 = 2000.0 + pitch_prog * 800.0
            f2 = 2800.0 + pitch_prog * 900.0
        elif t < 1.1:
            p = (t - 0.15) / 0.95
            amp = 1.0 - p * 0.3
            vib = math.sin(2 * math.pi * 22.0 * t) * 160.0
            f1 = 2800.0 - p * 600.0 + vib
            f2 = 3700.0 - p * 700.0 + vib * 1.3
        else:
            p = (t - 1.1) / 0.7
            amp = (1.0 - p) * 0.7
            f1 = 2200.0 - p * 800.0
            f2 = 3000.0 - p * 1100.0
            
        phase1 += 2 * math.pi * f1 / SAMPLE_RATE
        phase2 += 2 * math.pi * f2 / SAMPLE_RATE
        
        s1 = math.sin(phase1) * 0.50 + math.sin(phase1 * 1.5) * 0.18
        s2 = math.sin(phase2) * 0.35 + math.sin(phase2 * 2.0) * 0.12
        wind = (random.random() * 2.0 - 1.0) * 0.07 * amp
        
        samples[i] = (s1 + s2 + wind) * amp

    return norm(fade_out(fade_in(samples, 0.04), 0.28), 0.88)

def make_realistic_horse_neigh():
    dur = 2.1
    n = int(dur * SAMPLE_RATE)
    samples = [0.0] * n
    
    phase = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        
        # Equine whinny: high vibrato call transitioning to guttural snort
        if t < 0.2:
            amp = (t / 0.2) ** 1.5
            f0 = 850.0 + (t / 0.2) * 550.0
            vib = 0.0
        elif t < 1.2:
            p = (t - 0.2) / 1.0
            amp = 1.0 - p * 0.2
            vib = math.sin(2 * math.pi * 14.0 * t) * 120.0
            f0 = 1400.0 - p * 650.0 + vib
        else:
            p = (t - 1.2) / 0.9
            amp = (1.0 - p) * 0.8
            f0 = 750.0 - p * 380.0
            vib = math.sin(2 * math.pi * 28.0 * t) * 40.0
            
        phase += 2 * math.pi * (f0 + vib) / SAMPLE_RATE
        
        tone = math.sin(phase) * 0.55 + math.sin(phase * 2.0) * 0.25 + math.sin(phase * 3.0) * 0.12
        
        # Snort chuffs in second half
        snort = 0.0
        if t > 1.0:
            snort_env = math.sin((t - 1.0) / 1.1 * math.pi * 4.0) ** 2 * 0.35
            snort = (random.random() * 2.0 - 1.0) * snort_env
            
        samples[i] = (tone * amp + snort) * amp

    return norm(fade_out(fade_in(samples, 0.05), 0.32), 0.90)

# -------------------------------------------------------------
# TIMER NOTIFICATION SFX
# -------------------------------------------------------------

def make_timer_warning():
    # Subtle, elegant dual-chime at 10s (soft marimba/vibraphone interval F5 -> A5)
    dur = 0.6
    n = int(dur * SAMPLE_RATE)
    samples = [0.0] * n
    
    def chime(freq, start_t, amp):
        for i in range(n):
            t = i / SAMPLE_RATE
            if t >= start_t:
                dt = t - start_t
                env_val = math.exp(-dt * 9.0)
                v = (math.sin(2 * math.pi * freq * dt) * 0.7 +
                     math.sin(2 * math.pi * freq * 2.0 * dt) * 0.25 +
                     math.sin(2 * math.pi * freq * 3.0 * dt) * 0.08) * env_val * amp
                samples[i] += v
                
    chime(698.46, 0.0, 0.6)  # F5
    chime(880.00, 0.12, 0.7) # A5
    return norm(fade_out(samples, 0.15), 0.72)

def make_timer_critical():
    # Soft urgent dual-ping at 5s (clean harmonic ping C6 -> Eb6)
    dur = 0.45
    n = int(dur * SAMPLE_RATE)
    samples = [0.0] * n
    
    def ping(freq, start_t, amp):
        for i in range(n):
            t = i / SAMPLE_RATE
            if t >= start_t:
                dt = t - start_t
                env_val = math.exp(-dt * 14.0)
                v = (math.sin(2 * math.pi * freq * dt) * 0.8 +
                     math.sin(2 * math.pi * freq * 2.5 * dt) * 0.2) * env_val * amp
                samples[i] += v
                
    ping(1046.50, 0.0, 0.65) # C6
    ping(1244.51, 0.10, 0.75) # Eb6
    return norm(fade_out(samples, 0.12), 0.75)

# -------------------------------------------------------------
# SOFT, MODERN, PREMIUM ATMOSPHERIC MUSIC
# -------------------------------------------------------------

def make_soft_menu_music():
    # 12-second seamless atmospheric loop
    # Warm chords: Abmaj7 -> Fm9 -> Dbmaj9 -> Eb11
    # Instrument layers: Soft Rhodes electric piano chords, warm sub bass, ambient air pad
    dur = 12.0
    n = int(dur * SAMPLE_RATE)
    samples = [0.0] * n
    
    chords = [
        # (root, [frequencies], start_t, length)
        (207.65, [207.65, 261.63, 311.13, 392.00], 0.0, 3.0),  # Abmaj7
        (174.61, [174.61, 207.65, 261.63, 311.13], 3.0, 3.0),  # Fm9
        (138.59, [138.59, 174.61, 207.65, 261.63], 6.0, 3.0),  # Dbmaj9
        (155.56, [155.56, 207.65, 233.08, 277.18], 9.0, 3.0),  # Eb11
    ]
    
    # 1. Warm electric piano / Rhodes layer
    for root, freqs, st, clen in chords:
        s_idx = int(st * SAMPLE_RATE)
        l_idx = int(clen * SAMPLE_RATE)
        for j in range(l_idx):
            idx = (s_idx + j) % n
            t_chord = j / SAMPLE_RATE
            # Soft acoustic bell envelope
            env_val = (1.0 - (t_chord / clen) * 0.6) * math.exp(-t_chord * 0.7)
            chord_sum = 0.0
            for f in freqs:
                # Rhodes bell timbre (warm fundamental + subtle 2nd & 3rd harmonic)
                val = (math.sin(2 * math.pi * f * t_chord) * 0.6 +
                       math.sin(2 * math.pi * f * 2 * t_chord) * 0.22 +
                       math.sin(2 * math.pi * f * 3 * t_chord) * 0.08)
                chord_sum += val
            samples[idx] += chord_sum * env_val * 0.18
            
    # 2. Warm sub bass & cello drone
    for root, freqs, st, clen in chords:
        s_idx = int(st * SAMPLE_RATE)
        l_idx = int(clen * SAMPLE_RATE)
        bass_freq = root / 2.0
        for j in range(l_idx):
            idx = (s_idx + j) % n
            t_b = j / SAMPLE_RATE
            bass_env = 0.85 + 0.15 * math.sin(math.pi * (t_b / clen))
            bv = (math.sin(2 * math.pi * bass_freq * t_b) * 0.7 +
                  math.sin(2 * math.pi * bass_freq * 2.0 * t_b) * 0.25) * bass_env * 0.26
            samples[idx] += bv
            
    # 3. Ambient shimmer / singing air pad
    for i in range(n):
        t = i / SAMPLE_RATE
        lfo1 = 0.5 + 0.5 * math.sin(2 * math.pi * 0.166 * t)
        lfo2 = 0.5 + 0.5 * math.cos(2 * math.pi * 0.25 * t)
        pad = (math.sin(2 * math.pi * 523.25 * t) * 0.05 * lfo1 +
               math.sin(2 * math.pi * 659.25 * t) * 0.04 * lfo2 +
               math.sin(2 * math.pi * 783.99 * t) * 0.03 * (lfo1 * lfo2))
        samples[i] += pad

    # Seamless boundary crossfade (0.4s)
    xfade = int(0.4 * SAMPLE_RATE)
    for i in range(xfade):
        weight = i / xfade
        tail_idx = n - xfade + i
        val = samples[i] * weight + samples[tail_idx] * (1.0 - weight)
        samples[i] = val
        samples[tail_idx] = val

    return norm(samples, 0.75)

def make_soft_gameplay_music():
    # 16-second seamlessly looping casual strategy music
    # Relaxing acoustic marimba groove, warm jazz-hop bass, gentle ambient tapestry
    dur = 16.0
    n = int(dur * SAMPLE_RATE)
    samples = [0.0] * n
    
    bpm = 96
    beat_sec = 60.0 / bpm
    total_beats = int(dur / beat_sec)
    
    # Marimba notes pattern (pentatonic C major / A minor for relaxing focus: C4, D4, E4, G4, A4, C5)
    scale = [261.63, 293.66, 329.63, 392.00, 440.00, 523.25, 659.25]
    melody_steps = [
        0, 2, 4, 3,  1, 3, 2, 0,
        2, 4, 5, 4,  2, 0, 1, 0,
        4, 5, 6, 5,  4, 2, 3, 2,
        0, 1, 2, 0,  1, 3, 2, 0
    ]
    step_sec = beat_sec / 2.0
    
    # Marimba notes
    for idx, step in enumerate(melody_steps):
        freq = scale[step % len(scale)]
        start_t = idx * step_sec
        if start_t >= dur: break
        s_idx = int(start_t * SAMPLE_RATE)
        m_len = int(0.45 * SAMPLE_RATE)
        for j in range(m_len):
            target_idx = (s_idx + j) % n
            t_m = j / SAMPLE_RATE
            # Marimba acoustic pluck envelope
            m_env = math.exp(-t_m * 9.5)
            val = (math.sin(2 * math.pi * freq * t_m) * 0.7 +
                   math.sin(2 * math.pi * freq * 3.0 * t_m) * 0.18 +
                   math.sin(2 * math.pi * freq * 5.0 * t_m) * 0.06) * m_env * 0.22
            samples[target_idx] += val
            
    # Soft warm bassline (A -> F -> C -> G)
    bass_roots = [110.0, 87.31, 130.81, 98.00] # A2, F2, C3, G2
    for b in range(total_beats):
        bar = (b // 4) % len(bass_roots)
        root = bass_roots[bar]
        if b % 2 == 0:
            start_t = b * beat_sec
            s_idx = int(start_t * SAMPLE_RATE)
            b_len = int(beat_sec * 1.6 * SAMPLE_RATE)
            for j in range(b_len):
                target_idx = (s_idx + j) % n
                t_b = j / SAMPLE_RATE
                b_env = math.exp(-t_b * 2.8)
                val = (math.sin(2 * math.pi * root * t_b) * 0.75 +
                       math.sin(2 * math.pi * root * 2.0 * t_b) * 0.22) * b_env * 0.28
                samples[target_idx] += val

    # Gentle chill brush / percussion shimmer (every 2nd beat)
    for b in range(total_beats):
        if b % 2 == 1:
            start_t = b * beat_sec
            s_idx = int(start_t * SAMPLE_RATE)
            p_len = int(0.18 * SAMPLE_RATE)
            for j in range(p_len):
                target_idx = (s_idx + j) % n
                t_p = j / SAMPLE_RATE
                p_env = math.exp(-t_p * 26.0)
                brush = (random.random() * 2.0 - 1.0) * p_env * 0.08
                samples[target_idx] += brush

    # Seamless boundary crossfade (0.4s)
    xfade = int(0.4 * SAMPLE_RATE)
    for i in range(xfade):
        weight = i / xfade
        tail_idx = n - xfade + i
        val = samples[i] * weight + samples[tail_idx] * (1.0 - weight)
        samples[i] = val
        samples[tail_idx] = val

    return norm(samples, 0.72)

def make_intro_music():
    # 8-second cinematic atmospheric presentation music
    # Mysterious, subtle, majestic strings and low drone, building anticipation
    dur = 8.0
    n = int(dur * SAMPLE_RATE)
    samples = [0.0] * n
    
    for i in range(n):
        t = i / SAMPLE_RATE
        prog = t / dur
        
        # Sub drone (D2 = 73.42Hz, A2 = 110Hz)
        drone = (math.sin(2 * math.pi * 73.42 * t) * 0.45 +
                 math.sin(2 * math.pi * 110.0 * t) * 0.25) * (0.6 + 0.4 * math.sin(prog * math.pi * 0.8))
        
        # Cinematic strings swell
        swell_env = math.sin(prog * math.pi) ** 1.3
        strings = (math.sin(2 * math.pi * 293.66 * t) * 0.35 + # D4
                   math.sin(2 * math.pi * 369.99 * t) * 0.25 + # F#4
                   math.sin(2 * math.pi * 440.00 * t) * 0.28 + # A4
                   math.sin(2 * math.pi * 587.33 * t) * 0.18) * swell_env # D5
                   
        # Mystical singing chime resonance
        chime_env = (1.0 - prog) * math.exp(-t * 0.6)
        chimes = (math.sin(2 * math.pi * 880.0 * t) * 0.08 +
                  math.sin(2 * math.pi * 1174.66 * t) * 0.05) * chime_env
                  
        samples[i] = (drone * 0.5 + strings * 0.4 + chimes * 0.3)

    return norm(fade_out(fade_in(samples, 0.5), 0.8), 0.70)

def make_warm_victory_fanfare():
    # Warm, rewarding, uplifting positive musical fanfare
    # Major 9th progression: Fmaj9 -> Gmaj9 -> Cmaj7(add9)
    dur = 4.2
    n = int(dur * SAMPLE_RATE)
    samples = [0.0] * n
    
    chords = [
        ([349.23, 440.00, 523.25, 659.25, 783.99], 0.0, 1.2),  # Fmaj9
        ([392.00, 493.88, 587.33, 739.99, 880.00], 1.2, 1.2),  # Gmaj9
        ([523.25, 659.25, 783.99, 987.77, 1174.66], 2.4, 1.8), # Cmaj7(add9)
    ]
    
    for freqs, st, clen in chords:
        s_idx = int(st * SAMPLE_RATE)
        l_idx = int(clen * SAMPLE_RATE)
        for j in range(l_idx):
            if s_idx + j >= n: break
            t_c = j / SAMPLE_RATE
            env_val = (1.0 - (t_c / clen) * 0.5) * math.exp(-t_c * 0.8)
            c_sum = 0.0
            for idx, f in enumerate(freqs):
                weight = 0.5 / (1.0 + idx * 0.25)
                val = (math.sin(2 * math.pi * f * t_c) * 0.7 +
                       math.sin(2 * math.pi * f * 2.0 * t_c) * 0.22) * weight
                c_sum += val
            samples[s_idx + j] += c_sum * env_val * 0.45
            
    # Sparkling harp arpeggio upward
    arp_notes = [523.25, 659.25, 783.99, 1046.50, 1318.51, 1567.98]
    for i, f in enumerate(arp_notes):
        st = 2.4 + i * 0.12
        s_idx = int(st * SAMPLE_RATE)
        for j in range(int(1.2 * SAMPLE_RATE)):
            if s_idx + j >= n: break
            t_n = j / SAMPLE_RATE
            val = math.sin(2 * math.pi * f * t_n) * math.exp(-t_n * 8.0) * 0.16
            samples[s_idx + j] += val

    return norm(fade_out(fade_in(samples, 0.08), 0.6), 0.85)

# -------------------------------------------------------------
# IMAGE RESIZING / OPTIMIZATION
# -------------------------------------------------------------

def process_3d_images(brain_dir, target_dir):
    os.makedirs(target_dir, exist_ok=True)
    
    # Map generated 3D images to project animal assets
    mapping = {
        "lion_stance": "lion_stance.png",
        "lion_roar": "lion_roar.png",
        "elephant_stance": "elephant_stance.png",
        "elephant_trumpet": "elephant_trumpet.png",
        "eagle_stance": "eagle_stance.png",
        "eagle_screech": "eagle_screech.png",
        "horse_stance": "horse_stance.png",
        "horse_rear": "horse_rear.png",
    }
    
    # Find latest generated image for each key
    files = os.listdir(brain_dir)
    for prefix, target_name in mapping.items():
        matching = [f for f in files if f.startswith(prefix) and (f.endswith('.jpg') or f.endswith('.png'))]
        if not matching:
            print(f"Warning: No match found for {prefix} in {brain_dir}")
            continue
        matching.sort(key=lambda x: os.path.getmtime(os.path.join(brain_dir, x)), reverse=True)
        src_path = os.path.join(brain_dir, matching[0])
        dst_path = os.path.join(target_dir, target_name)
        
        im = Image.open(src_path).convert("RGB")
        # Resize to 768x768 for optimal balance of crisp AAA visual detail and mobile RAM footprint
        im = im.resize((768, 768), Image.Resampling.LANCZOS)
        im.save(dst_path, "PNG", optimize=True)
        print(f"  Processed 3D Character: {target_name} ({im.size[0]}x{im.size[1]})")
        
    # Also update backward-compatible default mascot textures (lion.jpg, elephant.jpg, eagle.jpg, horse.jpg)
    compat = {
        "lion_stance.png": "lion.jpg",
        "elephant_stance.png": "elephant.jpg",
        "eagle_stance.png": "eagle.jpg",
        "horse_stance.png": "horse.jpg"
    }
    for src_png, dst_jpg in compat.items():
        src_full = os.path.join(target_dir, src_png)
        if os.path.exists(src_full):
            im = Image.open(src_full).convert("RGB")
            im.save(os.path.join(target_dir, dst_jpg), "JPEG", quality=92)
            print(f"  Updated fallback mascot: {dst_jpg}")

if __name__ == "__main__":
    base_res = os.path.abspath(os.path.join(os.path.dirname(__file__)))
    print("=== Generating Audio & Processing 3D Character Assets ===")
    
    music_dir = os.path.join(base_res, "audio/music")
    sfx_dir = os.path.join(base_res, "audio/sfx")
    animal_dir = os.path.join(base_res, "assets/animals")
    brain_dir = r"C:\Users\hp\.gemini\antigravity-ide\brain\3ba4999f-e421-4b76-a5e0-8f56a4db617c"
    
    print("\n1. Generating Soft Modern Music Tracks...")
    write_wav(os.path.join(music_dir, "menu_music.wav"), make_soft_menu_music())
    write_wav(os.path.join(music_dir, "game_music.wav"), make_soft_gameplay_music())
    write_wav(os.path.join(music_dir, "intro_music.wav"), make_intro_music())
    
    print("\n2. Generating Realistic Animal Sounds...")
    write_wav(os.path.join(sfx_dir, "roar_lion.wav"), make_realistic_lion_roar())
    write_wav(os.path.join(sfx_dir, "roar_elephant.wav"), make_realistic_elephant_trumpet())
    write_wav(os.path.join(sfx_dir, "roar_eagle.wav"), make_realistic_eagle_screech())
    write_wav(os.path.join(sfx_dir, "roar_horse.wav"), make_realistic_horse_neigh())
    
    print("\n3. Generating Timer Notification SFX...")
    write_wav(os.path.join(sfx_dir, "timer_warning.wav"), make_timer_warning())
    write_wav(os.path.join(sfx_dir, "timer_critical.wav"), make_timer_critical())
    
    print("\n4. Generating Warm Victory Fanfare...")
    write_wav(os.path.join(sfx_dir, "victory.wav"), make_warm_victory_fanfare())
    
    print("\n5. Processing & Packaging 3D Animated Character Models...")
    process_3d_images(brain_dir, animal_dir)
    
    print("\nDone!")
