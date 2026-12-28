"""Draws the 18 Bangla page titles in the look of the logo. Needs Chrome, which joins Bangla letters right. Run: python art/bangla/make_titles.py"""
import math
import pathlib
import re
import subprocess
import tempfile

from PIL import Image

HERE = pathlib.Path(__file__).parent
APP = HERE.parents[1] / "app/src/main"
CHROME = "C:/Program Files/Google/Chrome/Application/chrome.exe"
OUT = APP / "res/drawable-bn-xxxhdpi"

# Letter size in pixels, and the widest the title may be: both follow the English pictures.
TAB, ONE_WORD, TOOL = (180, 790), (125, 560), (108, 724)
SIZES = {"title_memes": TAB, "title_gifs": TAB, "title_my_stickers": (123, 790), "title_sticker_keyboard": (160, 851),
         "title_profile": ONE_WORD, "title_settings": ONE_WORD, "title_storage": ONE_WORD}

words = dict(line.split(" = ", 1) for line in (HERE / "words.txt").read_text(encoding="utf8").splitlines() if " = " in line)
titles = re.findall(r"\(R\.string\.(\w+), R\.drawable\.(title_\w+)\)", (APP / "java/com/funbuddy/app/ui/PageTitle.kt").read_text(encoding="utf8"))

outline = ",".join(f"{r * math.cos(a * math.pi / n):.1f}px {r * math.sin(a * math.pi / n):.1f}px #0b1b4d"
                   for r, n in ((32, 24), (20, 12), (9, 6)) for a in range(2 * n))


ROW = 800  # every title gets a strip this high in one screenshot


def block(row, text, two_lines):
    first, *rest = text.split(" ")
    second = [" ".join(rest)] if rest else []
    lines = [[first], second] if two_lines else [[first] + second]
    # Whole words, not single letters as in English: the line on top of Bangla letters must stay in one piece.
    body = "".join("<div>" + "<i></i>".join(f'<span class="k{min(1, n + m)}">{w}</span>' for m, w in enumerate(line)) + "</div>"
                   for n, line in enumerate(lines))
    return "".join(f'<section class="{layer}" style="top:{row * ROW + 100}px">{body}</section>' for layer in "edf")


style = f"""<meta charset=utf8><style>@font-face{{font-family:B;src:url({(APP / 'res/font/baloo_da_2.ttf').as_uri()});font-weight:400 800}}body{{margin:0}}
section{{position:absolute;left:0;right:0;text-align:center;font:800 200px/1.02 B;white-space:nowrap}}
span{{display:inline-block;line-height:1.6;margin:-.29em 0;padding:0 .04em}}.k0{{transform:rotate(-1.5deg)}}.k1{{transform:rotate(1deg)}}i{{display:inline-block;width:.2em}}
.e span{{color:#0b1b4d;text-shadow:{outline}}}.d{{margin-top:9px}}.d .k0{{color:#8fb4ee}}.d .k1{{color:#e8590c}}.f span{{-webkit-background-clip:text;color:transparent}}
.f .k0{{background-image:linear-gradient(#fff 45%,#cfe2ff)}}.f .k1{{background-image:linear-gradient(#ffe52b 25%,#ff9d0a 85%)}}</style>"""

OUT.mkdir(exist_ok=True)
with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as temp:
    source, shot = pathlib.Path(temp, "titles.html"), pathlib.Path(temp, "titles.png")
    source.write_text(style + "".join(block(n, words[key], name == "title_sticker_keyboard") for n, (key, name) in enumerate(titles)), encoding="utf8")
    subprocess.run([CHROME, "--headless=new", f"--user-data-dir={pathlib.Path(temp, 'chrome')}", "--hide-scrollbars", "--allow-file-access-from-files",
                    "--virtual-time-budget=3000", "--default-background-color=00000000", f"--window-size=2200,{ROW * len(titles)}",
                    f"--screenshot={shot}", source.as_uri()], capture_output=True, check=True)
    sheet = Image.open(shot).convert("RGBA")
for n, (_, name) in enumerate(titles):
    size, widest = SIZES.get(name, TOOL)
    image = sheet.crop((0, n * ROW, sheet.width, (n + 1) * ROW))
    image = image.crop(image.getbbox())
    scale = min(size / 200, widest / image.width)
    image.resize((round(image.width * scale), round(image.height * scale)), Image.LANCZOS).save(OUT / f"{name}.webp", quality=92, method=6)
print(len(titles), "titles drawn")
