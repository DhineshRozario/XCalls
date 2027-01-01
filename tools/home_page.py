#!/usr/bin/env python3
"""Makes the website: the home page, docs/site/index.html with the details filled in from the README, help.html and contact.html,
and the privacy, terms, security and licences pages, docs/site/page.html with the text of the files in the repository. Every page, and
the pictures page if it is there, gets the same bar at the top and the same links at the end: docs/site/bar.html and links.html.
The old addresses of the help and contact pages lead to their part of the home page.

  python tools/home_page.py FOLDER      writes FOLDER/index.html, what the pages share, and a folder for each other page

Needs the GitHub command line, signed in: GitHub turns the texts into HTML.
"""
import html, json, pathlib, re, shutil, subprocess, sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
FILES = "https://github.com/DhineshRozario/solace/blob/main/"
SITE = "https://dhineshrozario.github.io/solace/"
PAGES = {"store/PRIVACY.md": "privacy/", "store/TERMS.md": "terms/", "SECURITY.md": "security/", "THIRD_PARTY_NOTICES.md": "licences/", "LICENSE": "licences/#solace"}  # files with a page on the website


def to_html(text, home="./"):
    done = subprocess.run(["gh", "api", "markdown", "--input", "-"], input=json.dumps({"text": text, "mode": "markdown"}),
                          capture_output=True, text=True, encoding="utf-8", timeout=60)
    if done.returncode:
        sys.exit(done.stderr.strip())
    done = re.sub(r"</?markdown-accessiblity-table>| dir=\"auto\"| rel=\"[^\"]*\"", "", done.stdout)
    done = re.sub(r"<div class=\"markdown-heading\">(.*?)</div>", lambda m: re.sub(r"<a [^>]*class=\"anchor\".*?</a>", "", m[1], flags=re.S), done, flags=re.S)
    done = re.sub(r'href="(?!https?:|#|mailto:)', f'href="{FILES}', done).replace(f'href="{SITE}', f'href="{home}')
    for file, page in PAGES.items():
        done = done.replace(f'href="{FILES}{file}"', f'href="{home}{page}"')
    return done.replace("<table", '<div class="table"><table').replace("</table>", "</table></div>")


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
        "STEPS": to_html(part(r"^1\. .*?(?=\n\n)", section["How a call is decided"])).replace("<ol>", '<ol class="steps">'),
        "MATCHES": to_html(part(r"^8\. [^\n]*\n(.*)", section["How a call is decided"])),
        "PRIVACY": to_html(section["Privacy"]),
        "START": to_html(section["Get started"].replace(note, quote(note).join(["<blockquote>\n\n", "\n</blockquote>\n"]))),
        "PROJECT": to_html(section["Project"]),
        "HELP": topics((ROOT / "docs/site/help.html").read_text(encoding="utf-8")),
        "CONTACT": (ROOT / "docs/site/contact.html").read_text(encoding="utf-8"),
    }


def topics(text):
    """Each part of the help that starts with <h2 id="..."> becomes a topic to open."""
    text = text.replace("<h3", "<h4").replace("</h3>", "</h4>")
    found = re.findall(r'<h2 id="([^"]+)">(.*?)</h2>(.*?)(?=<h2 |\Z)', text, re.S)
    return "\n".join(f'<details id="{name}"><summary><h3>{title}</h3></summary><div class="in">{body.strip()}</div></details>' for name, title, body in found)


def moved(out, folder, page, names):
    """The app, the store page and emails link to help/ and contact/. names: parts that have another name now.
    A part that page, the home page, does not have opens the whole tab."""
    names = {name: name for name in re.findall(r'\bid="([^"]+)"', page)} | names
    (out / folder).mkdir(exist_ok=True)
    (out / folder / "index.html").write_text(f"""<!doctype html>
<html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><title>Solace: {folder}</title>
<link rel="canonical" href="{SITE}#{folder}">
<script>const names = {json.dumps(names)}, part = location.hash.slice(1); location.replace("../#" + (names[part] || "{folder}"))</script>
<noscript><meta http-equiv="refresh" content="0;url=../#{folder}"></noscript>
<p><a href="../#{folder}">Continue to Solace</a></p></html>
""", encoding="utf-8")


def shared(page, root, folder=""):
    """Fills in the bar and the links. root is the way to the home page, folder the page itself, which gets marked."""
    for mark, file in (("<!--BAR-->", "bar.html"), ("<!--LINKS-->", "links.html")):
        if page.count(mark) != 1:
            sys.exit(f"The page {folder or 'home'} needs one {mark}")
        links = (ROOT / "docs/site" / file).read_text(encoding="utf-8").replace("{root}", root)
        page = page.replace(mark, links.replace(f'href="../{folder}/"', 'href="./" aria-current="page"') if folder else links)
    return page


def other_pages(out):
    text = lambda file: (ROOT / file).read_text(encoding="utf-8")
    body = lambda file: '<div class="text">' + to_html(re.sub(r"^# .*\n", "", text(file)), "../") + "</div>"
    licence = f'<div class="text wide" id="solace"><h2>Licence of Solace</h2><pre>{html.escape(text("LICENSE"))}</pre></div>'
    for folder, title, about, content in (
        ("privacy", "Privacy policy", "What Solace saves, where it stays, and how to delete it.", body("store/PRIVACY.md")),
        ("terms", "Terms of service", "What you can expect from Solace, and what it cannot promise.", body("store/TERMS.md")),
        ("security", "Security", "How to report a security problem in Solace privately.", body("SECURITY.md")),
        ("licences", "Licences", "The licence of Solace, and of the libraries in it.", body("THIRD_PARTY_NOTICES.md") + licence),
    ):
        page = text("docs/site/page.html").replace("<!--TITLE-->", title).replace('content="<!--ABOUT-->"', f'content="{re.sub("<.*?>", "", about)}"')
        (out / folder).mkdir(exist_ok=True)
        page = page.replace("<!--ABOUT-->", about).replace("<!--CONTENT-->", content)
        (out / folder / "index.html").write_text(shared(page, "../", folder), encoding="utf-8")


if __name__ == "__main__":
    out = pathlib.Path(sys.argv[1])
    out.mkdir(parents=True, exist_ok=True)
    page = (ROOT / "docs/site/index.html").read_text(encoding="utf-8")
    for name, filled in parts().items():
        if page.count(f"<!--{name}-->") != 1:
            sys.exit(f"docs/site/index.html needs one <!--{name}-->")
        page = page.replace(f"<!--{name}-->", filled)
    page = page.replace('href="./help/#', 'href="#').replace('href="./help/"', 'href="#help"')
    (out / "index.html").write_text(shared(page, ""), encoding="utf-8")
    for file in ("icon.png", "site.css", "site.js", "tabs.js"):
        shutil.copy(ROOT / "docs/site" / file, out)
    pictures = out / "pictures/index.html"  # made by tools/test_pages.py, which also works without the website
    if pictures.exists():
        pictures.write_text(shared(pictures.read_text(encoding="utf-8"), "../", "pictures"), encoding="utf-8")
    other_pages(out)
    moved(out, "help", page, {"rules": "which-rule"})
    moved(out, "contact", page, {})
