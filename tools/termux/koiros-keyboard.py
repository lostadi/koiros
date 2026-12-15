#!/data/data/com.termux/files/usr/bin/python3
# Koiros: a dark keyboard glowing with the wallpaper's colours. GPL-3.0-or-later; see LICENSE.
#
#   koiros-keyboard.py RRGGBB [RRGGBB RRGGBB] OUT.zip
#
# Writes a Gboard image-theme package in the wallpaper's colours: a near-black
# background glowing faintly with the pond's three main colours, seen through an
# old LCD screen's lattice of square dots. Each time the
# pond's colours glide, it is drawn again. The style sheet and metadata are the
# ones Gboard itself writes for an image theme (tools/termux/gboard/). Gboard
# reads only the pictures from a custom image theme: rules or colour variables
# added to its style sheet (key fill, label colour, even its own overlay
# transparency) are ignored, so the labels stay Gboard's white.
import colorsys
import io
import math
import pathlib
import sys
import zipfile

from PIL import Image

HERE = pathlib.Path(__file__).resolve().parent
TEMPLATE = HERE / "gboard"
SPAN = 70  # degrees of hue across the keyboard, centred on the pond's colour


def neon(hue, value):
    """The lattice's neon at this hue: full saturation, eased only near red."""
    near_red = max(0.0, math.cos(math.radians(hue)))
    saturation = 1 - .3 * near_red ** 8
    r, g, b = colorsys.hsv_to_rgb((hue % 360) / 360, saturation, value)
    return int(r * 255 + .5), int(g * 255 + .5), int(b * 255 + .5)


def gradient(width, height, hues):
    """Near black, glowing faintly with the pond's three colours, as the wallpaper
    is lit by its dots: the main colour from the left, the second from the
    right, the third from the bottom, darkest where they fade."""
    small_w, small_h = 96, 64
    image = Image.new("RGB", (small_w, small_h))
    pixels = image.load()
    glows = [neon(h, 1) for h in hues]
    for y in range(small_h):
        v = y / (small_h - 1)
        for x in range(small_w):
            u = x / (small_w - 1)
            weights = ((1 - u) ** 2 * (1 - .5 * v), u ** 2 * (1 - .5 * v), v ** 2 * .8)
            pixels[x, y] = tuple(int(min(255, .16 * sum(w * g[k] for w, g in zip(weights, glows))) + .5) for k in range(3))
    # Drawn small and enlarged smoothly: no banding, and fast on a phone.
    return image.resize((width, height), Image.BICUBIC)


PITCH = 5  # screen-lattice pitch in theme pixels: a lit dot of PITCH-1, a one-pixel gap


def lattice(image):
    """The old LCD screen: the glow seen through a matrix of square dots. Each
    dot shows the glow lifted toward the lattice's brightness; the one-pixel
    gaps between dots stay near black, and every other row of dots is a touch
    dimmer, like a scanned tube."""
    from PIL import ImageChops
    w, h = image.size
    tile = Image.new("L", (PITCH, PITCH * 2), 34)
    for y in range(PITCH * 2):
        for x in range(PITCH):
            if x < PITCH - 1 and y % PITCH < PITCH - 1:
                tile.putpixel((x, y), 255 if y < PITCH else 214)
    mask = Image.new("L", (w, h))
    for y in range(0, h, PITCH * 2):
        for x in range(0, w, PITCH):
            mask.paste(tile, (x, y))
    lit = image.point(lambda v: min(255, int(v * 2.1 + 10)))
    return ImageChops.multiply(lit, Image.merge("RGB", (mask, mask, mask)))


def jpeg(image):
    out = io.BytesIO()
    image.save(out, "JPEG", quality=92)
    return out.getvalue()


def main(argv):
    colours, out = argv[1:-1], argv[-1:]
    if not 1 <= len(colours) <= 3 or not out or any(len(c) != 6 for c in colours):
        raise SystemExit("usage: koiros-keyboard.py RRGGBB [RRGGBB RRGGBB] OUT.zip")
    hues = []
    for c in colours:
        r, g, b = (int(c[i:i + 2], 16) / 255 for i in (0, 2, 4))
        hues.append(colorsys.rgb_to_hsv(r, g, b)[0] * 360)
    while len(hues) < 3:  # fewer colours: a triad around the main one, as the theme does
        hues.append(hues[0] + (120 if len(hues) == 1 else -120))
    out = pathlib.Path(out[0])
    tmp = out.with_suffix(".tmp")
    with zipfile.ZipFile(tmp, "w", zipfile.ZIP_STORED) as package:
        package.writestr("background", jpeg(lattice(gradient(728, 476, hues))))
        package.writestr("original_cropping", jpeg(lattice(gradient(910, 512, hues))))
        package.writestr("thumbnail", jpeg(lattice(gradient(384, 233, hues))))
        package.write(TEMPLATE / "metadata.binarypb", "metadata.binarypb")
        package.write(TEMPLATE / "style_sheet.binarypb", "style_sheet.binarypb")
    tmp.replace(out)


if __name__ == "__main__":
    main(sys.argv)
