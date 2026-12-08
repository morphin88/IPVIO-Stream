"""Builds every IPVIO logo resource from docs/brand/ipvio-logo-source.png (1024 x 1024 RGB, neon logo on black).

Replaces the earlier logo sets: launcher and round icons, adaptive foreground and monochrome icon, TV banner,
in-app emblem (BrandMark), lockup (BrandLockup) and wordmark (BrandWordmark).
Run from the repository root: python3 docs/brand/make_new_logo.py (needs Pillow and numpy).

Brightness is used as opacity for the transparent images, so the black background drops out and the neon glow
stays soft on any dark screen. Old scripts (make_icons.py, make_neon_logo.py) describe the previous logo and are
no longer run for these files.
"""
from PIL import Image
import numpy as np

R = 'app/src/main/res'
SRC = Image.open('docs/brand/ipvio-logo-source.png').convert('RGB')
A = np.asarray(SRC).astype(float)
MAX = A.max(2)


def rgba_from_brightness(rgb, alpha_scale=1.0, colour=None):
    """RGBA image: opacity = brightest channel, colour = the pixel colour (or a fixed colour)."""
    a = np.clip(rgb.max(2) / 255.0 * alpha_scale, 0, 1)
    if colour is None:
        c = rgb / np.maximum(a[..., None] * 255.0, 1e-6) * 255.0
        c = np.clip(c, 0, 255)
    else:
        c = np.broadcast_to(np.array(colour, float), rgb.shape)
    return Image.fromarray(np.dstack([c, a * 255]).astype('uint8'), 'RGBA')


def bbox(mask):
    ys, xs = np.where(mask)
    return xs.min(), xs.max() + 1, ys.min(), ys.max() + 1


# Layout of the source: emblem in the upper part, bold wordmark below it (measured, see T-143 notes).
EMB_WIN = (260, 790, 190, 690)           # x0, x1, y0, y1 window that holds the emblem only
x0, x1, y0, y1 = bbox(MAX[EMB_WIN[2]:EMB_WIN[3], EMB_WIN[0]:EMB_WIN[1]] > 150)
ex0, ex1, ey0, ey1 = x0 + EMB_WIN[0], x1 + EMB_WIN[0], y0 + EMB_WIN[2], y1 + EMB_WIN[2]
ecx, ecy = (ex0 + ex1) / 2, (ey0 + ey1) / 2
half = max(ex1 - ex0, ey1 - ey0) / 2 + 12
emblem_crop = (round(ecx - half), round(ecy - half), round(ecx + half), round(ecy + half))

# Wordmark: white letters in the lower part of the image.
WM_Y0 = 680
wx0, wx1, wy0, wy1 = bbox(A[WM_Y0:840, :800, :].min(2) > 200)   # x up to 800: the frame corner sits right of the letters
wordmark = SRC.crop((wx0, wy0 + WM_Y0, wx1, wy1 + WM_Y0))

# 1) Launcher icons: the whole logo on black (the square keeps its rounded neon frame).
big = SRC.resize((1024, 1024), Image.LANCZOS)
mask = Image.new('L', (4096, 4096), 0)
from PIL import ImageDraw
ImageDraw.Draw(mask).ellipse((0, 0, 4095, 4095), fill=255)
for d, n in [('mdpi', 48), ('hdpi', 72), ('xhdpi', 96), ('xxhdpi', 144), ('xxxhdpi', 192)]:
    big.resize((n, n), Image.LANCZOS).save(f'{R}/mipmap-{d}/ic_launcher.webp', lossless=True)
    rb = big.resize((n, n), Image.LANCZOS).convert('RGBA')
    rb.putalpha(mask.resize((n, n), Image.LANCZOS))
    rb.save(f'{R}/mipmap-{d}/ic_launcher_round.webp', lossless=True)

# 2) Adaptive foreground (108 dp at 4x = 432 px): logo scaled to 232 px inside the 66 dp safe circle.
fg = Image.new('RGB', (432, 432), (0, 0, 0))
fg.paste(SRC.resize((232, 232), Image.LANCZOS), (100, 100))
fg.save(f'{R}/drawable/ic_logo_fg.png', optimize=True)

# 3) Themed (monochrome) icon: white silhouette of the whole logo.
mono = rgba_from_brightness(np.asarray(SRC.resize((432, 432), Image.LANCZOS)).astype(float), colour=(255, 255, 255))
mono.save(f'{R}/drawable/ic_logo_mono.png', optimize=True)

# 4) TV banner 640 x 360 (320 x 180 dp @2x): logo centred on a faint colour wash.
W, H = 640, 360
xx = np.linspace(0, 1, W)[None, :, None]
yy = np.linspace(0, 1, H)[:, None, None]
wash = np.array([20, 200, 255]) * np.exp(-((xx - 0.2) ** 2 / 0.08 + (yy - 0.5) ** 2 / 0.25)) * 0.10 \
    + np.array([160, 40, 255]) * np.exp(-((xx - 1.0) ** 2 / 0.15 + (yy - 1) ** 2 / 0.3)) * 0.08
banner = Image.fromarray(np.clip(wash, 0, 255).astype('uint8'), 'RGB').convert('RGBA')
logo = rgba_from_brightness(A, colour=None).resize((340, 340), Image.LANCZOS)
banner.alpha_composite(logo, ((W - 340) // 2, (H - 340) // 2))
banner.convert('RGB').save(f'{R}/drawable/banner.png', optimize=True)

# 5) In-app emblem without text (BrandMark, rotates on the loading screen): 512 px, transparent.
emblem = rgba_from_brightness(A[EMB_WIN[2]:EMB_WIN[3], EMB_WIN[0]:EMB_WIN[1]], colour=None)
emblem = emblem.crop((emblem_crop[0] - EMB_WIN[0], emblem_crop[1] - EMB_WIN[2],
                      emblem_crop[2] - EMB_WIN[0], emblem_crop[3] - EMB_WIN[2]))
emblem.resize((512, 512), Image.LANCZOS).save(f'{R}/drawable/ic_brand_mark.png', optimize=True)

# 6) Lockup: emblem and wordmark together, transparent, 512 px wide (BrandLockup).
lock = rgba_from_brightness(A, colour=None)
lock = lock.crop((ex0 - 60, ey0 - 60, ex1 + 60, wy1 + WM_Y0 + 20))
lock.thumbnail((512, 512), Image.LANCZOS)
lock.save(f'{R}/drawable/ic_brand_lockup.png', optimize=True)

# 7) Wordmark alone, white on transparent (BrandWordmark).
wm = np.asarray(wordmark).astype(float)
wm_alpha = np.clip((wm.min(2) - 100) / 155.0, 0, 1)      # only the white letters, not the neon glow
Image.fromarray(np.dstack([np.full(wm.shape[:2], 255.0)] * 3 + [wm_alpha * 255]).astype('uint8'), 'RGBA').save(
    f'{R}/drawable/ic_brand_wordmark.png', optimize=True)

print('emblem box', ex0, ex1, ey0, ey1, 'wordmark box', wx0, wx1, wy0 + WM_Y0, wy1 + WM_Y0)
