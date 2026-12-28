"""Trims and softens the ElevenLabs takes, puts the picked ones in the app, and makes a page to listen to all of them.

Needs numpy and ffmpeg. Run: python art/sounds/prepare_sounds.py
"""
import base64
import pathlib
import subprocess
import wave

import numpy as np

HERE = pathlib.Path(__file__).parent
RAW = HERE.parents[1] / "app/src/main/res/raw"
SR = 48000

# Name of the takes, title, loudness, highest frequency kept, and the takes the app uses.
GROUPS = [
    ("splash_jingle", "Splash: warm jingle", 0.13, 12000, {2: "splash"}),
    ("splash_bounce", "Splash: bouncy", 0.13, 12000, {}),
    ("save", "Saved", 0.12, 12000, {2: "save"}),
    ("badge", "New badge", 0.13, 12000, {2: "badge"}),
    ("cut", "Photo cut out", 0.11, 12000, {2: "cut"}),
    ("drop", "Text, emoji or sticker added", 0.09, 12000, {3: "drop"}),
    ("delete", "Delete", 0.06, 6000, {2: "delete"}),
    ("buddy", "Tap Buddy", 0.10, 6000, {4: "buddy_a", 3: "buddy_b", 1: "buddy_c"}),
]


def read(file):
    with wave.open(str(file), "rb") as w:
        assert (w.getframerate(), w.getsampwidth()) == (SR, 2), file
        data = np.frombuffer(w.readframes(w.getnframes()), "<i2").astype(float) / 32768
        return data.reshape(-1, w.getnchannels()).mean(1)


def loudest(x):
    """Loudness of the loudest 50 ms."""
    n = SR // 20
    return np.sqrt(np.convolve(x ** 2, np.ones(n) / n, "same").max())


def soften(x, loud, high):
    f = np.fft.rfftfreq(len(x), 1 / SR)
    keep = 1 / np.sqrt(1 + (f / high) ** 4) * (1 - 1 / (1 + (f / 60) ** 4))  # no hiss above, no rumble below
    x = np.fft.irfft(np.fft.rfft(x) * keep, len(x))
    heard = np.flatnonzero(np.abs(x) > np.abs(x).max() * 0.015)
    x = x[max(0, heard[0] - SR // 200):heard[-1] + SR // 50]
    start, end = SR // 400, min(len(x) // 3, SR // 12)
    x[:start] *= np.linspace(0, 1, start)
    x[-end:] *= np.linspace(1, 0, end)
    return x * min(loud / loudest(x), 0.4 / np.abs(x).max())


def write(file, x):
    with wave.open(str(file), "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes((x * 32767).astype("<i2").tobytes())


def main():
    page = ""
    temp = HERE / "temp.wav"
    for name, title, loud, high, picked in GROUPS:
        cards = ""
        for take in range(1, 5):
            x = soften(read(HERE / f"elevenlabs/{name}_{take}.wav"), loud, high)
            write(temp, x)
            ogg = HERE / "temp.ogg"
            subprocess.run(["ffmpeg", "-y", "-v", "error", "-i", temp, "-c:a", "libvorbis", "-q:a", "5", ogg], check=True)
            data = ogg.read_bytes()
            if take in picked:
                (RAW / f"sound_{picked[take]}.ogg").write_bytes(data)
                print(f"{picked[take]:8} {name}_{take} {len(x) / SR:.2f}s peak {np.abs(x).max():.2f} {len(data) // 1024} KB")
            ogg.unlink()
            cards += (f'<button class="{"in" if take in picked else ""}" onclick="play(this)"><b>{take}</b>{"In app now" if take in picked else ""}'
                      f'<audio src="data:audio/ogg;base64,{base64.b64encode(data).decode()}"></audio></button>')
        page += f"<h2>{title}</h2><div>{cards}</div>"
    temp.unlink()
    (HERE / "listen.html").write_text(f"""<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width">
<title>Fun Buddy sounds</title><style>
body{{margin:0;padding:24px 18px;background:#FFF4DC;color:#0B1B4D;font-family:"Baloo Da 2","Trebuchet MS",sans-serif}}
main{{max-width:640px;margin:auto}}h1{{margin:0;font-size:28px}}h2{{font-size:18px;margin:20px 0 8px}}p{{margin:4px 0}}
div{{display:grid;grid-template-columns:repeat(4,1fr);gap:10px}}
button{{border:3px solid transparent;border-radius:18px;padding:10px 4px;min-height:72px;background:#fff;color:inherit;font:inherit;font-size:13px;cursor:pointer}}
.in{{border-color:#0B8F3A}}button:active{{transform:scale(.95)}}button:focus-visible{{outline:4px solid #7A35F0}}b{{display:block;font-size:22px}}</style>
<main><h1>Fun Buddy sounds</h1><p>Tap a number to hear it. Green edge is in the app now.</p>{page}</main>
<script>function play(b){{document.querySelectorAll("audio").forEach(a=>a.pause());const a=b.querySelector("audio");a.currentTime=0;a.play()}}</script></html>""", encoding="utf-8")


main()
