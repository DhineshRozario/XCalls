#!/usr/bin/env python3
"""Makes the home page of the website from docs/site/index.html and the README, so that both always say the same.

  python tools/home_page.py FOLDER      writes FOLDER/index.html and the icon

Needs the GitHub command line, signed in: GitHub turns the README into HTML.
"""
import json, pathlib, re, shutil, subprocess, sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
FILES = "https://github.com/DhineshRozario/solace/blob/main/"
# The README draws this as a chart, which only GitHub can show. Keep the same order.
STEPS = """<p>The first step that applies decides. If anything goes wrong, the call rings.</p><ol class=steps>
<li><b>Protection is off:</b> the call rings.</li>
<li><b>The number is hidden:</b> your choice for hidden numbers.</li>
<li><b>The number is on your exception list:</b> ring, silence or block, as the exception says.</li>
<li><b>A favourite or a contact group that always rings:</b> the call rings.</li>
<li><b>A saved contact, and rules do not apply to contacts:</b> the call rings.</li>
<li><b>A rule matches at this time:</b> block or silence, as the rule says.</li>
<li><b>Any other saved contact:</b> the call rings.</li>
<li><b>Everyone else:</b> your choice for unknown callers.</li></ol>"""
GALLERY = "".join(f'<figure><a href="pictures/"><img loading=lazy src="latest/android-14/{name}.png" alt="{title}"></a><figcaption>{title}</figcaption></figure>' for name, title in (
    ("form-range", "Block a range"), ("country-at-night", "Block a country at night"), ("exceptions", "Exceptions always ring"), ("activity", "See what was stopped")))


def readme():
    text = (ROOT / "README.md").read_text(encoding="utf-8")
    text = text[text.index("\n## Features"):]
    chart = re.compile(r"The first step that applies decides\..*?```mermaid.*?```\n", re.S)
    if len(chart.findall(text)) != 1:
        sys.exit("The part 'How a call is decided' of the README has changed. Adapt tools/home_page.py.")
    text = chart.sub("STEPS-HERE\n", text)
    done = subprocess.run(["gh", "api", "markdown", "--input", "-"], input=json.dumps({"text": text, "mode": "markdown"}),
                          capture_output=True, text=True, encoding="utf-8", timeout=60)
    if done.returncode:
        sys.exit(done.stderr.strip())
    return done.stdout


def page():
    body = readme()
    body = re.sub(r"</?markdown-accessiblity-table>| dir=\"auto\"| rel=\"[^\"]*\"", "", body)
    body = re.sub(r"<div class=\"markdown-heading\">(.*?)</div>", lambda m: re.sub(r"<a [^>]*class=\"anchor\".*?</a>", "", m[1], flags=re.S), body, flags=re.S)
    body = re.sub(r"\[!(NOTE|IMPORTANT|TIP|WARNING|CAUTION)\]\s*(<br>)?", "", body)  # only GitHub draws these labels
    cards = re.findall(r"<td[^>]*>\s*(<h3.*?)</td>", body, re.S)  # the table of features becomes cards
    end = body.index("</table>", body.index(cards[-1])) + len("</table>")
    body = '<h2>Features</h2><div class=features>' + "".join(f"<div>{c}</div>" for c in cards) + "</div>" + body[end:]
    body = re.sub(r"<p[^>]*>STEPS-HERE</p>", lambda _: STEPS, body)
    body = re.sub(r"<h2[^>]*>(.*?)</h2>", lambda m: f'<h2 id="{re.sub("[^a-z]+", "-", m[1].lower()).strip("-")}">{m[1]}</h2>', body)
    body = re.sub(r'href="(?!https?:|#|mailto:)', f'href="{FILES}', body)
    body = body.replace('href="https://dhineshrozario.github.io/solace/', 'href="./')
    return body.replace('<h2 id="how-a-call', f'<h2 id="pictures">In pictures</h2><div class=gallery>{GALLERY}</div><p><a class="button light" href="pictures/">All pictures</a></p><h2 id="how-a-call', 1)


if __name__ == "__main__":
    out = pathlib.Path(sys.argv[1])
    out.mkdir(parents=True, exist_ok=True)
    template = (ROOT / "docs/site/index.html").read_text(encoding="utf-8")
    (out / "index.html").write_text(template.replace("<!--README-->", page()), encoding="utf-8")
    shutil.copy(ROOT / "docs/site/icon.png", out)
