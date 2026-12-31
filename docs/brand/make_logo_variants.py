"""Colour versions of the IPVIO emblem as app icons and TV banners (T-740).

The shape, light and shadow come unchanged from docs/brand/ipvio-logo-source.png; only the colours are mapped.
Run from the repository root: python3 docs/brand/make_logo_variants.py (needs Pillow and numpy).
"""
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

OUT = sys.argv[1] if len(sys.argv) > 1 else 'docs/brand/icons'
SRC = Image.open('docs/brand/ipvio-logo-source.png').convert('RGB').crop((290, 195, 754, 680))
UP = 3
BIG = SRC.resize((SRC.width * UP, SRC.height * UP), Image.LANCZOS)
RGB = np.asarray(BIG).astype(float) / 255
V, LOW = RGB.max(2), RGB.min(2)


def outline():
    """Mask of the emblem: per angle around the hole the inner and outer bright edge, smoothed to clean curves."""
    h, w = V.shape
    cx, cy, n = w * .47, h * .50, 2880
    ang = np.arange(n) * 2 * np.pi / n
    r = np.arange(0, 760, .5)
    px = np.clip((cx + np.cos(ang)[:, None] * r).round().astype(int), 0, w - 1)
    py = np.clip((cy + np.sin(ang)[:, None] * r).round().astype(int), 0, h - 1)
    soft = np.asarray(Image.fromarray((V * 255).astype('uint8')).filter(ImageFilter.GaussianBlur(2))) / 255
    lit = soft[py, px]
    inner = r[(lit > .42).argmax(1)]
    outer = r[len(r) - 1 - (lit[:, ::-1] > .62).argmax(1)]

    def smooth(v, med, sig):
        k = np.arange(-med, med + 1)
        v = np.median(v[(np.arange(n)[:, None] + k) % n], axis=1)
        k = np.arange(-4 * sig, 4 * sig + 1)
        g = np.exp(-(k / sig) ** 2 / 2)
        return (v[(np.arange(n)[:, None] + k) % n] * g / g.sum()).sum(1)
    inner, outer = smooth(inner, 50, 14), smooth(outer, 24, 10)
    y, x = np.mgrid[0:h, 0:w]
    a = np.arctan2(y - cy, x - cx) % (2 * np.pi)
    d = np.hypot(x - cx, y - cy)
    ri, ro = (np.interp(a, np.append(ang, 2 * np.pi), np.append(e, e[0])) for e in (inner, outer))
    return np.clip((d - ri) / 3 + .5, 0, 1) * np.clip((ro - d) / 3 + .5, 0, 1)


MASK = outline()
ys, xs = np.where(MASK > .5)
BOX = (xs.min() - 6, ys.min() - 6, xs.max() + 7, ys.max() + 7)
LIGHT = np.asarray(Image.fromarray(((V + LOW) / 2 * 255).astype('uint8')).filter(ImageFilter.GaussianBlur(2))) / 255


def rgb(c):
    return np.array([int(c[i:i + 2], 16) for i in (1, 3, 5)], float) / 255


def emblem(stops):
    """RGBA emblem; stops = (lightness, colour) pairs, or None for the original colours."""
    if stops is None:
        col = np.clip(RGB * .97 + (1 - V[..., None]) ** 2 * rgb('#241a5c'), 0, 1)
    else:
        p = [s[0] for s in stops]
        c = np.array([rgb(s[1]) for s in stops])
        col = np.dstack([np.interp(LIGHT, p, c[:, k]) for k in range(3)])
    im = Image.fromarray((np.dstack([col, MASK]) * 255).round().astype('uint8'), 'RGBA').crop(BOX)
    return im


def ground(W, H, cx, cy, r, inner, outer):
    y, x = np.mgrid[0:H, 0:W]
    t = np.clip(np.hypot(x - cx, y - cy) / r, 0, 1)
    t = (t * t * (3 - 2 * t))[..., None]
    a = (rgb(inner) * (1 - t) + rgb(outer) * t) * 255
    return Image.fromarray(np.clip(a + np.random.default_rng(1).uniform(-.5, .5, (H, W, 1)), 0, 255).round().astype('uint8')).convert('RGBA')


def place(bg, em, size, cx, cy, shade):
    e = em.copy()
    e.thumbnail((size, size), Image.LANCZOS)
    x, y = round(cx - e.width / 2), round(cy - e.height / 2)
    if shade:
        s = Image.new('RGBA', bg.size, (0, 0, 0, 0))
        s.paste((*[int(v * 255) for v in rgb(shade[0])], int(shade[1] * 255)), (x, y + round(size * .05)), e.getchannel('A'))
        bg.alpha_composite(s.filter(ImageFilter.GaussianBlur(size * .06)))
    bg.alpha_composite(e, (x, y))


# name: (lightness stops, background inside, background outside, shadow, wordmark colour)
ICONS = {
    'gold': ([(0, '#140a02'), (.18, '#5a3408'), (.42, '#c08a2c'), (.62, '#efc566'), (.85, '#fff0c2'), (1, '#fffdf4')],
             '#1d1710', '#060504', ('#000000', .7), '#ffffff'),
    'platinum': ([(0, '#0b0d11'), (.18, '#3b414c'), (.42, '#8f98a6'), (.62, '#cdd3dc'), (.85, '#f6f8fb'), (1, '#ffffff')],
                 '#23272e', '#090b0e', ('#000000', .7), '#ffffff'),
    'crimson': ([(0, '#160205'), (.18, '#5c0713'), (.42, '#c4122a'), (.62, '#f2394a'), (.85, '#ff9c9c'), (1, '#fff0ee')],
                '#1c0a0d', '#060203', ('#000000', .7), '#ffffff'),
    'ice': ([(0, '#020a1c'), (.18, '#0a2f6b'), (.42, '#1f7fe0'), (.62, '#5cb8ff'), (.85, '#c9ebff'), (1, '#ffffff')],
            '#0b1a33', '#030812', ('#000000', .7), '#ffffff'),
    'light': (None, '#ffffff', '#e6e9f0', ('#3a3f66', .35), '#14161c'),
}

if __name__ == '__main__':
    mark = Image.open('app/src/main/res/drawable/ic_brand_wordmark.png').convert('RGBA')
    mark = mark.resize((290, round(290 * mark.height / mark.width)), Image.LANCZOS)
    for name, (stops, inner, outer, shade, ink) in ICONS.items():
        em = emblem(stops)
        bg = ground(864, 864, 432, 390, 430, inner, outer)
        place(bg, em, 440, 440, 432, shade)
        bg.convert('RGB').save(f'{OUT}/{name}.png', optimize=True)
        bg = ground(640, 360, 160, 170, 420, inner, outer)
        place(bg, em, 212, 160, 180, shade)
        ink_im = Image.new('RGBA', mark.size, ink)
        ink_im.putalpha(mark.getchannel('A'))
        bg.alpha_composite(ink_im, (300, (360 - mark.height) // 2))
        bg.convert('RGB').save(f'{OUT}/{name}-banner.png', optimize=True)
