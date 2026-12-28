"""Cuts a green-screen sheet into transparent 512x512 stickers. Run from the project root.

python tools/cut_sticker_sheet.py art/gemini/stickers_01.jpeg 4 3 name1 name2 ...   ("-" skips a cell)
"""
import sys
from PIL import Image, ImageChops, ImageDraw, ImageFilter

sheet = Image.open(sys.argv[1]).convert("RGB")
cols, rows, names = int(sys.argv[2]), int(sys.argv[3]), sys.argv[4:]
assert len(names) == cols * rows, "one name per cell"

r, g, b = sheet.split()
excess = ImageChops.subtract(g, ImageChops.lighter(r, b))
# Flood from outside, so green inside a sticker (a leaf, say) survives.
framed = Image.new("L", (sheet.width + 2, sheet.height + 2), 255)
framed.paste(excess.point(lambda v: 255 if v > 60 else 0), (1, 1))
ImageDraw.floodfill(framed, (0, 0), 128)
solid = framed.point(lambda v: 0 if v == 128 else 255).crop((1, 1, sheet.width + 1, sheet.height + 1))
# Pure screen green trapped in a gap, such as behind a tail, goes too.
trapped = excess.point(lambda v: 255 if v > 150 else 0).filter(ImageFilter.MaxFilter(5))
solid = ImageChops.subtract(solid, trapped).filter(ImageFilter.MedianFilter(5)).filter(ImageFilter.MinFilter(5))

# Stickers may cross grid lines, so each separate shape goes whole to the cell holding its middle.
cells = [Image.new("L", sheet.size) for _ in names]
while solid.getbbox():
    left, top, _, _ = solid.getbbox()
    row = solid.crop((0, top, sheet.width, top + 1)).getbbox()
    ImageDraw.floodfill(solid, (row[0], top), 100)
    shape = solid.point(lambda v: 255 if v == 100 else 0)
    x0, y0, x1, y1 = shape.getbbox()
    cell = (y0 + y1) * rows // (2 * sheet.height) * cols + (x0 + x1) * cols // (2 * sheet.width)
    if (x1 - x0) * (y1 - y0) > 60:
        cells[cell].paste(255, mask=shape)
    solid.paste(0, mask=shape)

for name, mask in zip(names, cells):
    if name == "-":
        continue
    box = mask.getbbox()
    art = sheet.copy()
    art.putalpha(mask.filter(ImageFilter.GaussianBlur(1)))
    art = art.crop(box)
    scale = 496 / max(art.size)
    art = art.resize((round(art.width * scale), round(art.height * scale)), Image.LANCZOS)
    out = Image.new("RGBA", (512, 512))
    out.paste(art, ((512 - art.width) // 2, (512 - art.height) // 2))
    out.save(f"app/src/main/res/drawable-nodpi/sticker_{name}.webp", quality=88)
