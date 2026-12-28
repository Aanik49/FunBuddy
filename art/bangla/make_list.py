"""Makes the app's Bangla texts from words.txt, and a page to read and fix them. Run: python art/bangla/make_list.py"""
import html
import pathlib
import re
import sys

HERE = pathlib.Path(__file__).parent
APP = HERE.parents[1] / "app/src/main"
BANGLA = re.compile("[\u0980-\u09ff]")
HOLE = re.compile(r"%(?:\d\$)?[ds]")

xml = (APP / "res/values/strings.xml").read_text(encoding="utf8")
english = {k: html.unescape(v).replace("\\'", "'") for k, v in re.findall(r'<string name="([^"]+)"[^>]*>(.*?)</string>', xml, re.S)}
english |= {k: html.unescape(v) for k, v in re.findall(r'<plurals name="([^"]+)">.*?quantity="other">(.*?)</item>', xml, re.S)}
titles = set(re.findall(r"\(R\.string\.(\w+), R\.drawable\.title_", (APP / "java/com/funbuddy/app/ui/PageTitle.kt").read_text(encoding="utf8")))

groups, words = [], {}
for line in (HERE / "words.txt").read_text(encoding="utf8").splitlines():
    if line.startswith("# "):
        groups.append((line[2:], []))
    elif line:
        key, text = line.split(" = ", 1)
        assert key not in words, f"twice: {key}"
        words[key] = text
        groups[-1][1].append(key)

problems = [f"not in the app: {k}" for k in words if k not in english]
problems += [f"other holes: {k}" for k in words if k in english and sorted(HOLE.findall(words[k])) != sorted(HOLE.findall(english[k]))]
same = [k for k in english if k not in words]  # the app name and what stickers, memes and GIFs say
print(len(words), "texts,", len(titles), "titles,", len(same), "stay as they are")
print("without Bangla letters there:", [k for k in same if not BANGLA.search(english[k])])
if problems:
    sys.exit("\n".join(problems))

PLURALS = set(re.findall(r'<plurals name="([^"]+)"', xml))
texts = ""
for name, keys in groups:
    texts += f"\n    <!-- {name} -->\n"
    for k in keys:
        text = html.escape(words[k], quote=False).replace("'", "\\'")
        texts += (f'    <plurals name="{k}">\n        <item quantity="one">{text}</item>\n        <item quantity="other">{text}</item>\n    </plurals>\n'
                  if k in PLURALS else f'    <string name="{k}">{text}</string>\n')
(APP / "res/values-bn").mkdir(exist_ok=True)
(APP / "res/values-bn/strings.xml").write_text(
    f'<?xml version="1.0" encoding="utf-8"?>\n<!-- Made from art/bangla/words.txt by make_list.py. Change it there. -->\n<resources>{texts}</resources>\n', encoding="utf8")

rows = ""
for name, keys in groups:
    rows += f"<h2>{html.escape(name)}</h2>"
    for k in keys:
        tag = "<i>title picture</i>" if k in titles else ""
        rows += (f'<label><span>{html.escape(english[k])}{tag}</span>'
                 f'<textarea rows="1" data-key="{k}" data-old="{html.escape(words[k])}">{html.escape(words[k])}</textarea></label>')
(HERE / "words.html").write_text("""<!doctype html><html lang="bn"><meta charset="utf-8"><meta name="viewport" content="width=device-width">
<title>Fun Buddy in Bangla</title><style>
@font-face{font-family:B;src:url(../../app/src/main/res/font/baloo_da_2.ttf);font-weight:400 800}
body{margin:0;padding:24px 18px 110px;background:#FFF4DC;color:#0B1B4D;font:17px/1.4 B,"Nirmala UI",sans-serif}
main{max-width:860px;margin:auto}h1{margin:0;font-size:30px}p{margin:4px 0 8px}h2{margin:28px 0 8px;font-size:21px}
label{display:grid;grid-template-columns:1fr 1fr;gap:12px;align-items:center;background:#fff;padding:8px 14px;border-bottom:1px solid #FFF4DC}
i{display:inline-block;margin-left:8px;padding:0 8px;border-radius:9px;background:#FFCB12;font-size:12px;font-style:normal}
textarea{width:100%;box-sizing:border-box;border:2px solid #EADFC6;border-radius:12px;padding:6px 10px;font:600 18px/1.45 B,"Nirmala UI",sans-serif;color:inherit;resize:none;field-sizing:content}
textarea:focus{outline:3px solid #FF7A12;border-color:transparent}.new{border-color:#0B8F3A;background:#E9FBEF}
footer{position:fixed;inset:auto 0 0;background:#0B1B4D;color:#fff;padding:12px 18px;display:flex;gap:14px;align-items:center;justify-content:center}
button{border:0;border-radius:20px;padding:9px 20px;background:#FF7A12;color:#0B1B4D;font:700 17px B,sans-serif;cursor:pointer}
dialog{width:min(640px,90vw);border:0;border-radius:20px;padding:20px}dialog textarea{height:260px;resize:vertical}
@media(max-width:560px){label{grid-template-columns:1fr;gap:4px}}</style>
<main><h1>Fun Buddy in Bangla</h1><p>Change any Bangla text that sounds wrong. Then press the button below and paste the result in our chat.</p>
<p>Keep marks like %d, %1$d and %s. The app puts a number or a name there.</p>""" + rows + """</main>
<footer><span id="count">No changes yet</span><button onclick="show()">Copy my changes</button></footer>
<dialog id="box"><p>Copy this text and paste it in our chat.</p><textarea id="out" readonly></textarea><button onclick="box.close()">Close</button></dialog>
<script>
const all=[...document.querySelectorAll("[data-key]")];
const changed=()=>all.filter(t=>t.value.trim()!==t.dataset.old);
const look=()=>{all.forEach(t=>t.classList.toggle("new",t.value.trim()!==t.dataset.old));const n=changed().length;count.textContent=n?n+(n>1?" changes":" change"):"No changes yet"};
let kept={};try{kept=JSON.parse(localStorage.bangla||"{}")}catch{}
all.forEach(t=>{if(kept[t.dataset.key])t.value=kept[t.dataset.key]});look();
addEventListener("input",()=>{look();try{localStorage.bangla=JSON.stringify(Object.fromEntries(changed().map(t=>[t.dataset.key,t.value.trim()])))}catch{}});
function show(){out.value=changed().map(t=>t.dataset.key+" = "+t.value.trim()).join("\\n")||"No changes";box.showModal();out.select();navigator.clipboard?.writeText(out.value).catch(()=>{})}
</script></html>""", encoding="utf8")
