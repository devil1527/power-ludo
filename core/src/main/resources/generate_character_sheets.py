import os
import math
import numpy as np
from PIL import Image, ImageEnhance, ImageFilter

ANIMALS_DIR = "core/src/main/resources/assets/animals"
FRAME_W = 256
FRAME_H = 256
COLS = 5
ROWS = 4
TOTAL_FRAMES = 20

def create_sprite_sheet(stance_path, roar_path, out_path, animal_type):
    stance_img = Image.open(stance_path).convert("RGBA")
    roar_img   = Image.open(roar_path).convert("RGBA")

    # Resize to working resolution
    work_size = (384, 384)
    stance = stance_img.resize(work_size, Image.Resampling.LANCZOS)
    roar   = roar_img.resize(work_size, Image.Resampling.LANCZOS)

    sheet = Image.new("RGBA", (FRAME_W * COLS, FRAME_H * ROWS), (0, 0, 0, 0))

    for idx in range(TOTAL_FRAMES):
        # Determine animation phase parameters
        # Frames 0-4: Entrance / Walk (prowl / heavy step / swoop / gallop)
        # Frames 5-9: Idle, Breathe, Head Turn to face camera
        # Frames 10-15: Roar / Special Action climax
        # Frames 16-19: Settle back to majestic stance

        morph_factor = 0.0
        scale_x = 1.0
        scale_y = 1.0
        offset_x = 0.0
        offset_y = 0.0
        rotation = 0.0
        brightness = 1.0

        if idx <= 4:
            # Walk / Prowl Entrance (Frames 0 to 4)
            t = idx / 4.0
            # Stepping cycle
            step_phase = math.sin(t * math.pi * 2.0)
            bob = math.cos(t * math.pi * 2.0) * 8.0

            if animal_type == "lion":
                # Lion prowl: creeping forward, low stalking prowl
                offset_x = (1.0 - t) * -22.0
                offset_y = bob - (1.0 - t) * 12.0
                rotation = step_phase * 2.0
                scale_x = 0.88 + t * 0.12
                scale_y = 0.88 + t * 0.12 + step_phase * 0.02
            elif animal_type == "elephant":
                # Elephant heavy stomp: huge weight shifts, slow plod
                offset_x = (1.0 - t) * -18.0
                offset_y = abs(step_phase) * -10.0
                rotation = step_phase * 1.5
                scale_x = 0.85 + t * 0.15
                scale_y = 0.85 + t * 0.15
            elif animal_type == "eagle":
                # Eagle swoop: coming in from sky, perspective scale-in
                offset_x = (1.0 - t) * -35.0
                offset_y = (1.0 - t) * 30.0 + step_phase * 12.0
                rotation = (1.0 - t) * 8.0 - step_phase * 3.0
                scale_x = 0.72 + t * 0.28
                scale_y = 0.72 + t * 0.28
            elif animal_type == "horse":
                # Horse gallop: rapid rise-fall gallop
                offset_x = (1.0 - t) * -28.0
                offset_y = bob * 1.4
                rotation = step_phase * 3.0
                scale_x = 0.82 + t * 0.18
                scale_y = 0.82 + t * 0.18 + step_phase * 0.03

        elif idx <= 9:
            # Idle / Breathing & Head Turn (Frames 5 to 9)
            t = (idx - 5) / 4.0
            breath = math.sin(t * math.pi)

            scale_x = 1.0 + breath * 0.025
            scale_y = 1.0 + breath * 0.045
            offset_y = -breath * 4.0

            # Subtle head turn / alertness
            if idx in (7, 8):
                rotation = 1.8 if animal_type in ("lion", "horse") else -1.8
                brightness = 1.04

        elif idx <= 15:
            # Roar / Special Action Climax (Frames 10 to 15)
            # 10: wind-up
            # 11: opening jaws / trunk rising / rearing
            # 12, 13, 14: full roar climax
            # 15: recovery
            roar_progress = [0.25, 0.65, 1.0, 1.0, 0.90, 0.45][idx - 10]
            morph_factor = roar_progress

            if animal_type == "lion":
                # Head snaps forward, jaws stretch wide
                scale_x = 1.0 + roar_progress * 0.08
                scale_y = 1.0 + roar_progress * 0.08
                offset_y = roar_progress * 6.0
                offset_x = roar_progress * 4.0
                rotation = math.sin(idx * 2.5) * (1.5 * roar_progress)
                brightness = 1.0 + roar_progress * 0.08
            elif animal_type == "elephant":
                # Trunk curls high skyward, colossal head throws back
                scale_x = 1.0 + roar_progress * 0.06
                scale_y = 1.0 + roar_progress * 0.10
                offset_y = roar_progress * 12.0
                rotation = -roar_progress * 2.0
                brightness = 1.0 + roar_progress * 0.06
            elif animal_type == "eagle":
                # Wings snap wide, screech posture
                scale_x = 1.0 + roar_progress * 0.12
                scale_y = 1.0 + roar_progress * 0.09
                offset_y = roar_progress * 8.0
                rotation = math.sin(idx * 3.0) * (2.0 * roar_progress)
                brightness = 1.0 + roar_progress * 0.10
            elif animal_type == "horse":
                # Full rear onto hind hooves!
                scale_x = 1.0 + roar_progress * 0.05
                scale_y = 1.0 + roar_progress * 0.14
                offset_y = roar_progress * 18.0
                rotation = roar_progress * 3.5
                brightness = 1.0 + roar_progress * 0.08

        else:
            # Settle (Frames 16 to 19)
            t = (idx - 16) / 3.0
            damp = math.cos(t * math.pi * 1.5) * (1.0 - t)
            offset_y = damp * -5.0
            scale_x = 1.0 + damp * 0.02
            scale_y = 1.0 - damp * 0.02
            morph_factor = max(0.0, 0.20 * (1.0 - t))

        # Composite base frame by blending stance and roar
        if morph_factor <= 0.001:
            base_frame = stance.copy()
        elif morph_factor >= 0.999:
            base_frame = roar.copy()
        else:
            base_frame = Image.blend(stance, roar, morph_factor)

        # Apply transforms
        cur_w = int(work_size[0] * scale_x)
        cur_h = int(work_size[1] * scale_y)
        frame_transformed = base_frame.resize((cur_w, cur_h), Image.Resampling.LANCZOS)

        if abs(rotation) > 0.1:
            frame_transformed = frame_transformed.rotate(rotation, resample=Image.Resampling.BICUBIC, expand=True)

        if brightness != 1.0:
            enhancer = ImageEnhance.Brightness(frame_transformed)
            frame_transformed = enhancer.enhance(brightness)

        # Place onto standard frame canvas
        frame_canvas = Image.new("RGBA", (FRAME_W, FRAME_H), (0, 0, 0, 0))

        # Downscale transformed to fit inside FRAME_W x FRAME_H nicely
        max_dim = int(FRAME_W * 0.90)
        fw, fh = frame_transformed.size
        fit_ratio = min(max_dim / float(fw), max_dim / float(fh))
        final_w = int(fw * fit_ratio)
        final_h = int(fh * fit_ratio)
        frame_fitted = frame_transformed.resize((final_w, final_h), Image.Resampling.LANCZOS)

        paste_x = int((FRAME_W - final_w) / 2.0 + offset_x * 0.5)
        paste_y = int((FRAME_H - final_h) / 2.0 - offset_y * 0.5)

        # Clamp inside frame
        paste_x = max(0, min(FRAME_W - final_w, paste_x))
        paste_y = max(0, min(FRAME_H - final_h, paste_y))

        frame_canvas.paste(frame_fitted, (paste_x, paste_y), frame_fitted)

        # Paste onto sprite sheet
        col = idx % COLS
        row = idx // COLS
        sheet.paste(frame_canvas, (col * FRAME_W, row * FRAME_H), frame_canvas)

    sheet.save(out_path, format="PNG", optimize=True)
    print(f"Generated {out_path} ({sheet.size[0]}x{sheet.size[1]})")

if __name__ == "__main__":
    animals = [
        ("lion_stance.png", "lion_roar.png", "lion_anim.png", "lion"),
        ("elephant_stance.png", "elephant_trumpet.png", "elephant_anim.png", "elephant"),
        ("eagle_stance.png", "eagle_screech.png", "eagle_anim.png", "eagle"),
        ("horse_stance.png", "horse_rear.png", "horse_anim.png", "horse"),
    ]

    for stance_fn, roar_fn, out_fn, a_type in animals:
        s_path = os.path.join(ANIMALS_DIR, stance_fn)
        r_path = os.path.join(ANIMALS_DIR, roar_fn)
        o_path = os.path.join(ANIMALS_DIR, out_fn)
        create_sprite_sheet(s_path, r_path, o_path, a_type)
