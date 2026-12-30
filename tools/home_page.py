#!/usr/bin/env python3
"""Makes the home page of the website: docs/site/index.html, with the details filled in from the README.

  python tools/home_page.py FOLDER      writes FOLDER/index.html and the icon

Needs the GitHub command line, signed in: GitHub turns the README into HTML.
"""
import json, pathlib, re, shutil, subprocess, sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
FILES = "https://github.com/DhineshRozario/solace/blob/main/"
SITE = "https://dhineshrozario.github.io/solace/"
# The README draws this as a chart, which only GitHub can show. Keep the same order.
STEPS = """<ol class="steps">
<li><b>Protection is off:</b> the call rings.</li>
<li><b>The number is hidden:</b> your choice for hidden numbers.</li>
<li><b>The number is on your exception list:</b> ring, silence or block, as the exception says.</li>
<li><b>A favourite or a contact group that always rings:</b> the call rings.</li>
<li><b>A saved contact, and rules do not apply to contacts:</b> the call rings.</li>
<li><b>A rule matches at this time:</b> block or silence, as the rule says.</li>
<li><b>Any other saved contact:</b> the call rings.</li>
<li><b>Everyone else:</b> your choice for unknown callers.</li></ol>
<p>The first step that applies decides. If anything goes wrong, the call rings.</p>"""


def to_html(text):
    done = subprocess.run(["gh", "api", "markdown", "--input", "-"], input=json.dumps({"text": text, "mode": "markdown"}),
                          capture_output=True, text=True, encoding="utf-8", timeout=60)
    if done.returncode:
        sys.exit(done.stderr.strip())
    html = re.sub(r"</?markdown-accessiblity-table>| dir=\"auto\"| rel=\"[^\"]*\"", "", done.stdout)
    html = re.sub(r"<div class=\"markdown-heading\">(.*?)</div>", lambda m: re.sub(r"<a [^>]*class=\"anchor\".*?</a>", "", m[1], flags=re.S), html, flags=re.S)
    html = re.sub(r'href="(?!https?:|#|mailto:)', f'href="{FILES}', html).replace(f'href="{SITE}', 'href="./')
    return html.replace("<table", '<div class="table"><table').replace("</table>", "</table></div>")


def part(pattern, text):
    """The one place in the README that matches. Stops if the README has changed, so that nothing gets lost unseen."""
    found = re.findall(pattern, text, re.S | re.M)
    if len(found) != 1:
        sys.exit(f"The README has changed. Adapt tools/home_page.py, which looks for: {pattern}")
    return found[0]


def parts():
    readme = (ROOT / "README.md").read_text(encoding="utf-8")
    known = ["Features", "How a call is decided", "Privacy", "Get started", "Project"]
    if re.findall(r"^## (.*)$", readme, re.M) != known:
        sys.exit("The README has other sections now. Give each one a place in docs/site/index.html.")
    section = dict(zip(known, re.split(r"^## .*$", readme, flags=re.M)[1:]))
    cards = re.findall(r"<td[^>]*>\s*<h3>\W*(.*?)</td>", section["Features"], re.S)  # without the small picture
    quote = lambda text: re.sub(r"^> ?(\[!\w+\])?", "", text, flags=re.M)
    note = part(r"^> \[!IMPORTANT\]\n(?:>[^\n]*\n)+", section["Get started"])
    return {
        "STATUS": '<div class="status">' + to_html(quote(part(r"^> \[!NOTE\]\n(?:>[^\n]*\n)+", readme))) + "</div>",
        "FEATURES": '<div class="features">' + to_html("\n".join(f"<div><h3>{c}</div>\n" for c in cards)) + "</div>",
        "WRITING": to_html(part(r"How to write rules</b></summary>\n<br>\n(.*?)</details>", section["Features"])),
        "STEPS": STEPS,
        "MATCHES": to_html(part(r"```mermaid.*?```\n(.*)", section["How a call is decided"])),
        "PRIVACY": to_html(section["Privacy"]),
        "START": to_html(section["Get started"].replace(note, quote(note).join(["<blockquote>\n\n", "\n</blockquote>\n"]))),
        "PROJECT": to_html(section["Project"]),
    }


if __name__ == "__main__":
    out = pathlib.Path(sys.argv[1])
    out.mkdir(parents=True, exist_ok=True)
    page = (ROOT / "docs/site/index.html").read_text(encoding="utf-8")
    for name, html in parts().items():
        if page.count(f"<!--{name}-->") != 1:
            sys.exit(f"docs/site/index.html needs one <!--{name}-->")
        page = page.replace(f"<!--{name}-->", html)
    (out / "index.html").write_text(page, encoding="utf-8")
    shutil.copy(ROOT / "docs/site/icon.png", out)
