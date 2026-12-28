"""Cuts the logo and launcher icon layers out of art/icon_source.png. Run from the project root."""
from PIL import Image, ImageChops, ImageDraw, ImageFilter

RES = "app/src/main/res"
src = Image.open("art/icon_source.png").convert("RGBA")

# Logo: everything enclosed by the navy outline. Work at 3x so the cut edge is smooth.
big = src.crop((110, 262, 418, 436)).convert("RGB")
big = big.resize((big.width * 3, big.height * 3), Image.LANCZOS)
r, _, b = big.split()
navy = ImageChops.subtract(b, r).point(lambda v: 255 if v > 18 else 0)
outside = Image.new("L", (big.width + 2, big.height + 2), 0)
outside.paste(navy, (1, 1))
ImageDraw.floodfill(outside, (0, 0), 128)
mask = outside.point(lambda v: 0 if v == 128 else 255).crop((1, 1, big.width + 1, big.height + 1))
mask = mask.filter(ImageFilter.MedianFilter(9)).filter(ImageFilter.MinFilter(5)).filter(ImageFilter.GaussianBlur(1.5))
logo = big.convert("RGBA")
logo.putalpha(mask)
logo.crop(mask.getbbox()).save(f"{RES}/drawable-nodpi/logo.webp", quality=92)

# Launcher icon: art inside the gold frame, feathered onto a matching gradient.
# 250 of 432 px keeps the whole logo inside a circular launcher mask.
art = src.crop((76, 76, 436, 436)).convert("RGB")
sky = Image.new("RGB", (1, 2))
sky.putpixel((0, 0), (255, 208, 24))
sky.putpixel((0, 1), (255, 160, 20))
sky.resize((432, 432), Image.BILINEAR).save(f"{RES}/mipmap-xxxhdpi/ic_launcher_background.webp", quality=90)
size = 250
fg = art.resize((size, size), Image.LANCZOS).convert("RGBA")
feather = Image.new("L", (size, size), 0)
ImageDraw.Draw(feather).rounded_rectangle((12, 12, size - 13, size - 13), 50, fill=255)
fg.putalpha(feather.filter(ImageFilter.GaussianBlur(6)))
canvas = Image.new("RGBA", (432, 432))
canvas.paste(fg, ((432 - size) // 2,) * 2)
canvas.save(f"{RES}/mipmap-xxxhdpi/ic_launcher_foreground.webp", quality=92)
