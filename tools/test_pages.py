#!/usr/bin/env python3
"""Downloads test pictures from GitHub runs and makes one page of them. Nothing goes into the repository.

  python tools/test_pages.py FOLDER --main 5     the newest passed runs of main, as published on GitHub Pages
  python tools/test_pages.py FOLDER --pr 20 21   the newest run of these pull requests, with the app, to look at locally
  python tools/test_pages.py FOLDER              only writes the page again

Needs the GitHub command line, signed in. One folder per job: <pull request>_<run>_<job>. Existing ones are kept.
"""
import argparse, concurrent.futures, html, itertools, json, pathlib, re, shutil, subprocess, tempfile

REPO = "DhineshRozario/XCalls"
WEB = f"https://github.com/{REPO}"
PUBLIC = ("pictures", "rules")  # groups with example numbers only; older runs have other groups
ANDROID = {"29": "10", "34": "14"}  # Android's own number for each version
JOBS = ("rules", "pictures", "settings", "screens", "update", "build", "apks")  # the order on the page
PARTS = {  # of the tests, in the same order as tools/ci_tests.sh runs them; pictures are named <part>-<number>-<name>.png
    "rules": "Each type of rule, then calls to test it", "exceptions": "Exceptions: callers who always ring",
    "photos": "Every screen of the app", "store": "Pictures for the README and Google Play", "groups": "Contact groups",
    "settings": "Settings", "access": "Permissions taken away and given back", "alerts": "Notifications",
    "upgrade": "Update from r1.0", "first-region": "First choice of a region",
}

DETAILS = {  # what to look at in each picture
    "first-launch": "First start: protection is off, and Solace asks for your region",
    "protection-turned-on": "Protection was just turned on. There are no rules yet, and Solace still asks for your region",
    "rules-before-the-test": "Four sample rules: two numbers, a range and a pattern",
    "form-number": "New rule for one phone number",
    "form-range": "New rule for a range, from a first to a last number",
    "form-starts-with": "New rule for numbers that start with 0333",
    "form-country": "New rule for a whole country",
    "form-pattern": "New rule with a pattern",
    "all-types": "The list with one rule of each type",
    "calls-of-all-types": "Activity after a test call for each type of rule",
    "new-exception": "New exception, still empty",
    "choose-contact": "Android's own list to choose one contact",
    "chosen-contact": "The chosen contact is filled in and will always ring",
    "exceptions": "Exceptions tab with that contact",
    "rule-list": "Protection is on, with seven sample rules. One of them is turned off",
    "other-callers": "End of the Rules tab: what happens to unknown and hidden callers",
    "unknown-callers": "Choosing Silence for unknown callers, with a warning",
    "activity": "Activity with one blocked call",
    "settings": "Settings, upper part: calls and history",
    "test": "Testing a number, before typing one",
    "settings-end": "Settings, lower part: permissions, version and appearance",
    "add-rule": "New rule, still empty",
    "country-at-night": "New rule that blocks a whole country, only at certain hours",
    "rules-with-hours": "That rule in the list, with its hours",
    "dark": "Rules tab in dark mode",
    "two-regions": "Two number rules, each for a different region: United States and United Kingdom",
    "number-which-region": "New number rule: with two regions in use, Solace asks which one the number belongs to",
    "regions": "Choosing your regions in Settings",
    "show-rules": "Rules: one blocks, one silences",
    "show-activity": "Activity: one caller blocked twice, one silenced",
    "show-settings": "Settings",
    "show-test": "Testing a number: a rule would silence it",
    "show-unknown": "Choice for unknown callers",
    "show-add-rule": "New rule that silences numbers with the same first digits",
    "show-dark": "Rules in dark mode",
    "groups": "Choosing contact groups that always ring",
    "protection-off": "Protection is off: every call rings",
    "notification-permission": "Android asks before Solace may show notifications",
    "notification": "The silent notification after a stopped call",
    "after-upgrade": "Rules from r1.0 after the update",
    "first-choice": "First choice of a region, with rules from r1.0",
}
OLD_NAMES = {"2-protection-on": "protection-turned-on", "3-rules": "rules-before-the-test",  # until 30 December 2026
             "4-protection-on": "rule-list", "19-rule-region": "number-which-region"}


def gh(*args):
    done = subprocess.run(["gh", *args], capture_output=True, text=True, encoding="utf-8", stdin=subprocess.DEVNULL, timeout=300)
    if done.returncode:
        raise RuntimeError(done.stderr.strip())
    return done.stdout


def runs(*query):
    return json.loads(gh("run", "list", "-R", REPO, "--workflow", "android.yml", "--json", "databaseId,conclusion,displayTitle,headSha", *query))


def plain(job):
    """Runs from before 30 December 2026 have names like "e2e (29, photos)"."""
    return re.sub(r"^e2e \((\d+), (.*)\)$", lambda m: f"Android {ANDROID[m[1]]}, {m[2]}", job)


def artifact(job):
    m = re.match(r"Android (\d+), (.*)", plain(job))
    return f"screenshots-{next(k for k, v in ANDROID.items() if v == m[1])}-{m[2]}" if m else {"apks": "test-apks"}.get(job)


def fetch(out, pr, run, title, apps):
    there = {a["name"] for a in json.loads(gh("api", f"repos/{REPO}/actions/runs/{run}/artifacts?per_page=100"))["artifacts"] if not a["expired"]}
    wanted = []
    for job in json.loads(gh("run", "view", str(run), "-R", REPO, "--json", "jobs"))["jobs"]:
        name, folder = artifact(job["name"]), out / f"{pr}_{run}_{job['databaseId']}"
        if name in there and (apps or name.endswith(PUBLIC)) and not (folder / "about.txt").exists():
            wanted.append((job, name, folder))

    def one(item):
        job, name, folder = item
        new = pathlib.Path(tempfile.mkdtemp(prefix=".new-", dir=out))  # so that a failed download never leaves half a folder
        try:
            gh("run", "download", str(run), "-R", REPO, "-D", str(new), "-n", name)
            (new / "r1.apk").unlink(missing_ok=True)
            if (new / "solace.apk").exists():
                (new / "solace.apk").rename(new / f"solace-pr{pr}.apk")
            (new / "about.txt").write_text(f"Pull request {pr}: {title}\nJob: {job['name']}\n{WEB}/actions/runs/{run}/job/{job['databaseId']}\n", encoding="utf-8")
            new.chmod(0o755)  # temporary folders are private, and GitHub Pages could not read them
            new.rename(folder)
            print(f"{folder.name}  {plain(job['name'])}")
        except Exception:
            shutil.rmtree(new, ignore_errors=True)
            raise

    with concurrent.futures.ThreadPoolExecutor(8) as pool:
        list(pool.map(one, wanted))


HEAD = """<!doctype html><html lang=en><meta charset=utf-8><meta name=viewport content="width=device-width"><title>Solace test pictures</title><style>
:root{color-scheme:light dark}body{font-family:system-ui,sans-serif;margin:24px;max-width:1500px}
details{border:1px solid #8886;border-radius:10px;margin:12px 0;padding:0 16px}details details{margin:10px 0}
summary{cursor:pointer;padding:12px 0;font-weight:600}summary small,li small{font-weight:400;opacity:.75}.links a{margin-right:18px}
figure{display:inline-block;margin:8px;vertical-align:top;width:220px}img{width:220px;border:1px solid #8886}figcaption{font-size:14px;line-height:1.35;margin-top:4px}</style>
<h1>Solace test pictures</h1><p>Taken by the automatic tests on simulated phones, with sample numbers. <a href="https://dhineshrozario.github.io/XCalls/help/">Solace help</a> · <a href="%s">Project on GitHub</a></p>""" % WEB

# The list comes from GitHub when the page is opened. Pictures cannot: GitHub gives them only to people who are signed in.
LIVE = """<section id=live hidden><h2>Newest builds of the main version, live from GitHub</h2><ul></ul></section><script>
fetch('https://api.github.com/repos/%s/actions/workflows/android.yml/runs?branch=main&event=push&per_page=8').then(r=>r.ok?r.json():Promise.reject()).then(d=>{
const ul=document.querySelector('#live ul');for(const r of d.workflow_runs){const li=document.createElement('li'),a=document.createElement('a'),s=document.createElement('small');
a.href=r.html_url;a.textContent=r.display_title;s.textContent=' '+(r.status==='completed'?(r.conclusion==='success'?'✅ passed':'❌ '+r.conclusion):'⏳ running')+' · '+new Date(r.run_started_at).toLocaleString()+' ';
li.append(a,s);if(document.getElementById('run-'+r.id)){const p=document.createElement('a');p.href='#run-'+r.id;p.textContent='pictures';p.onclick=()=>document.getElementById('run-'+r.id).open=true;li.append(p)}ul.append(li)}
document.getElementById('live').hidden=!ul.children.length}).catch(()=>{})</script>""" % REPO

BUTTONS = """<p><button onclick="all_(true)">Expand all</button> <button onclick="all_(false)">Collapse all</button></p>
<script>function all_(o){document.querySelectorAll('details').forEach(d=>d.open=o)}</script>"""


def place(picture):
    """Its part of the tests, its number there and its name. Older pictures and those of failed tests have no part."""
    m = re.match(r"([a-z-]+?)-(\d\d)-(.+)", picture.stem)
    return (m[1], int(m[2]), m[3]) if m and m[1] in PARTS else ("", int(re.match(r"\d*", picture.name)[0] or 0), picture.stem)


def pictures(folder):
    order = list(PARTS)
    return sorted(folder.glob("*.png"), key=lambda p: (order.index(place(p)[0]) if place(p)[0] else -1, *place(p)[1:]))


def job_order(about):
    android, _, group = plain(about[1].removeprefix("Job: ")).partition(", ")
    group = group or android
    return android, JOBS.index(group) if group in JOBS else len(JOBS), group


def write_page(out, public):
    number = lambda d: [int(n) for n in d.name.split("_")]
    folders = sorted((d for d in out.iterdir() if (d / "about.txt").is_file()), key=lambda d: (-number(d)[1], number(d)[2]))
    page = [HEAD, LIVE, BUTTONS]
    for n, ((pr, run), jobs) in enumerate(itertools.groupby(folders, key=lambda d: tuple(number(d)[:2]))):
        jobs = [(d, (d / "about.txt").read_text(encoding="utf-8").splitlines(), pictures(d)) for d in jobs]
        jobs.sort(key=lambda job: job_order(job[1]))
        count = sum(len(images) for _, _, images in jobs)
        page.append(f"<details id=run-{run}{' open' if n == 0 else ''}><summary>{html.escape(jobs[0][1][0])} <small>run {run} · {count} pictures{' · newest' if n == 0 else ''}</small></summary>"
                    f"<p class=links><a href='{WEB}/actions/runs/{run}'>Run on GitHub</a><a href='{WEB}/pull/{pr}'>Pull request {pr}</a></p>")
        for d, about, images in jobs:
            page.append(f"<details><summary>{html.escape(plain(about[1].removeprefix('Job: ')))} <small>{f'{len(images)} pictures' if images else 'the app'} · {d.name}</small></summary>"
                        f"<p class=links><a href='{html.escape(about[2])}'>Job on GitHub</a>" + "".join(f"<a href='{d.name}/{a.name}'>{a.name}</a>" for a in d.glob("*.apk")) + "</p>")
            for part, group in itertools.groupby(images, key=lambda i: place(i)[0]):
                page += [f"<h3>{PARTS[part]}</h3>"] if part else []
                for i in group:
                    _, number_, name = place(i)
                    plain_name = OLD_NAMES.get(name) or re.sub(r"^\d+-", "", name)
                    caption = f"{number_}. " * bool(number_) + DETAILS.get(plain_name, plain_name.replace("-", " ").capitalize())
                    page.append(f"<figure><a href='{d.name}/{i.name}'><img loading=lazy alt='{name}' src='{d.name}/{i.name}'></a><figcaption>{caption}</figcaption></figure>")
            page.append("</details>")
        page.append("</details>")
        if public and n == 0:  # addresses that never change, for the README
            for d, about, images in jobs:
                target = out / "latest" / re.sub(r"Android (\d+), .*", r"android-\1", plain(about[1].removeprefix("Job: ")))
                target.mkdir(parents=True, exist_ok=True)
                for i in images:
                    shutil.copyfile(i, target / f"{place(i)[2]}.png")
    (out / "index.html").write_text("\n".join(page), encoding="utf-8")
    print(f"{len(folders)} jobs in {out / 'index.html'}")


def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("folder", type=pathlib.Path)
    p.add_argument("--main", type=int, default=0, metavar="COUNT")
    p.add_argument("--pr", type=int, nargs="+", default=[])
    a = p.parse_args()
    a.folder.mkdir(parents=True, exist_ok=True)
    if a.main:
        for r in runs("--branch", "main", "--event", "push", "--status", "success", "-L", str(a.main)):
            source = json.loads(gh("api", f"repos/{REPO}/commits/{r['headSha']}/pulls"))  # the run's own title can be cut off
            pr, title = (source[0]["number"], source[0]["title"]) if source else (0, r["displayTitle"])
            fetch(a.folder, pr, r["databaseId"], title, apps=False)
    for pr in a.pr:
        about = json.loads(gh("pr", "view", str(pr), "-R", REPO, "--json", "headRefOid,title"))
        found = [r for r in runs("--commit", about["headRefOid"]) if r["conclusion"] != "cancelled"]
        if found:
            fetch(a.folder, pr, found[0]["databaseId"], about["title"], apps=True)
        else:
            print(f"Pull request {pr}: no build")
    write_page(a.folder, public=bool(a.main))


if __name__ == "__main__":
    main()
