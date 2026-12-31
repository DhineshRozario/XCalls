#!/usr/bin/env python3
"""Downloads test pictures from GitHub runs and makes one page of them. Nothing goes into the repository.

  python tools/test_pages.py FOLDER --main 5     the newest passed runs of main
  python tools/test_pages.py FOLDER --main 5 --until COMMIT     the same, up to this commit, as published on GitHub Pages
  python tools/test_pages.py FOLDER --pr 20 21   the newest run of these pull requests, with the app, to look at locally
  python tools/test_pages.py FOLDER              only writes the page again

Needs the GitHub command line, signed in. One folder per job: <pull request>_<run>_<job>. Existing ones are kept.
"""
import argparse, concurrent.futures, html, itertools, json, pathlib, re, shutil, subprocess, tempfile

REPO = "DhineshRozario/solace"
WEB = f"https://github.com/{REPO}"
PUBLIC = ("pictures", "rules", "update", "screens")  # groups with example numbers only; older runs have other groups
ANDROID = {"29": "10", "34": "14"}  # Android's own number for each version
PARTS = "rules exceptions photos store groups settings access alerts upgrade first-region".split()  # of tools/e2e.sh
TOPICS = [  # title, what the tests check, then each picture: name, title, what to look at
    ("Getting started", "Turning on protection on a new phone.", {
        "first-launch": ("First start", "Protection is off. Solace asks for your region, so that it can read numbers without a country code."),
        "protection-turned-on": ("Protection turned on", "Solace may now check calls. There are no rules yet."),
        "protection-off": ("Protection turned off", "Every call rings, and the rules are kept for later.")}),
    ("A rule of each type", "Each rule is typed in like a user does. Then a matching number calls and must be stopped, and a number without a rule must ring.", {
        "add-rule": ("New rule, still empty", "Five types to choose from, then Silence or Block, and the hours."),
        "form-number": ("Number", "Stops one phone number."),
        "form-range": ("Range", "Stops every number from the first to the last."),
        "form-starts-with": ("Starts with", "Stops every number that begins with 0333."),
        "form-country": ("Country", "Stops every number of a whole country."),
        "form-pattern": ("Pattern", "A regular expression, for full control."),
        "all-types": ("All five in the list", "Each rule has its own switch and can be deleted."),
        "calls-of-all-types": ("After the test calls", "Activity lists each call and what happened to it."),
        "rules-before-the-test": ("Sample rules", "Two numbers, a range and a pattern."),
        "rule-list": ("A longer list", "Seven sample rules. The one that is turned off is crossed out.")}),
    ("Certain hours", "A rule for a whole country that works only at night. The tests also change the clock and the time zone.", {
        "country-at-night": ("Block a country at night", "Certain hours is chosen, from 10 PM to 9 AM."),
        "rules-with-hours": ("The rule in the list", "The United Kingdom rule shows its hours.")}),
    ("Schedules", "Days and hours with a name. The tests call on a day of the schedule and on another day.", {
        "schedules": ("Your schedules", "Each has its own switch. Weekend is off."),
        "schedule-form": ("New schedule", "Work is one of three ready-made ideas. Everything can be changed."),
        "rule-with-schedule": ("A schedule in a rule", "The rule works during Night only.")}),
    ("Numbers from two regions", "The same digits can exist in two countries, so a rule knows its region.", {
        "regions": ("Your regions", "Choose one or more in Settings."),
        "number-which-region": ("Which region?", "A new number rule without a country code asks where the number belongs."),
        "two-regions": ("Two number rules", "One for the United States, one for the United Kingdom."),
        "first-choice": ("First choice of a region", "On a phone that already has rules from r1.0.")}),
    ("Exceptions: callers who always ring", "They win over every rule. The tests call from an exception that a rule would block.", {
        "new-exception": ("New exception", "Choose a contact or a recent caller, or type a number."),
        "choose-contact": ("Choose a contact", "Android's own list. Solace gets only the contact you pick."),
        "chosen-contact": ("Contact chosen", "The number is filled in and will always ring."),
        "exceptions": ("The Exceptions tab", "The contact is on the list. Favourites can always ring too."),
        "groups": ("Contact groups", "Everyone in a group such as Family can always ring.")}),
    ("Unknown and hidden callers", "What happens when no rule matches.", {
        "other-callers": ("Other callers", "At the end of the Rules tab."),
        "unknown-callers": ("Unknown callers", "Silence is chosen. Solace warns that wanted calls can be missed.")}),
    ("Activity, notifications and number test", "What Solace did, and what it would do.", {
        "activity": ("Activity", "One blocked call. Always ring makes the caller an exception."),
        "test": ("Test a number", "Type a number to see what would happen to its call."),
        "notification-permission": ("Permission for notifications", "Android 13 and newer ask first."),
        "notification": ("Silent notification", "Shown after a call was blocked or silenced.")}),
    ("Settings and dark mode", "Everything can be changed later.", {
        "settings": ("Settings, upper part", "Calls, regions and call history."),
        "settings-end": ("Settings, lower part", "Permissions, version, appearance and links."),
        "dark": ("Dark mode", "The Rules tab in dark colours.")}),
    ("On the home screen", "Shortcuts and widget. The rest of these pictures is the emulator's own home screen.", {
        "icon-menu": ("Long press on the icon", "Four shortcuts into Solace."),
        "widget-choice": ("Choosing the widget", "Where Android offers it."),
        "widget": ("The widget", "The switch, and four actions below it.")}),
    ("Pictures for the README and Google Play", "Few sample rules and a clean status bar.", {
        "show-rules": ("Your rules", "One blocks, one silences."),
        "show-add-rule": ("Add a rule", "Silences numbers with the same first digits."),
        "show-test": ("Test a number", "The result names the rule that decides."),
        "show-activity": ("Activity", "One caller blocked twice, one silenced."),
        "show-unknown": ("Unknown callers", "Ring, Silence or Block."),
        "show-settings": ("Settings", "Protection, exceptions and contacts."),
        "show-dark": ("Dark mode", "The same rules in dark colours.")}),
    ("Updates", "Solace offers a new version, and the rules of the old one must still be there.", {
        "update-available": ("A new version is on Google Play", "Update, wait until tomorrow, or turn the reminder off. The test taps all three."),
        "after-upgrade": ("After the update", "The rules from r1.0 are kept.")}),
]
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
            if not apps:  # the website has the widget on a real home screen
                for i in new.glob("widget-*.png"):
                    i.unlink()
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


HEAD = """<!doctype html><html lang=en><meta charset=utf-8><meta name=viewport content="width=device-width,initial-scale=1"><title>Screens - Solace</title><link rel=icon href=../icon.png><link rel=stylesheet href=../site.css><style>
:root{color-scheme:light dark;--card:#fff;--page:#f4f5fa;--line:#d9dbe6;--soft:#5b6072;--main:#1f2a5c;--chip:#e3e7ff}
@media(prefers-color-scheme:dark){:root{--card:#1b1d27;--page:#11121a;--line:#333748;--soft:#a5abc0;--main:#c3cbff;--chip:#2a3052}}
*{box-sizing:border-box}body{font:16px/1.5 system-ui,sans-serif;margin:0;background:var(--page)}main{margin:0 auto;padding:28px 20px 60px;max-width:1220px}
h1{margin:0;font-size:2rem}main h2{font-size:1.5rem;margin:22px 0 6px}main p{max-width:none}a{color:var(--main)}.soft,small{color:var(--soft);font-weight:400}
details{background:var(--card);border:1px solid var(--line);border-radius:14px;margin:14px 0;overflow:hidden}
summary{cursor:pointer;padding:14px 18px;font-weight:650;font-size:1.08rem}summary small{float:right;font-size:.85rem;margin-top:3px}
summary:hover{background:var(--chip)}.in{padding:2px 18px 18px}.old,.live{background:none}.old .in>details{margin:10px 0}
.choice{position:sticky;top:var(--under,0);z-index:1;display:flex;flex-wrap:wrap;gap:8px;padding:12px 0;background:var(--page)}@media(max-width:760px){.choice{position:static}}
main button{font:inherit;font-size:.92rem;padding:6px 14px;border:1px solid var(--line);border-radius:99px;background:var(--card);color:inherit;cursor:pointer}
main button[aria-pressed=true]{background:var(--main);color:var(--card);border-color:var(--main)}.gap{flex:1}
.cards{display:grid;grid-template-columns:repeat(auto-fill,minmax(330px,1fr));gap:16px}
.card{border:1px solid var(--line);border-radius:12px;padding:14px}.card h3{margin:0;font-size:1rem}.card p{margin:2px 0 12px;font-size:.92rem;color:var(--soft);min-height:2.8em}
.pair{display:flex;gap:12px}figure{margin:0;flex:1;max-width:190px}figure img{width:100%;display:block;border:1px solid var(--line);border-radius:10px;cursor:zoom-in}
figcaption{font-size:.8rem;text-align:center;color:var(--soft);margin-top:4px}.only10 [data-v="14"],.only14 [data-v="10"]{display:none}
.failed{border-color:#c0392b}dialog{border:0;border-radius:14px;padding:14px;background:var(--card);color:inherit;text-align:center}dialog::backdrop{background:#000b}dialog img{max-height:84vh;max-width:88vw;display:block;margin:auto}
</style>
<!--BAR--><main id=top>
<h1>Solace in pictures</h1><p class=soft>Taken by the automatic tests on simulated phones, with sample numbers.</p>"""

BAR = """<div class=choice><button data-only="" aria-pressed=true>Both versions</button><button data-only=only10 aria-pressed=false>Android 10</button><button data-only=only14 aria-pressed=false>Android 14</button>
<span class=gap></span><button data-open=1>Open all</button><button data-open="">Close all</button></div>"""

# The list comes from GitHub when the page is opened. Pictures cannot: GitHub gives them only to people who are signed in.
LIVE = """<details class=live id=live hidden><summary>Newest builds, live from GitHub</summary><div class=in><ul></ul></div></details>
<dialog><img alt=""><p></p></dialog><script>
const all=q=>document.querySelectorAll(q),box=document.querySelector('dialog');
all('[data-only]').forEach(b=>b.onclick=()=>{document.body.className=b.dataset.only;all('[data-only]').forEach(x=>x.setAttribute('aria-pressed',x===b))});
all('[data-open]').forEach(b=>b.onclick=()=>all('.newest>details').forEach(d=>d.open=!!b.dataset.open));
all('figure a').forEach(a=>a.onclick=e=>{e.preventDefault();box.querySelector('img').src=a.href;box.querySelector('p').textContent=a.firstChild.alt;box.showModal()});
box.onclick=()=>box.close();
fetch('https://api.github.com/repos/%s/actions/workflows/android.yml/runs?branch=main&event=push&per_page=8').then(r=>r.ok?r.json():Promise.reject()).then(d=>{
const ul=document.querySelector('#live ul');for(const r of d.workflow_runs){const li=document.createElement('li'),a=document.createElement('a'),s=document.createElement('small');
a.href=r.html_url;a.textContent=r.display_title;s.textContent=' '+(r.status==='completed'?(r.conclusion==='success'?'✅ passed':'❌ '+r.conclusion):'⏳ running')+' · '+new Date(r.run_started_at).toLocaleString();
li.append(a,s);ul.append(li)}document.getElementById('live').hidden=!ul.children.length}).catch(()=>{})</script></main><footer class="band night"><!--LINKS--></footer><script src=../site.js></script>""" % REPO


def name_of(picture):
    """Its name without the part and number before it: rules-04-form-number, or 30-form-number until 30 December 2026."""
    if picture.stem in OLD_NAMES:
        return OLD_NAMES[picture.stem]
    return re.sub(rf"^((?:{'|'.join(PARTS)})-)?\d+-", "", picture.stem)


def topics(jobs, first_open):
    """One section per topic. Each picture is one card, with both Android versions next to each other."""
    found, failed = {}, []
    for folder, about, images in jobs:
        version = re.match(r"Android (\d+)", plain(about[1].removeprefix("Job: ")))
        for i in images if version else []:
            if i.stem.startswith("failed-"):
                failed.append((version[1], i))
            else:
                found.setdefault(name_of(i), {}).setdefault(version[1], i)

    def figure(version, i, title):
        return (f"<figure data-v={version}><a href='{i.parent.name}/{i.name}'><img loading=lazy alt='{html.escape(title, quote=True)}, Android {version}' src='{i.parent.name}/{i.name}'></a>"
                f"<figcaption>Android {version}</figcaption></figure>")

    if failed:
        yield "<details class=failed open><summary>Failed tests</summary><div class=in><div class=pair>" + "".join(figure(v, i, i.stem) for v, i in failed) + "</div></div></details>"
    known = {name for _, _, cards in TOPICS for name in cards}
    others = {n: (n.replace("-", " ").capitalize(), "") for n in found if n not in known}
    for title, about, cards in TOPICS + ([("Other pictures", "", others)] if others else []):
        here = [(n, *words) for n, words in cards.items() if n in found]
        if here:
            yield (f"<details{' open' if first_open else ''}><summary>{html.escape(title)} <small>{len(here)} {'screen' if len(here) == 1 else 'screens'}</small></summary><div class=in><p class=soft>{html.escape(about)}</p><div class=cards>"
                   + "".join(f"<div class=card><h3>{html.escape(name)}</h3><p>{html.escape(text)}</p><div class=pair>" + "".join(figure(v, found[n][v], name) for v in sorted(found[n])) + "</div></div>" for n, name, text in here)
                   + "</div></div></details>")
            first_open = False


def write_page(out, public):
    number = lambda d: [int(n) for n in d.name.split("_")]
    folders = sorted((d for d in out.iterdir() if (d / "about.txt").is_file()), key=lambda d: (-number(d)[1], number(d)[2]))
    page, older = [HEAD], []
    for n, ((pr, run), jobs) in enumerate(itertools.groupby(folders, key=lambda d: tuple(number(d)[:2]))):
        jobs = [(d, (d / "about.txt").read_text(encoding="utf-8").splitlines(), sorted(d.glob("*.png"))) for d in jobs]
        title = html.escape(jobs[0][1][0])
        links = f"<p class=soft>{title} · <a href='{WEB}/actions/runs/{run}'>test run</a> · <a href='{WEB}/pull/{pr}'>pull request</a>" + "".join(
            f" · <a href='{d.name}/{a.name}'>{a.name}</a>" for d, _, _ in jobs for a in sorted(d.glob("*.apk"))) + "</p>"
        if n == 0:
            page += ["<h2>Newest build</h2>", links, BAR, "<div class=newest>", *topics(jobs, first_open=True), "</div>"]
        else:
            older.append(f"<details id=run-{run}><summary>{title} <small>run {run}</small></summary><div class=in>{links}" + "".join(topics(jobs, first_open=False)) + "</div></details>")
        if public and n == 0:  # addresses that never change, for the README and the help page
            for d, about, images in jobs:
                target = out / "latest" / re.sub(r"Android (\d+), .*", r"android-\1", plain(about[1].removeprefix("Job: ")))
                target.mkdir(parents=True, exist_ok=True)
                for i in images:
                    shutil.copyfile(i, target / f"{name_of(i)}.png")
    page += [f"<details class=old><summary>Older builds <small>{len(older)}</small></summary><div class=in>{''.join(older)}</div></details>" if older else "", LIVE]
    (out / "index.html").write_text("\n".join(page), encoding="utf-8")
    print(f"{len(folders)} jobs in {out / 'index.html'}")


def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("folder", type=pathlib.Path)
    p.add_argument("--main", type=int, default=0, metavar="COUNT")
    p.add_argument("--until", default="", metavar="COMMIT", help="leave out newer runs, whose features are not released yet")
    p.add_argument("--pr", type=int, nargs="+", default=[])
    a = p.parse_args()
    a.folder.mkdir(parents=True, exist_ok=True)
    if a.main:
        found = runs("--branch", "main", "--event", "push", "--status", "success", "-L", "100" if a.until else str(a.main))
        if a.until:
            found = list(itertools.dropwhile(lambda r: r["headSha"] != a.until, found))
            if not found:
                raise SystemExit(f"No passed run of main for {a.until}")
        for r in found[:a.main]:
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
