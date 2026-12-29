# Solace plan

**Last updated:** 29 December 2026

What is being built, what is done and what comes next. Update this file in every pull request that
changes any of it. The detailed rules for each ID are in
[REQUIREMENTS.md](REQUIREMENTS.md).

## Now

| Release | State |
|---|---|
| **r1.0** (build 3) | Live in Google Play closed testing, India and UK. 7 testers had joined on 28 December 2026 |
| **r1.1** | Not started |
| **r2.0** (build 5) | In Google Play internal testing since 29 December 2026, 22 people on the tester list. In Google's review for closed testing. The checks before release are left |
| **r2.1** | Planned: Appearance setting, then Google account link and backup |

**Production access:** at least 12 testers must stay joined for 14 days in a row before applying.
App updates during the test do not restart the 14 days.

## r1.1

- [ ] Fixes from tester feedback

## r2.0

### Step 1: settings
- [x] CTRL-01: turn protection on or off at any time
- [x] SET-01: Settings tab
- [x] CALL-01: unknown callers ring, are silenced, or are blocked
- [x] CALL-02: hidden numbers ring, are silenced, or are blocked
- [x] Apply rules to saved contacts, on or off
- [x] Keep call history, on or off
- [x] UPDATE-01: daily update reminder that can be postponed or muted
- [x] Automated tests pass, [pull request 5](https://github.com/DhineshRozario/XCalls/pull/5) merged

### Step 2: rules
- [x] CTRL-02: turn single rules on or off
- [x] RULE-01: edit a rule
- [x] RULE-02: "starts with" rule
- [x] Automated tests pass, [pull request 6](https://github.com/DhineshRozario/XCalls/pull/6) merged

### Step 3: privacy and notifications
- [x] PRIV-01: saved rules, settings and history encrypted, and readable only on the same phone
- [x] NOTIFY-01: optional silent notification when a call is blocked or silenced
- [x] Android 10: saved contacts are never treated as unknown callers
- [x] Repeat callers listed once in Activity and in notifications, with a count and the latest time
- [x] Number test moved from its own tab into Settings
- [x] PERM-01: Settings shows the current permissions, and the app follows changes made in Android
- [x] Automated test that really updates the r1.0 code to this version
- [x] Automated tests pass, [pull request 7](https://github.com/DhineshRozario/XCalls/pull/7) merged

### Step 4: silence or block for each rule
- [x] RULE-03: each rule has its own action, Block or Silence. Existing rules stay on Block
- [x] The add and edit form has a Block / Silence choice; the rule list shows each rule's action
- [x] Unknown callers and hidden numbers move from Settings to the Rules tab, under "Other callers"
- [x] If several rules match a call, Block wins over Silence
- [x] The number test, Activity and notifications show the action of the rule that matched
- [ ] iOS: rules can only block, because iOS cannot silence single numbers for an app
- [x] New screenshots for the README and Google Play
- [x] Automated tests pass, [pull request 7](https://github.com/DhineshRozario/XCalls/pull/7) merged

### Step 5: always-allow list
- [x] ALLOW-01: a rule can also be set to always ring, and beats all other rules. Also added from Activity
- [x] Automated tests pass, [pull request 8](https://github.com/DhineshRozario/XCalls/pull/8) merged

### Step 6: regions
- [x] REGION-01: choose one or more regions, and a region per rule
- [x] Indian mobile numbers written as 10 digits, without a 0, match calls from +91
- [x] Automated tests pass, [pull request 9](https://github.com/DhineshRozario/XCalls/pull/9) merged

### Smaller release build
- [x] PERF-01: smaller, optimized release build (R8). The call and update tests now run on the release build
- [x] Rules from r1.0 follow the first region the user chooses, and the screen says so
- [x] Automated tests pass, [pull request 10](https://github.com/DhineshRozario/XCalls/pull/10) merged

### Version details
- [x] ABOUT-01: Settings shows the version, build number and date of the last update on this phone
- [x] Automated tests pass, [pull request 13](https://github.com/DhineshRozario/XCalls/pull/13) merged

### Before releasing r2.0
- [ ] Block at least 20 calls in a row on a real Android 10 phone. One blocked call rang once in an emulator test; the
      cause is unknown, and it did not happen again in 657 repeated calls
- [ ] Check on real phones: a silenced call, a hidden number, a saved contact, dual SIM
- [ ] Check on real phones that encrypted data still opens after a restart and an app update
- [x] Update one real phone from r1.0 through Google Play first, before all testers get r2.0. On the first try no rules
      were shown, cause not found. The owner checked again on 29 December 2026: the rules from r1.0 were kept
- [x] Signed build 5, with the version details, built and checked: same upload key, no new permissions
- [ ] Release build 5 to the closed testers. Sent to Google for review on 29 December 2026
- [ ] Tell them on WhatsApp and with `tools/email_testers.py`, once build 5 is live
- [ ] Check the update reminder with a build installed from Google Play
- [x] Review the Data safety answers in Play Console for the Google Play update check: no change, no data collected
- [ ] Go through [COMPLIANCE.md](COMPLIANCE.md), including TalkBack, the largest text size and a keyboard
- [x] Enter the r2.0 store text from [LISTING.md](../store/LISTING.md) and upload the new screenshots
- [x] Build the signed bundle with the Release workflow, and check its signature, version and permissions (build 4, 2026-12-29: same upload key as r1.0, no internet permission, 3.0 MB)

## r2.1

### Appearance setting
- [ ] THEME-01: choose Same as phone, Light or Dark in Settings. Same as phone is the default, as in r2.0
- [ ] Automated tests: each choice wins over the phone's setting, and is kept after a restart and an update from r2.0
- [ ] Check every screen in dark mode, and the phone changing mode while Solace is open

### Google account link and backup
Optional and last in r2.1. Without a link, the encrypted copy stays on the phone only, as today. Analysis:
[GOOGLE_BACKUP.md](GOOGLE_BACKUP.md)
- [ ] Decide the open decisions below
- [ ] Trial with a test account: link, upload, read back, unlink
- [ ] BACKUP-01: link a Google account, back up the configuration encrypted, unlink, delete backups
- [ ] BACKUP-02: preview and safe restore
- [ ] BACKUP-03: keep the five newest backups
- [ ] Failure tests: offline, Drive full, access removed, wrong account, damaged backup
- [ ] Update the privacy policy, store text, COMPLIANCE.md and Data safety answers before release

## Later

- [ ] Finish the paused iPhone code, kept on the branch `archive/ios-r2`. It was never compiled
- [ ] Bring the r2.0 features to iOS where iOS allows it. "Starts with" needs a from and to number there,
      because iOS wants every blocked number listed in advance

## Open decisions

| Decision | Recommendation | Blocks |
|---|---|---|
| Where backups are stored | The user's own Google Drive app folder, so no Solace server is needed | Backup |
| Internet permission | Accept it, used only for backup. Otherwise save an encrypted file by hand, without a link | Backup |
| Extra backup password | Optional. Without it, whoever controls the Google account can open the backup | Backup |

## Decided

| Date | Decision |
|---|---|
| 28 December 2026 | r2.0 is Android first |
| 28 December 2026 | Unknown callers can be blocked as well as silenced |
| 28 December 2026 | The update reminder never stops the user from using the app |
| 28 December 2026 | "Update" opens Solace's Google Play page; Solace does not install updates itself |
| 28 December 2026 | Without a login, saved data opens only on the same phone. With a login, only for the same user |
| 28 December 2026 | Google account login and backup come last, after all other features |
| 28 December 2026 | The number test is a tool in Settings, not a main tab |
| 28 December 2026 | Each rule blocks or silences; block wins when several rules match |
| 28 December 2026 | "Always allow" is a third action of a rule, not a separate list. It wins over block and silence |
| 29 December 2026 | One region is the main one. Calls that arrive without a country code belong to it |
| 29 December 2026 | Changing regions never changes what a saved rule means |
| 29 December 2026 | The Appearance setting comes in r2.1. r2.0 follows the phone's light or dark mode |
| 29 December 2026 | Google account link and backup are planned for r2.1, after its other features. No credentials are stored |
| 28 December 2026 | iOS builds are paused. Turn them on again with `gh workflow enable ios.yml` |
