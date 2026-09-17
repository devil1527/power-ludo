import os
import math
from collections import deque
import numpy as np
from PIL import Image, ImageFilter, ImageDraw, ImageOps, ImageEnhance

BRAIN_DIR = r"C:\Users\hp\.gemini\antigravity-ide\brain\3ba4999f-e421-4b76-a5e0-8f56a4db617c"
TARGET_DIR = r"core\src\main\resources\assets\animals"
FRAME_W = 256
FRAME_H = 256
COLS = 5
ROWS = 4
TOTAL_FRAMES = 20

CHARACTER_SOURCES = [
    ("lion_stance", "lion_stance_1789625275720.jpg", 34, 6.0),
    ("lion_roar",   "lion_roar_1789625303532.jpg",   34, 6.0),
    ("elephant_stance", "elephant_stance_1789625329845.jpg", 38, 6.0),
    ("elephant_trumpet", "elephant_trumpet_1789625354359.jpg", 38, 6.0),
    ("eagle_stance", "eagle_stance_1789625376289.jpg", 28, 6.0),
    ("eagle_screech", "eagle_screech_1789625400490.jpg", 28, 6.0),
    ("horse_stance", "horse_stance_1789625429118.jpg", 30, 6.0),
    ("horse_rear",   "horse_rear_1789625461316.jpg",   30, 6.0),
]

def segment_character(src_path, max_lum_thresh=35.0, grad_thresh=6.0):
    im = Image.open(src_path).convert("RGB")
    w, h = im.size
    arr = np.array(im, dtype=np.float32)

    lum = 0.299 * arr[:,:,0] + 0.587 * arr[:,:,1] + 0.114 * arr[:,:,2]
    chroma = arr.max(axis=2) - arr.min(axis=2)

    # Protection rule: anything with moderate saturation or brightness is definitely the 3D character
    is_protected = (chroma > 16.0) | (arr.max(axis=2) > 80.0)

    # Compute gradient magnitude
    gx = np.zeros_like(lum)
    gy = np.zeros_like(lum)
    gx[:, 1:-1] = np.abs(lum[:, 2:] - lum[:, :-2]) * 0.5
    gy[1:-1, :] = np.abs(lum[2:, :] - lum[:-2, :]) * 0.5
    grad = np.sqrt(gx**2 + gy**2)

    # Dilate gradient slightly so boundaries have no 1px leaks
    grad_img = Image.fromarray((grad * 5).clip(0, 255).astype(np.uint8)).filter(ImageFilter.MaxFilter(3))
    grad_dilated = np.array(grad_img, dtype=np.float32) / 5.0
    is_barrier = (grad_dilated > grad_thresh) | is_protected

    # Perimeter flood fill for background
    visited = np.zeros((h, w), dtype=bool)
    is_bg = np.zeros((h, w), dtype=bool)
    q = deque()

    for y in range(h):
        for x in [0, 1, w-2, w-1]:
            if not visited[y, x] and not is_barrier[y, x] and lum[y, x] < max_lum_thresh and not is_protected[y, x]:
                visited[y, x] = True
                is_bg[y, x] = True
                q.append((y, x))
    for x in range(w):
        for y in [0, 1, h-2, h-1]:
            if not visited[y, x] and not is_barrier[y, x] and lum[y, x] < max_lum_thresh and not is_protected[y, x]:
                visited[y, x] = True
                is_bg[y, x] = True
                q.append((y, x))

    while q:
        cy, cx = q.popleft()
        for dy, dx in ((-1,0), (1,0), (0,-1), (0,1)):
            ny, nx = cy + dy, cx + dx
            if 0 <= ny < h and 0 <= nx < w:
                if not visited[ny, nx]:
                    visited[ny, nx] = True
                    if not is_barrier[ny, nx] and lum[ny, nx] < max_lum_thresh and not is_protected[ny, nx]:
                        is_bg[ny, nx] = True
                        q.append((ny, nx))

    fg = ~is_bg
    alpha_raw = Image.fromarray((fg.astype(np.float32) * 255.0).astype(np.uint8), mode='L')
    inverted = ImageOps.invert(alpha_raw)
    ImageDraw.floodfill(inverted, (0, 0), 0)
    holes_filled = Image.fromarray(np.maximum(np.array(alpha_raw), np.array(inverted)))
    alpha_feathered = holes_filled.filter(ImageFilter.GaussianBlur(1.2))

    rgba = im.convert("RGBA")
    rgba.putalpha(alpha_feathered)

    # Crop to bounding box with 6% margins and center on square 512x512
    bbox = rgba.getbbox()
    if bbox:
        bx0, by0, bx1, by1 = bbox
        bw = bx1 - bx0
        bh = by1 - by0
        max_side = max(bw, bh)
        pad = int(max_side * 0.06)
        target_side = max_side + pad * 2

        square_canvas = Image.new("RGBA", (target_side, target_side), (0, 0, 0, 0))
        char_crop = rgba.crop(bbox)
        paste_x = (target_side - bw) // 2
        paste_y = (target_side - bh) // 2
        square_canvas.paste(char_crop, (paste_x, paste_y), char_crop)
        return square_canvas.resize((512, 512), Image.Resampling.LANCZOS)
    return rgba.resize((512, 512), Image.Resampling.LANCZOS)

def create_sprite_sheet(stance_path, roar_path, out_path, animal_type):
    stance = Image.open(stance_path).convert("RGBA")
    roar   = Image.open(roar_path).convert("RGBA")

    work_size = (384, 384)
    stance = stance.resize(work_size, Image.Resampling.LANCZOS)
    roar   = roar.resize(work_size, Image.Resampling.LANCZOS)

    sheet = Image.new("RGBA", (FRAME_W * COLS, FRAME_H * ROWS), (0, 0, 0, 0))

    for idx in range(TOTAL_FRAMES):
        morph_factor = 0.0
        scale_x = 1.0
        scale_y = 1.0
        offset_x = 0.0
        offset_y = 0.0
        rotation = 0.0
        brightness = 1.0

        if idx <= 4:
            # Entrance / walk / swoop (frames 0..4)
            t = idx / 4.0
            step_phase = math.sin(t * math.pi * 2.0)
            bob = math.cos(t * math.pi * 2.0) * 6.0

            if animal_type == "lion":
                offset_x = (1.0 - t) * -16.0
                offset_y = bob - (1.0 - t) * 8.0
                rotation = step_phase * 1.5
                scale_x = 0.92 + t * 0.08
                scale_y = 0.92 + t * 0.08
            elif animal_type == "elephant":
                offset_x = (1.0 - t) * -14.0
                offset_y = abs(step_phase) * -6.0
                rotation = step_phase * 1.0
                scale_x = 0.90 + t * 0.10
                scale_y = 0.90 + t * 0.10
            elif animal_type == "eagle":
                offset_x = (1.0 - t) * 16.0
                offset_y = (1.0 - t) * 14.0
                rotation = (1.0 - t) * 4.0
                scale_x = 0.90 + t * 0.10
                scale_y = 0.90 + t * 0.10
            elif animal_type == "horse":
                offset_x = (1.0 - t) * 16.0
                offset_y = bob * 1.0
                rotation = step_phase * 1.5
                scale_x = 0.90 + t * 0.10
                scale_y = 0.90 + t * 0.10

        elif idx <= 9:
            # Idle / breathing & poise (frames 5..9)
            t = (idx - 5) / 4.0
            breath = math.sin(t * math.pi)
            scale_x = 1.0 + breath * 0.02
            scale_y = 1.0 + breath * 0.03
            offset_y = -breath * 3.0

        elif idx <= 15:
            # Special action / roar climax (frames 10..15)
            roar_progress = [0.25, 0.65, 1.0, 1.0, 0.85, 0.40][idx - 10]
            morph_factor = roar_progress

            if animal_type == "lion":
                scale_x = 1.0 + roar_progress * 0.06
                scale_y = 1.0 + roar_progress * 0.06
                offset_y = roar_progress * 4.0
                brightness = 1.0 + roar_progress * 0.06
            elif animal_type == "elephant":
                scale_x = 1.0 + roar_progress * 0.05
                scale_y = 1.0 + roar_progress * 0.08
                offset_y = roar_progress * 8.0
                brightness = 1.0 + roar_progress * 0.06
            elif animal_type == "eagle":
                scale_x = 1.0 + roar_progress * 0.08
                scale_y = 1.0 + roar_progress * 0.06
                offset_y = roar_progress * 6.0
                brightness = 1.0 + roar_progress * 0.08
            elif animal_type == "horse":
                scale_x = 1.0 + roar_progress * 0.04
                scale_y = 1.0 + roar_progress * 0.10
                offset_y = roar_progress * 12.0
                brightness = 1.0 + roar_progress * 0.06

        else:
            # Settle (frames 16..19)
            t = (idx - 16) / 3.0
            damp = math.cos(t * math.pi * 1.5) * (1.0 - t)
            offset_y = damp * -3.0
            morph_factor = max(0.0, 0.15 * (1.0 - t))

        # Blend stance and action
        if morph_factor <= 0.001:
            base_frame = stance.copy()
        elif morph_factor >= 0.999:
            base_frame = roar.copy()
        else:
            base_frame = Image.blend(stance, roar, morph_factor)

        # Scale
        cur_w = max(10, int(work_size[0] * scale_x))
        cur_h = max(10, int(work_size[1] * scale_y))
        frame_transformed = base_frame.resize((cur_w, cur_h), Image.Resampling.LANCZOS)

        if abs(rotation) > 0.1:
            frame_transformed = frame_transformed.rotate(rotation, resample=Image.Resampling.BICUBIC, expand=True)

        if brightness != 1.0:
            enhancer = ImageEnhance.Brightness(frame_transformed)
            frame_transformed = enhancer.enhance(brightness)

        # Fit nicely inside 256x256 frame with generous margins (88% max dim)
        max_dim = int(FRAME_W * 0.88)
        fw, fh = frame_transformed.size
        fit_ratio = min(max_dim / float(fw), max_dim / float(fh))
        final_w = int(fw * fit_ratio)
        final_h = int(fh * fit_ratio)
        frame_fitted = frame_transformed.resize((final_w, final_h), Image.Resampling.LANCZOS)

        frame_canvas = Image.new("RGBA", (FRAME_W, FRAME_H), (0, 0, 0, 0))
        paste_x = int((FRAME_W - final_w) / 2.0 + offset_x * 0.4)
        paste_y = int((FRAME_H - final_h) / 2.0 - offset_y * 0.4)

        paste_x = max(0, min(FRAME_W - final_w, paste_x))
        paste_y = max(0, min(FRAME_H - final_h, paste_y))

        frame_canvas.paste(frame_fitted, (paste_x, paste_y), frame_fitted)

        col = idx % COLS
        row = idx // COLS
        sheet.paste(frame_canvas, (col * FRAME_W, row * FRAME_H), frame_canvas)

    sheet.save(out_path, format="PNG", optimize=True)
    print(f"Generated animation sheet: {out_path} ({sheet.size[0]}x{sheet.size[1]})")

if __name__ == "__main__":
    os.makedirs(TARGET_DIR, exist_ok=True)
    print("=== Processing 3D Character Cutouts with Edge Barriers ===")

    for tag, filename, max_lum, grad_thresh in CHARACTER_SOURCES:
        src = os.path.join(BRAIN_DIR, filename)
        out = os.path.join(TARGET_DIR, tag + ".png")
        print(f"Processing {tag} from {filename}...")
        cutout = segment_character(src, max_lum_thresh=max_lum, grad_thresh=grad_thresh)
        cutout.save(out, "PNG", optimize=True)
        print(f"  Saved {out}")

    print("\n=== Generating 20-Frame 3D Animation Sheets ===")
    animations = [
        ("lion_stance.png", "lion_roar.png", "lion_anim.png", "lion"),
        ("elephant_stance.png", "elephant_trumpet.png", "elephant_anim.png", "elephant"),
        ("eagle_stance.png", "eagle_screech.png", "eagle_anim.png", "eagle"),
        ("horse_stance.png", "horse_rear.png", "horse_anim.png", "horse"),
    ]

    for s_fn, r_fn, o_fn, a_type in animations:
        s_p = os.path.join(TARGET_DIR, s_fn)
        r_p = os.path.join(TARGET_DIR, r_fn)
        o_p = os.path.join(TARGET_DIR, o_fn)
        create_sprite_sheet(s_p, r_p, o_p, a_type)

    print("\n=== Updating Fallback Mascot JPEGs ===")
    compat = {
        "lion_stance.png": "lion.jpg",
        "elephant_stance.png": "elephant.jpg",
        "eagle_stance.png": "eagle.jpg",
        "horse_stance.png": "horse.jpg"
    }
    for src_png, dst_jpg in compat.items():
        src_full = os.path.join(TARGET_DIR, src_png)
        if os.path.exists(src_full):
            # Composite onto subtle dark circular studio background for JPEG fallback
            im = Image.open(src_full).convert("RGBA")
            bg = Image.new("RGB", (512, 512), (18, 16, 28))
            bg.paste(im, (0, 0), im)
            bg.save(os.path.join(TARGET_DIR, dst_jpg), "JPEG", quality=92)
            print(f"  Updated fallback: {dst_jpg}")

    print("\nALL 3D CHARACTER ASSETS READY!")
