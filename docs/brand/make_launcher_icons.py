"""Builds the Android resources of the icons to choose from (T-740) from the pictures in docs/brand/icons/.

Per icon: adaptive picture, icon for Android 7 (square and round), TV banner and a small picture for the settings list.
Run from the repository root: python3 docs/brand/make_launcher_icons.py (needs Pillow).
"""
import os
from PIL import Image, ImageDraw

RES, SRC = 'app/src/main/res', 'docs/brand/icons'
# name: (colour behind the picture, seen only when a launcher moves the layers; one-colour version for themed icons)
ICONS = {'gold': ('#060504', 'ic_launcher_monochrome'), 'platinum': ('#090B0E', 'ic_launcher_monochrome'),
         'crimson': ('#060203', 'ic_launcher_monochrome'), 'ice': ('#030812', 'ic_launcher_monochrome'),
         'light': ('#E6E9F0', 'ic_launcher_monochrome'), 'soft': ('#8D84F5', 'icon_play_mono'), 'night': ('#23272E', 'icon_play_mono')}
for d in ('drawable-nodpi', 'drawable-xhdpi', 'mipmap-xxxhdpi', 'mipmap-anydpi-v26', 'values'):
    os.makedirs(f'{RES}/{d}', exist_ok=True)


def visible(im, n):
    """The middle 72 of 108 dp: what a launcher shows of an adaptive icon."""
    a, b = round(im.width / 6), round(im.width * 5 / 6)
    return im.crop((a, a, b, b)).resize((n, n), Image.LANCZOS)


def masked(im, radius):
    m = Image.new('L', (im.width * 4, im.width * 4))
    ImageDraw.Draw(m).rounded_rectangle((0, 0, m.width - 1, m.width - 1), radius * m.width, fill=255)
    im = im.convert('RGBA')
    im.putalpha(m.resize(im.size, Image.LANCZOS))
    return im


def thumb(im, name):
    visible(im, 144).save(f'{RES}/drawable-nodpi/icon_pic_{name}.webp', quality=92, method=6)


colours = []
for name, (colour, mono) in ICONS.items():
    im = Image.open(f'{SRC}/{name}.png').convert('RGB')
    im.resize((432, 432), Image.LANCZOS).save(f'{RES}/drawable-nodpi/icon_{name}.webp', quality=95, method=6)
    masked(visible(im, 192), .22).save(f'{RES}/mipmap-xxxhdpi/ic_launcher_{name}.webp', quality=95, method=6)
    masked(visible(im, 192), .5).save(f'{RES}/mipmap-xxxhdpi/ic_launcher_{name}_round.webp', quality=95, method=6)
    Image.open(f'{SRC}/{name}-banner.png').convert('RGB').save(f'{RES}/drawable-xhdpi/banner_{name}.webp', quality=95, method=6)
    thumb(im, name)
    xml = ('<?xml version="1.0" encoding="utf-8"?>\n<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
           f'    <background android:drawable="@color/icon_{name}" />\n    <foreground android:drawable="@drawable/icon_{name}" />\n'
           f'    <monochrome android:drawable="@drawable/{mono}" />\n</adaptive-icon>\n')
    for suffix in ('', '_round'):
        with open(f'{RES}/mipmap-anydpi-v26/ic_launcher_{name}{suffix}.xml', 'w') as f:
            f.write(xml)
    colours.append(f'    <color name="icon_{name}">{colour}</color>\n')
thumb(Image.open(f'{RES}/drawable/ic_logo_fg.png').convert('RGB'), 'original')
with open(f'{RES}/values/icon_colors.xml', 'w') as f:
    f.write('<?xml version="1.0" encoding="utf-8"?>\n<!-- T-740: background layer of the icons to choose from (docs/brand/make_launcher_icons.py) -->\n'
            '<resources>\n' + ''.join(colours) + '</resources>\n')
