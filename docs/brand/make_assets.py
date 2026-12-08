#!/usr/bin/env python3
"""Render the IPVIO mark (docs/brand/ipvio-mark.svg geometry) into the app's raster assets (T-129).

Needs Pillow. The SVG is the master; this script repeats its numbers (100 x 100 grid) because the plain renderers
available here do not support SVG masks. Run from the repository root:

    python3 docs/brand/make_assets.py

Writes: app/src/main/res/drawable/ic_brand_mark.png, ic_logo_fg.png, ic_logo_mono.png, banner.png and the legacy
launcher icons app/src/main/res/mipmap-*/ic_launcher.webp and ic_launcher_round.webp (Android 7.x only).
"""
from PIL import Image, ImageChops, ImageDraw, ImageFont

RES = "app/src/main/res/"
NAVY = (1, 4, 14)          # same colour as ic_launcher_background.xml
BG = (11, 15, 25)          # IPVIO Navy #0B0F19
C1 = (0x4A, 0xDE, 0x80)    # #4ADE80
C2 = (0x2D, 0xD4, 0xBF)    # #2DD4BF
SS = 4                     # supersampling


def mark(px: int, mono: bool = False) -> Image.Image:
    """The mark on a transparent square of px x px (100 x 100 grid, body 44 x 90 centred)."""
    n = px * SS
    k = n / 100.0

    def box(x0, y0, x1, y1):
        return [x0 * k, y0 * k, x1 * k, y1 * k]

    # body: 44 x 90 at (28, 5), radius 22
    body = Image.new("L", (n, n), 0)
    ImageDraw.Draw(body).rounded_rectangle(box(28, 5, 72, 95), radius=22 * k, fill=255)
    # cut-outs: hole, two key slots, dot
    cut = Image.new("L", (n, n), 0)
    d = ImageDraw.Draw(cut)
    d.ellipse(box(36, 20, 64, 48), fill=255)
    d.rounded_rectangle(box(42, 57, 58, 62.5), radius=2.75 * k, fill=255)
    d.rounded_rectangle(box(42, 67, 58, 72.5), radius=2.75 * k, fill=255)
    d.ellipse(box(47, 78, 53, 84), fill=255)
    alpha = ImageChops.subtract(body, cut)
    if mono:
        fill = Image.new("RGB", (n, n), (255, 255, 255))
    else:
        # linear gradient, top left to bottom right (x1 0, y1 0, x2 .4, y2 1 of the body box)
        fill = Image.new("RGB", (n, n))
        px_ = fill.load()
        bx0, by0, bw, bh = 28 * k, 5 * k, 44 * k, 90 * k
        gx, gy = 0.4 * bw, 1.0 * bh
        den = gx * gx + gy * gy
        for y in range(n):
            for x in range(n):
                t = ((x - bx0) * gx + (y - by0) * gy) / den
                t = 0.0 if t < 0 else 1.0 if t > 1 else t
                px_[x, y] = tuple(int(round(C1[i] + (C2[i] - C1[i]) * t)) for i in range(3))
    out = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    out.paste(fill, (0, 0), alpha)
    # white play sign: triangle (46.5,28.5) (56,34) (46.5,39.5), stroke 2.5 with round joins
    play = Image.new("L", (n, n), 0)
    pd = ImageDraw.Draw(play)
    pts = [(46.5 * k, 28.5 * k), (56 * k, 34 * k), (46.5 * k, 39.5 * k)]
    pd.polygon(pts, fill=255)
    r = 1.25 * k
    for i in range(3):
        a, b = pts[i], pts[(i + 1) % 3]
        pd.line([a, b], fill=255, width=int(2.5 * k))
        pd.ellipse([a[0] - r, a[1] - r, a[0] + r, a[1] + r], fill=255)
    white = Image.new("RGBA", (n, n), (255, 255, 255, 255))
    out.paste(white, (0, 0), play)
    return out.resize((px, px), Image.LANCZOS)


def on_square(m: Image.Image, size: int, height_ratio: float, bg=None) -> Image.Image:
    """Mark scaled so the body is height_ratio of the canvas high, centred, on bg (or transparent)."""
    scale = size * height_ratio / (90.0 / 100.0 * m.height)
    mm = m.resize((int(m.width * scale), int(m.height * scale)), Image.LANCZOS)
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0) if bg is None else bg + (255,))
    canvas.alpha_composite(mm, ((size - mm.width) // 2, (size - mm.height) // 2))
    return canvas


def main():
    big = mark(1024)
    # in-app mark: 256 x 256, transparent
    on_square(big, 256, 0.94).save(RES + "drawable/ic_brand_mark.png")
    # adaptive icon foreground: 432 x 432 on the icon background, mark inside the safe zone (66 of 108)
    on_square(big, 432, 0.56, NAVY).convert("RGB").save(RES + "drawable/ic_logo_fg.png")
    # themed (monochrome) icon: white silhouette on transparent
    on_square(mark(1024, mono=True), 432, 0.56).save(RES + "drawable/ic_logo_mono.png")
    # TV banner 640 x 360: mark on the left, wordmark "IPVIO" on the right, on IPVIO Navy
    ban = Image.new("RGBA", (640, 360), BG + (255,))
    m = on_square(big, 360, 0.62)
    ban.alpha_composite(m, (30, 0))
    f = ImageFont.truetype("/usr/share/fonts/opentype/inter/Inter-Bold.otf", 92)
    d = ImageDraw.Draw(ban)
    d.text((300, 182), "IPVIO", font=f, fill=(255, 255, 255), anchor="lm")
    ban.convert("RGB").save(RES + "drawable/banner.png")
    # legacy launcher icons (Android 7.x): mark on the navy square (round: on a circle)
    for dens, px in (("mdpi", 48), ("hdpi", 72), ("xhdpi", 96), ("xxhdpi", 144), ("xxxhdpi", 192)):
        sq = on_square(big, px * 4, 0.72, NAVY)
        sq.resize((px, px), Image.LANCZOS).convert("RGB").save(RES + f"mipmap-{dens}/ic_launcher.webp", quality=95)
        circ = Image.new("L", (px * 4, px * 4), 0)
        ImageDraw.Draw(circ).ellipse([0, 0, px * 4 - 1, px * 4 - 1], fill=255)
        rd = Image.new("RGBA", (px * 4, px * 4), (0, 0, 0, 0))
        rd.paste(sq, (0, 0), circ)
        rd.resize((px, px), Image.LANCZOS).save(RES + f"mipmap-{dens}/ic_launcher_round.webp", quality=95)


if __name__ == "__main__":
    main()
