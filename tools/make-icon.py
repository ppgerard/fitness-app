#!/usr/bin/env python3
"""Makes the icon of the app from tools/logo.jpg. Needs Pillow. Run it again after a change of the picture."""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src/res/mipmap-xxxhdpi"
# The square of the picture that the phone shows, before it cuts the corners to its own shape.
CENTER, SIDE = (512, 480), 960
BACKGROUND = (0x0E, 0x11, 0x18)  # icon_background in src/res/values/colors.xml
CORNER = 212

logo = Image.open(ROOT / "tools/logo.jpg").convert("RGB")
inside = Image.new("L", logo.size, 0)
ImageDraw.Draw(inside).rounded_rectangle((3, 3, logo.width - 4, logo.height - 4), CORNER, fill=255)
logo = Image.composite(logo, Image.new("RGB", logo.size, BACKGROUND), inside)  # the white corners

# An icon layer is 108 units wide, of which 72 are shown.
layer = SIDE * 108 // 72
icon = Image.new("RGB", (layer, layer), BACKGROUND)
icon.paste(logo, (layer // 2 - CENTER[0], layer // 2 - CENTER[1]))
icon = icon.resize((432, 432), Image.LANCZOS)
OUT.mkdir(exist_ok=True)
icon.save(OUT / "ic_launcher_foreground.webp", quality=95, method=6)

# For the phones that colour all icons alike: the light parts are drawn, the black ones are not.
drawn = icon.convert("L").point(lambda v: max(0, min(255, (v - 30) * 255 // 130)))
mono = Image.new("RGBA", icon.size, (255, 255, 255, 0))
mono.putalpha(drawn)
mono.save(OUT / "ic_launcher_monochrome.webp", lossless=True, method=6)
