#!/usr/bin/env python3
"""Render the neon remote logo into the app's in-app drawables.

Needs numpy and Pillow. The geometry is written on a 1024 grid (the emblem canvas), drawn at 2x and reduced by
block averaging, so the edges stay sharp at every density. Run from the repository root:

    python3 docs/brand/make_neon_logo.py

Writes:
- app/src/main/res/drawable/ic_brand_mark.png    512 x 512 emblem; replaces the earlier mark for BrandMark
                                                 (sidebar, home, playlist dialog, loading screen)
- app/src/main/res/drawable/ic_brand_lockup.png  emblem with a bold "IPVIO" wordmark (Inter Black, white)

The launcher icons are not written here; they keep the app icon from docs/brand/make_icons.py.
"""
import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

RES = "app/src/main/res/drawable/"
FONT = "/usr/share/fonts/opentype/inter/Inter-Black.otf"
K = 2                       # drawing scale: 1024 grid -> 2048 px
N = 1024 * K

DISC = (8, 12, 22)          # dark centre of the ring
REMOTE_TOP = (22, 31, 52)   # remote body, top
REMOTE_BOTTOM = (10, 15, 28)
PLAY_FILL = (14, 21, 38)
SLOT_RING = (51, 65, 85)    # outline of the small dot at the bottom
WHITE = (255, 255, 255)     # play sign and wordmark

# colour around a centre: angle in degrees, counter-clockwise, 0 = right, 90 = top
STOPS = [
    (0, (255, 79, 216)),     # pink
    (45, (168, 85, 247)),    # purple
    (90, (45, 230, 192)),    # teal green
    (135, (74, 222, 128)),   # green
    (200, (34, 211, 238)),   # cyan
    (240, (59, 130, 246)),   # blue
    (275, (139, 92, 246)),   # violet
    (315, (217, 70, 239)),   # magenta
    (360, (255, 79, 216)),   # pink again
]

# row and column index of every pixel
YS, XS = np.mgrid[0:N, 0:N].astype(np.float32)


def pt(v):
    """Grid value to pixels."""
    return v * K


def mask(draw_fn):
    """Anti-alias-ready coverage of a drawn shape, 0..1, at N x N."""
    im = Image.new("L", (N, N), 0)
    draw_fn(ImageDraw.Draw(im))
    return np.asarray(im, dtype=np.float32) / 255.0


def circle(cx, cy, r):
    return lambda d: d.ellipse([pt(cx - r), pt(cy - r), pt(cx + r), pt(cy + r)], fill=255)


def rrect(cx, cy, w, h, r):
    return lambda d: d.rounded_rectangle(
        [pt(cx - w / 2), pt(cy - h / 2), pt(cx + w / 2), pt(cy + h / 2)], radius=pt(r), fill=255
    )


def blur(m, radius):
    im = Image.fromarray((np.clip(m, 0, 1) * 255).astype(np.uint8))
    return np.asarray(im.filter(ImageFilter.GaussianBlur(radius * K)), dtype=np.float32) / 255.0


def conic(cx, cy):
    """RGB field (N x N x 3, 0..1) with the colour stops going round the centre (cx, cy)."""
    ang = np.degrees(np.arctan2(-(YS - pt(cy)), XS - pt(cx))) % 360
    stops_a = [s[0] for s in STOPS]
    out = np.empty((N, N, 3), np.float32)
    for c in range(3):
        out[..., c] = np.interp(ang, stops_a, [s[1][c] for s in STOPS]) / 255.0
    return out


def solid(rgb):
    return np.broadcast_to(np.array(rgb, np.float32) / 255.0, (N, N, 3))


class Canvas:
    """Premultiplied RGB plus alpha, composited with 'over'."""

    def __init__(self):
        self.rgb = np.zeros((N, N, 3), np.float32)
        self.a = np.zeros((N, N), np.float32)

    def over(self, colour, alpha):
        alpha = np.clip(alpha, 0, 1)
        self.rgb = colour * alpha[..., None] + self.rgb * (1 - alpha[..., None])
        self.a = alpha + self.a * (1 - alpha)


def down(arr, f):
    """Block average by f (works for H x W and H x W x C arrays)."""
    h, w = arr.shape[0], arr.shape[1]
    shape = (h // f, f, w // f, f) + arr.shape[2:]
    return arr.reshape(shape).mean(axis=(1, 3))


def emblem():
    """Return premultiplied (rgb, a) at 1024 x 1024."""
    cv = Canvas()
    ring_c = (512, 512)

    # neon ring
    outer = mask(circle(ring_c[0], ring_c[1], 381))
    inner = mask(circle(ring_c[0], ring_c[1], 351))
    ring = np.clip(outer - inner, 0, 1)
    cv.over(conic(*ring_c), blur(ring, 16) * 0.9)
    cv.over(conic(*ring_c), ring)
    cv.over(solid(DISC), inner)

    # remote body with a gradient border
    rc = (512, 512)           # centred on the ring (T-137: was 502, 500)
    body = mask(rrect(rc[0], rc[1], 245, 491, 87))
    body_in = mask(rrect(rc[0], rc[1], 233, 479, 81))
    border = np.clip(body - body_in, 0, 1)
    cv.over(conic(*rc), blur(border, 8) * 0.8)
    t = np.clip((YS - pt(512 - 491 / 2)) / pt(491), 0, 1)[..., None]
    fill = np.array(REMOTE_TOP, np.float32)[None, None, :] / 255.0 * (1 - t) + \
        np.array(REMOTE_BOTTOM, np.float32)[None, None, :] / 255.0 * t
    cv.over(fill, body)
    cv.over(conic(*rc), border)

    # play button: gradient ring, dark disc, white play sign
    pc = (513, 405)           # body offset (+10, +12) from T-137
    p_out = mask(circle(pc[0], pc[1], 82))
    p_in = mask(circle(pc[0], pc[1], 73))
    p_ring = np.clip(p_out - p_in, 0, 1)
    cv.over(conic(*pc), blur(p_ring, 10) * 0.7)
    cv.over(conic(*pc), p_ring)
    cv.over(solid(PLAY_FILL), p_in)
    tri = [(483, 373), (483, 442), (544, 407)]
    play = mask(lambda d: d.polygon([(pt(x), pt(y)) for x, y in tri], fill=255))
    cv.over(solid(WHITE), play)

    # four coloured keys and one dot
    keys = [
        (460, 537, (255, 59, 92)), (513, 537, (61, 220, 132)), (566, 537, (255, 176, 32)),
        (460, 593, (34, 211, 238)), (513, 593, (139, 92, 246)), (566, 593, (255, 79, 216)),
    ]
    for x, y, col in keys:
        cv.over(solid(col), mask(circle(x, y, 19.5)))

    # small dot at the bottom: dark disc with a thin outline
    dot_out = mask(circle(513, 680, 26))
    dot_in = mask(circle(513, 680, 22))
    cv.over(solid(SLOT_RING), np.clip(dot_out - dot_in, 0, 1))
    cv.over(solid(DISC), dot_in)

    rgb = down(cv.rgb, K)
    a = down(cv.a, K)
    return rgb, a


def unpremult(rgb, a):
    out = np.zeros(rgb.shape, np.float32)
    np.divide(rgb, a[..., None], out=out, where=a[..., None] > 0)
    return np.dstack([np.clip(out, 0, 1) * 255, a * 255]).astype(np.uint8)


def lockup(rgb, a):
    """Emblem plus 'IPVIO' in Inter Black, cap height 300 on the 1024 grid, cropped to the content."""
    font = ImageFont.truetype(FONT, 412)
    bb = font.getbbox("IPVIO", anchor="ls")
    text_x = 960
    width = text_x + bb[2] + 24
    baseline = 512 - bb[1] / 2          # centre of the capitals on the emblem centre (bb[1] is negative)
    im = Image.new("L", (width, 1024), 0)
    ImageDraw.Draw(im).text((text_x, baseline), "IPVIO", font=font, fill=255, anchor="ls")
    tm = np.asarray(im, dtype=np.float32) / 255.0

    w_rgb = np.zeros((1024, width, 3), np.float32)
    w_a = np.zeros((1024, width), np.float32)
    w_rgb[:, :1024] = rgb
    w_a[:, :1024] = a
    white = np.ones((1024, width, 3), np.float32)
    out_rgb = white * tm[..., None] + w_rgb * (1 - tm[..., None])
    out_a = tm + w_a * (1 - tm)

    ys, xs = np.where(out_a > 0.004)
    y0, y1, x0, x1 = ys.min(), ys.max() + 1, xs.min(), xs.max() + 1
    out_rgb = out_rgb[y0:y1, x0:x1]
    out_a = out_a[y0:y1, x0:x1]
    h, w = out_a.shape
    pad_h, pad_w = h % 2, w % 2
    if pad_h or pad_w:
        out_rgb = np.pad(out_rgb, ((0, pad_h), (0, pad_w), (0, 0)))
        out_a = np.pad(out_a, ((0, pad_h), (0, pad_w)))
    return down(out_rgb, 2), down(out_a, 2)


def wordmark():
    """The bold "IPVIO" alone, white on transparent, cropped to the capitals (T-137: the loading screen turns the emblem next to it)."""
    font = ImageFont.truetype(FONT, 412)
    bb = font.getbbox("IPVIO", anchor="ls")
    pad = 8
    im = Image.new("RGBA", (bb[2] - bb[0] + 2 * pad, bb[3] - bb[1] + 2 * pad), (0, 0, 0, 0))
    ImageDraw.Draw(im).text((pad - bb[0], pad - bb[1]), "IPVIO", font=font, fill=(255, 255, 255, 255), anchor="ls")
    im = im.crop(im.getbbox())
    return im


def main():
    rgb, a = emblem()                                  # 1024
    mark_rgb, mark_a = down(rgb, 2), down(a, 2)        # 512
    Image.fromarray(unpremult(mark_rgb, mark_a), "RGBA").save(RES + "ic_brand_mark.png", optimize=True)

    lk_rgb, lk_a = lockup(rgb, a)                      # height 512
    Image.fromarray(unpremult(lk_rgb, lk_a), "RGBA").save(RES + "ic_brand_lockup.png", optimize=True)

    wordmark().save(RES + "ic_brand_wordmark.png", optimize=True)


if __name__ == "__main__":
    main()
