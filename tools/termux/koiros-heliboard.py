#!/data/data/com.termux/files/usr/bin/python3
# Koiros: HeliBoard in the lattice's colours. GPL-3.0-or-later; see LICENSE.
#
#   koiros-heliboard.py RRGGBB [RRGGBB RRGGBB] IN.xml OUT.xml
#
# Gboard reads only the picture from a custom theme, so its letters stay white.
# HeliBoard has a "User-Defined" colour scheme with its own letter, key,
# background, hint and accent colours. This rewrites that scheme in HeliBoard's
# preferences file: letters in the pond's main neon, hints and symbols in its
# second, the accent (Enter key, popups) in its third, on near-black keys
# tinted by the same three colours, the way the lattice glows on a dark pond.
# Both the day and night schemes are pointed at it. Every other preference is
# kept as it was.
import colorsys
import json
import math
import sys
import xml.etree.ElementTree as ET

SCHEME = "User-Defined"


def neon(hue, value=1.0):
    """The lattice's neon at this hue: full saturation, eased only near red."""
    near_red = max(0.0, math.cos(math.radians(hue)))
    saturation = 1 - .3 * near_red ** 8
    r, g, b = colorsys.hsv_to_rgb((hue % 360) / 360, saturation, value)
    return tuple(int(c * 255 + .5) for c in (r, g, b))


def letter(hue):
    """The neon for letters, lifted toward white for the dark hues (blue,
    violet) so it reads on near-black."""
    lift = .35 * max(0.0, math.cos(math.radians(hue - 240))) ** 2
    return tuple(int(c + (255 - c) * lift + .5) for c in neon(hue))


def dark(hue, value):
    r, g, b = colorsys.hsv_to_rgb((hue % 360) / 360, .45, value)
    return tuple(int(c * 255 + .5) for c in (r, g, b))


def argb(rgb):
    """An opaque colour as Android's signed 32-bit int."""
    r, g, b = rgb
    n = 0xFF000000 | r << 16 | g << 8 | b
    return n - (1 << 32)


def hue_of(text):
    r, g, b = (int(text[i:i + 2], 16) / 255 for i in (0, 2, 4))
    return colorsys.rgb_to_hsv(r, g, b)[0] * 360


def colours(hues):
    main, second, third = hues
    return {
        "background": dark(main, .055),
        "keys": dark(main, .13),
        "functional_keys": dark(second, .10),
        "spacebar": dark(third, .11),
        "text": letter(main),
        "hint_text": letter(second),
        "accent": neon(third),
    }


def setting(root, kind, name, value):
    for node in root:
        if node.get("name") == name:
            root.remove(node)
    node = ET.SubElement(root, kind, name=name)
    node.text = value


def main(argv):
    if len(argv) < 4 or len(argv) > 6:
        raise SystemExit("usage: koiros-heliboard.py RRGGBB [RRGGBB RRGGBB] IN.xml OUT.xml")
    given, source, target = argv[1:-2], argv[-2], argv[-1]
    if any(len(c) != 6 for c in given):
        raise SystemExit("not a colour: " + " ".join(given))
    hues = [hue_of(c) for c in given]
    while len(hues) < 3:  # fewer colours: a triad around the main one, as the theme does
        hues.append(hues[0] + (120 if len(hues) == 1 else -120))
    tree = ET.parse(source)
    root = tree.getroot()
    scheme = [{"name": name, "auto": False, "color": argb(rgb)} for name, rgb in colours(hues).items()]
    setting(root, "string", "user_colors_" + SCHEME, json.dumps(scheme, separators=(",", ":")))
    setting(root, "string", "theme_colors", SCHEME)
    setting(root, "string", "theme_colors_night", SCHEME)
    ET.indent(tree, "    ")
    tree.write(target, encoding="utf-8", xml_declaration=True)


if __name__ == "__main__":
    main(sys.argv)
