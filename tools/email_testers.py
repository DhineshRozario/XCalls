"""Emails every Google Play tester, one message each, so nobody sees another tester's address.

    python tools/email_testers.py                 # shows what would be sent, sends nothing
    python tools/email_testers.py --test          # sends one copy to yourself
    python tools/email_testers.py --send          # asks first, then sends to everyone not yet emailed
    python tools/email_testers.py --only "*smith@gmail.com" --send   # only to matching addresses

The addresses (lld/testers.txt) and the message (lld/TESTER_EMAIL.txt) stay private: Git ignores lld/.
Put one address on each line; anything after it is ignored. Gmail needs an app password (myaccount.google.com/apppasswords). It is asked for each time and
never saved.
"""
import argparse
import fnmatch
import getpass
import hashlib
import pathlib
import re
import smtplib
import sys
import time
from email.message import EmailMessage

ROOT = pathlib.Path(__file__).resolve().parent.parent
ADDRESS = re.compile(r"[\w.%+-]+@[\w-]+(?:\.[\w-]+)+")


def addresses(path):
    """The first address on each line, in order, without duplicates."""
    found = (ADDRESS.search(line) for line in path.read_text(encoding="utf-8").splitlines())
    return list(dict.fromkeys(m.group().lower() for m in found if m))


def build(sender, recipient, subject, body):
    mail = EmailMessage()
    mail["From"], mail["To"], mail["Subject"] = sender, recipient, subject
    mail.set_content(body)
    return mail


def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("--list", type=pathlib.Path, default=ROOT / "lld/testers.txt")
    p.add_argument("--message", type=pathlib.Path, default=ROOT / "lld/TESTER_EMAIL.txt",
                   help="first line is the subject, the rest is the message")
    p.add_argument("--only", metavar="PATTERN", help="only addresses that match, for example *smith@gmail.com")
    mode = p.add_mutually_exclusive_group()
    mode.add_argument("--test", action="store_true", help="send one copy to yourself")
    mode.add_argument("--send", action="store_true", help="send to the testers")
    args = p.parse_args()

    if not args.list.exists():
        sys.exit(f"{args.list} is missing. Put one tester address on each line.")
    if not args.message.exists():
        sys.exit(f"{args.message} is missing. Put the subject on the first line and the message below it.")
    text = args.message.read_text(encoding="utf-8")
    subject, _, body = text.partition("\n")
    subject, body = subject.strip(), body.strip() + "\n"

    # Remembers who already got this exact message, so that running it again after an error sends no doubles.
    log = args.list.with_name("emailed.log")
    key = hashlib.sha256(text.encode()).hexdigest()[:12]
    done = {l.split()[1] for l in log.read_text(encoding="utf-8").splitlines() if l.startswith(key)} if log.exists() else set()
    testers = [a for a in addresses(args.list) if not args.only or fnmatch.fnmatch(a, args.only.lower())]
    left = [a for a in testers if a not in done]

    print(f"Subject: {subject}\n\n{body}\n{len(testers)} testers, {len(testers) - len(left)} already emailed, {len(left)} to go.")
    if args.only:
        print("Only: " + ", ".join(testers))
    if not (args.test or args.send):
        print("Nothing was sent. Use --test to send yourself a copy, or --send to email the testers.")
        return
    if args.send and not left:
        return

    sender = input("Your Gmail address: ").strip()
    if args.send and input(f'Type "send {len(left)}" to email {len(left)} testers: ').strip() != f"send {len(left)}":
        sys.exit("Nothing was sent.")
    password = getpass.getpass("Gmail app password: ").replace(" ", "")

    failed = 0
    with smtplib.SMTP_SSL("smtp.gmail.com", 465, timeout=30) as smtp:
        smtp.login(sender, password)
        if args.test:
            smtp.send_message(build(sender, sender, subject, body))
            print("Sent one copy to yourself.")
            return
        for number, tester in enumerate(left, 1):
            try:
                smtp.send_message(build(sender, tester, subject, body))
            except smtplib.SMTPRecipientsRefused:
                failed += 1
                print(f"{number}/{len(left)} refused: {tester}")
                continue
            with log.open("a", encoding="utf-8") as f:
                f.write(f"{key} {tester}\n")
            print(f"{number}/{len(left)} sent")
            time.sleep(1)
    print(f"Done. {len(left) - failed} sent, {failed} refused.")


if __name__ == "__main__":
    main()
