# Solace product requirements

**Status:** Current built app is the V1 `r1.0` candidate; release setup is in progress
**Last updated:** 28 December 2026
**Scope:** V1 is the existing built app plus release preparation. Unimplemented product features are
V2 backlog unless explicitly identified as V1 release gates. Branding and app identities apply to
Android and iOS; functional requirements are Android-first unless separately agreed.

This document tracks accepted product requirements and user acceptance criteria. A requirement
marked **Pending** is not a claim that the behavior already exists. Keep implementation status,
verification evidence, and release blockers current here. Do not publish privacy claims for controls
that have not been implemented and checked.

## V1 r1.0 and V2 scope

V1 `r1.0` contains the currently built product; do not delay its cut for new V2 features. V2
development happens on a feature branch and is submitted by pull request. Keep repository
settings as directed by the owner. The branch and tag rulesets are currently disabled; continue to
use the branch-and-PR process even though GitHub is not enforcing those rules.

Progress and next steps are tracked in [docs/PLAN.md](docs/PLAN.md). The V1 status tables below predate the
Play closed test; where they differ, the plan is current.

Planned releases after V1:

- **r1.1:** release-build code optimization and fixes from tester feedback.
- **r2.0 (next feature release):** settings with protection on/off, silencing or blocking unknown callers,
  hidden number handling, update reminders, call notifications, encryption at rest, per-rule activation and editing, an always-allow list, region selection, and
  simple "starts with" rules. Android first.
- **Last, needs planning:** encrypted backup tied to the user's Google account, and backup history. Do not start implementation until the open decisions below are resolved.

The V1 release still requires accurate privacy/data-flow verification, store disclosures, Android
signing and Play setup, and completion of the already-implemented range behavior's release-device
checks.

## Requirement status

| ID | Target | Requirement | Status | Remaining action |
| --- | --- | --- | --- | --- |
| BRAND-01 | V1 | Solace user-facing branding with stable pre-release app identifiers | **Done** | Android/iOS display names and store copy use Solace; repository and package identifiers remain unchanged |
| CTRL-01 | r2.0 | Turn protection on or off at any time | **Built** | Merge, then check on real devices |
| SET-01 | r2.0 | Settings screen where every option can be changed at any time | **Built** | Merge, then check on real devices |
| CALL-01 | r2.0 | Choose whether unknown callers that no rule blocks ring, are silenced, or are blocked | **Built** | Merge, then check on real devices |
| CALL-02 | r2.0 | Choose whether hidden numbers ring, are silenced, or are blocked | **Built** | Merge, then check on real devices |
| UPDATE-01 | r2.0 | Daily update reminder that can be postponed or muted | **Built** | Merge, then check on real devices |
| CTRL-02 | r2.0 | Activate or deactivate individual rules | **Built** | Merge, then check on real devices |
| RULE-01 | r2.0 | Edit an existing rule | **Built** | Merge, then check on real devices |
| RULE-02 | r2.0 | Simple "starts with" rule | **Built** | Merge, then check on real devices |
| RULE-03 | r2.0 | Silence or block for each rule | **In progress** | Test, then check on real devices |
| ALLOW-01 | r2.0 | Always-allow list | **Pending** | Implement on a feature branch and submit a PR |
| REGION-01 | r2.0 | Select one or more default regions | **Pending** | Scope decided: the user chooses the region per rule |
| PRIV-01 | r2.0 | Keep app data local; encrypt it at rest | **Built** | Android: merge, then check on real devices. iOS: later |
| NOTIFY-01 | r2.0 | Optional notification when a call is blocked or silenced | **Built** | Merge, then check on real devices |
| PRIV-02 | V1 | Solace does not upload or automatically sync app data | **In progress** | Finish the privacy/data-flow audit before production declarations |
| BACKUP-01 | Later | Encrypted backup and restore tied to the user's Google account | **Needs planning** | Resolve the account, key, and storage decisions |
| BACKUP-02 | Later | Preview and safely validate before restoring | **Needs planning** | Depends on BACKUP-01 |
| BACKUP-03 | Later | Backup version retention | **Needs planning** | Depends on BACKUP-01 |
| SCALE-01 | V1 | Efficient handling of very large number ranges | **In progress** | Android tests and iOS CI pass; complete release-device verification |
| PERF-01 | r1.1 | Optimize the release build | **Pending** | Enable R8 and test the optimized build |
| RELEASE-01 | V1 | Build a signed V1 AAB from a version tag for manual Play upload | **In progress** | Add signing secrets, then build and upload the AAB to Closed testing |
| PLAY-01 | V1 | Complete new-personal-account testing and request production access | **In progress** | Verification complete; create the Solace app entry and run the required closed test |
| STORE-01 | V1 | Store disclosures match verified behavior | **In progress** | Policy is public and linked from the Android app's Settings (Test tab); finish Play Console declarations |
| BUILD-DL-01 | V1 tooling | Download Android debug APK and signed iOS IPA from GitHub Actions | **In progress** | Downloader and IPA artifact workflow are local; configure Apple secrets, merge, then validate an iOS release run |
| SUPPORT-01 | V1 | Provide a customer thank-you and feedback email template | **Done** | Reusable template: `store/SUPPORT_EMAIL.md` |
| REPO-01 | Project process | Preserve owner-directed GitHub settings and use the PR contribution process | **In progress** | Rulesets are currently disabled; continue the PR process and record any owner-directed setting changes |

## Current action order

| Order | Action | Status |
| --- | --- | --- |
| 1 | Set Solace as the user-facing brand while retaining the XCalls repository and `xcalls` app identifiers | **Done** |
| 2 | Verify the implemented one-billion-number `+91 7xxxxxxxxx` range behavior for V1 | **In progress** — automated tests pass; release-device checks remain |
| 3 | Disable Android app-data cloud backup and device transfer; align privacy wording | **Done** — Android manifest/resources and policy updated |
| 4 | Complete Google Play developer verification and create the Solace app entry | **In progress** — verification complete; app entry not created |
| 5 | Publish the privacy policy and configure upload signing secrets in GitHub | **In progress** — public policy URL is available; secrets have not been added |
| 6 | Build `r1.0` signed AAB and upload it to Closed testing | **Pending** — do not tag until steps 4–5 are complete |
| 7 | Keep 12 testers opted in for 14 consecutive days, then apply for production access | **Pending** |
| 8 | Merge the release guide through the repository's PR process | **In progress** — local branch exists; PR is being prepared |
| 9 | Add and verify the Android/iOS artifact download flow | **In progress** — downloader and iOS IPA artifact upload are local; validate after merge |

## Current Play release state

- Developer account: new personal account; Google verification is complete.
- Play app entry: not created yet; use the display name Solace and application ID `io.github.dhineshrozario.xcalls`.
- Signing: the four `ANDROID_*` GitHub Actions secrets are not configured.
- iOS signing: `APPLE_TEAM_ID`, `ASC_KEY_ID`, `ASC_ISSUER_ID`, and `ASC_KEY_BASE64` are not
  configured; the signed IPA artifact cannot be produced yet.
- Privacy policy: public at
  `https://github.com/DhineshRozario/XCalls/blob/main/store/PRIVACY.md`; contact email is
  `contactdrexpo@gmail.com`.
- Release tag and artifact: `r1.0` has not been tagged; no signed release AAB has been produced.
- Track: Closed testing must precede production for this new personal account. Google requires at
  least 12 testers to remain opted in continuously for 14 days before applying for production access.
- Validation: local Android unit tests/build passed; GitHub Android run `51497075774` completed
  successfully and produced `xcalls-debug-apk`. iOS CI passed on the previous release commit. The
  signed iOS IPA awaits merging the updated Release workflow and configuring Apple secrets.

The GitHub repository is named `DhineshRozario/XCalls`. Local clone directories are user-selected
and are independent of the app and repository identities.
The old `io.github.dhineshrozario.noring` installation is a different app identity and its data will
not migrate automatically to Solace.

## Functional requirements

### BRAND-01 — Product brand and discoverability wording

- Use **Solace** as the user-facing brand and retain lowercase `xcalls` in Android package and iOS
  bundle identifiers.
- Describe the core use case with phrases such as "block calls by number, range, or pattern" in
  store metadata. Use only tag/category options the relevant store actually provides.
- Use `DhineshRozario/XCalls` as the GitHub repository name and URL.
- Complete identifier changes before creating the first Play Store or App Store release; changing
  identifiers after publication creates a different app and cannot update the existing listing.
- Make clear that current NoRing installs are separate apps and their rules/settings are not
  automatically migrated.

### CTRL-01 — Turn protection on or off (r2.0)

- Provide a protection switch on the main screen and in settings. It can be changed at any time; V1
  only offers a way to turn protection on.
- Turning protection off immediately causes Solace to let every incoming call ring, regardless of
  rules and other call settings. It preserves the user's rules and settings.
- Turning protection back on resumes screening. If Android's call-screening role is missing, explain
  that and request the role using Android's supported flow.
- Show the app's protection setting separately from whether Android currently grants the
  call-screening role. Do not imply protection is active when the role is absent.
- An app cannot give up the Android role itself. Keep the role while protection is off, and offer a
  shortcut to Android's default-apps settings for users who want to remove it.

### SET-01 — Settings screen (r2.0)

- Provide a settings screen. Every option can be viewed and changed at any time, not only at setup.
- Options: protection, apply rules to saved
  contacts, regions (REGION-01), keep call history, update reminders (UPDATE-01), and the privacy
  policy link. Call history is cleared from the Activity tab. The number tester opens from settings.
- "Apply rules to saved contacts" is off by default for new users. When upgrading, keep the behavior
  the user already has: on if Contacts access is granted, otherwise off.
- Turning off call history stops new entries and offers to delete the existing ones.
- Changes take effect from the next incoming call and persist across restarts.

### CALL-01 — Unknown callers (r2.0)

- An unknown caller is a visible number that is not in the user's contacts and is not on the
  always-allow list.
- The user chooses whether unknown callers that no rule blocks ring, are silenced, or are blocked,
  and can change this back at any time. The default is to ring.
- A silenced call does not ring and is not rejected. It remains in the phone's call log, and Solace's
  activity shows it as silenced, distinct from blocked.
- The choice is on the Rules tab under "Other callers", next to the user's own rules (RULE-03).
- Before silencing or blocking is saved, explain that it can affect wanted calls such as deliveries,
  doctors, or banks.
- On Android 10, Contacts access is required for this, because Android 10 also passes calls from saved
  contacts. Without access, let callers that no rule blocks ring.
- Never silence or block a saved contact as an unknown caller, with or without Contacts access. If a contact
  lookup fails, let the call ring.

### CALL-02 — Hidden numbers (r2.0)

- The user chooses whether calls with no visible number ring, are silenced, or are blocked. The
  default is to ring.
- Confirm on real devices that hidden-number calls reach Solace, and document any that do not.

### Call decision order (r2.0)

Apply the first step that matches:

1. Protection is off: ring.
2. The number is on the always-allow list: ring.
3. The caller is a saved contact and "apply rules to saved contacts" is off: ring.
4. An active rule matches: block.
5. The number is hidden: use the hidden-number setting.
6. The caller is unknown: use the unknown-caller setting.
7. Otherwise: ring. If screening fails for any reason, let the call ring.

The number tester uses the same order and names the step that decided the result.

### UPDATE-01 — Update reminder (r2.0)

- When the user opens Solace and a newer version is on Google Play, offer: update, remind me
  tomorrow, or don't remind me. The app stays usable, whatever the user chooses.
- "Remind me tomorrow" asks again after a day. "Don't remind me" stops the automatic check until the
  user turns reminders back on in settings.
- The user can check for an update from settings at any time.
- The Google Play Store app does the check. Solace itself still has no internet permission and sends
  no rules, numbers, contacts, or call history.

### CTRL-02 — Per-rule activation (r2.0)

- Each rule can be activated or deactivated without deleting it.
- An inactive rule never blocks a call and is excluded from the app's number-test result.
- A rule's active state is visible in the rules list and persists across app restarts.
- Existing rules are active by default when upgrading, so an update does not silently change
  blocking behavior.
- Blocking by rule requires both protection to be on and at least one active matching rule.

### RULE-01 — Edit a rule (r2.0)

- The user can edit a saved rule without deleting it. The same validation applies as for a new rule.
- Canceling an edit leaves the rule unchanged. Editing keeps the rule's active state.

### RULE-03 — Silence or block for each rule (r2.0)

- Every rule has its own action, Block or Silence, chosen when adding or editing it. New rules start on
  Block, and rules from earlier versions stay on Block.
- The rule list shows each rule's action.
- If several rules match a call, Block wins over Silence. A matching rule always wins over the choice for
  unknown callers.
- **Block** in Activity makes the number's rule block, also if that rule silenced it.
- iOS rules can only block, because iOS does not let apps silence chosen numbers.

### RULE-02 — "Starts with" rule (r2.0)

- The user can block numbers that start with given digits without writing a regular expression.
- Match prefixes directly; never expand them into a list of numbers. State clearly if iOS cannot
  support a prefix.

### ALLOW-01 — Always-allow list (r2.0)

- The user can add, edit, and remove numbers that always ring, even when a rule matches or unknown
  callers are silenced.
- From an activity entry, the user can add the number to the list.

### REGION-01 — Select one or more default regions (r2.0)

- On first-run setup, let the user select one or more default country/regions and show their
  country calling codes. The user can change the selection later in settings.
- A device-region suggestion may be offered, but the user confirms the selection; do not rely
  silently on SIM, locale, or network information.
- A number with an explicit international prefix takes precedence over the selected defaults.
- For numbers without an international prefix, normalization and matching use the selected
  region(s), consistently in rule entry, call screening, and the in-app number tester.
- When more than one region is selected, the user chooses which region an unprefixed rule applies to,
  and the rule shows it. Existing rules must not be silently reinterpreted when the selected regions
  change.

### NOTIFY-01 — Call notifications (r2.0)

- The user can turn on a notification for blocked and silenced calls. It is off by default.
  Android 13 and newer grant the permission with the call-screening role; ask for it if it is missing.
- Notifications make no sound or vibration. Repeat calls from one number update one notification,
  which shows the count and the latest time.
- Activity also lists each caller once, with the count and latest time. Tapping a repeat caller shows each
  call.
- If permission is refused or removed, calls are handled as before and nothing is shown.

### PERM-01 — Follow the permissions Android currently gives (r2.0)

- Settings shows whether call screening, Contacts and Notifications are allowed now, and opens the Android
  prompt or screen to change each one.
- A change made in Android's own settings applies to the next call and is shown when Solace is opened.
- A setting that needs missing access is shown as off. The user's choice is kept and works again when access
  is given back, even if other settings were changed in between.

### PRIV-01 — Local app data and encryption at rest (r2.0)

- **V1:** Keep currently supported app data on-device, require no account, and describe actual
  storage protections accurately. Verify data flow and disclosures before release.
- **r2.0:** Encrypt all saved app data at rest using a device-bound key held by Android Keystore, so it
  can only be opened on the same phone. Encrypt data saved by r1.0 on upgrade without losing it.
- Calls must still be checked while the phone is locked.
- If the data cannot be opened, let calls ring, say so in the app, and never overwrite it unless the
  user chooses to start again.
- Do not put the at-rest encryption key in exported files, app backups, cloud storage, or
  Solace-operated services. Backups use a separate key; see BACKUP-01.
- Android automatic cloud backup and device-to-device app-data transfer for Solace data are
  disabled in V1. User-controlled backup is planned under BACKUP-01.

### PRIV-02 — Solace does not upload or automatically sync app data

- **V1:** Solace must not send rules, selected regions, call numbers, call activity, or contacts to
  a Solace server or any analytics, advertising, crash-reporting, or synchronization service.
- Do not add network-capable third-party SDKs that collect app or call data.
- **Backup (later):** An optional backup the user turns on is the only planned exception. Until it is
  designed, reviewed, and disclosed, Solace has no sign-in and sends no app data anywhere.
- **Backup (later):** Never back up without the user's choice, and never require sign-in for call
  blocking.
- **Backup (later):** A backup contains configuration only: rules, active states, the always-allow
  list, settings, selected regions, and format metadata. Exclude call activity, contacts, device
  identifiers, and Android permission state.

### BACKUP-01 — Encrypted backup tied to a Google account (later, needs planning)

- The user can back up and restore their configuration after signing in with Google. Sign-in is
  optional and used only for backup.
- Encrypt and integrity-protect the whole backup, including every phone number, before it leaves the
  app.
- A backup can only be restored by the same Google account that created it, including on a new phone
  or after reinstalling. This replaces the earlier same-device-only requirement, which conflicts
  with Android deleting an app's Keystore keys when it is uninstalled.
- Signing in proves who the user is; it does not provide an encryption key. The key design must be
  decided before implementation.
- Let the user sign out and delete their backups from inside the app.
- Request only the minimum Google access needed.

### BACKUP-02 — Preview and safe restore (later)

- Before changing current configuration, show a preview of the selected backup, including its
  creation time, format version, selected regions, and the rules that would be restored.
- The user can cancel from the preview without changing anything.
- Verify the account, integrity, and supported format version before offering confirmation.
- Confirming restore replaces configuration as one atomic operation. On an invalid, corrupt,
  incompatible, or wrong-account backup, show an actionable error and leave current data unchanged.
- Preserve a recoverable pre-restore version before applying a confirmed restore.

### BACKUP-03 — Version retention (later)

- Show the available backups with their creation time and format version.
- Keep at most the five most recent backups. Before removing the oldest, explain what will be
  removed and ask the user to confirm. Canceling leaves existing backups unchanged.

### PERF-01 — Optimized release build (r1.1)

- Enable code and resource optimization (R8) for the Android release build. Google Play currently
  rates the app's code optimization as Low.
- Test the optimized build itself, including blocking a call and loading rules saved by the previous
  version, before releasing it.

### SCALE-01 — Very large number ranges

- Android must match inclusive numeric ranges directly from their endpoints and must never expand
  the covered numbers into a list.
- iOS must reject ranges exceeding its supported CallKit expansion limit before saving or loading
  them, with a clear explanation that the user must narrow the range.
- A regex over a broad interval must not be presented as a workaround when the platform still
  requires the interval's candidate numbers to be expanded.

### RELEASE-01 — V1 tag and Play upload

- A Git tag such as `r1.0` triggers a signed Android App Bundle build with the same `versionName`.
- Keep Play's `versionCode` as a monotonically increasing integer.
- The workflow produces an AAB artifact only; a person reviews and uploads it to Play Console.
  Pushing a tag must never automatically publish a Play release.
- Reject malformed tags and labels outside the supported `rX.Y` form, where each numeric component
  is from 0 through 99.

### BUILD-DL-01 — Download Android and iOS build artifacts

- Provide a PowerShell script that downloads the latest unexpired Android debug APK and signed iOS
  IPA artifacts from `main` into a user-accessible downloads folder.
- The Android debug APK is for local testing and must not be confused with the signed Play release
  AAB.
- The iOS Release workflow must retain the signed IPA as a GitHub Actions artifact and continue its
  separate TestFlight upload.
- The repository is public; disclose that the signed IPA artifact is publicly downloadable.
- Report missing artifacts or authentication failures explicitly. Require GitHub CLI authentication.

### PLAY-01 — New personal account testing and production access

- Create the Play app entry as **Solace** with application ID `io.github.dhineshrozario.xcalls`.
- For this new personal developer account, publish to Closed testing before applying for production.
- Keep at least 12 testers opted in continuously for 14 consecutive days, then apply for production
  access in Play Console and answer its readiness questions.
- Do not claim production availability until Google grants production access and approves the release.

### STORE-01 — Accurate store disclosures

- Before release, verify the implementation and make the Play Store privacy policy and Data safety
  answers match actual V1 behavior, including contacts access, local call screening, call history,
  automatic-backup exclusions, and actual storage protections. Do not claim encryption or backup
  features before they are implemented.
- Before releasing account-based backup, update the privacy policy, Data safety answers, store
  description, and rating answers. The current "no account" and "data stays on your phone" wording
  will no longer be accurate for users who turn backup on.

### SUPPORT-01 — Customer thank-you and feedback email

- Provide a reusable thank-you email signed by Dhinesh Rozario for Solace.
- Invite customers to report app issues with reproduction steps and device details, and to share
  general feedback.
- Avoid soliciting real phone numbers or other private call data unless essential to investigate an
  issue.

### REPO-01 — Protected Git contribution process

- Keep repository permissions and rulesets as directed by the owner. The branch and tag rulesets
  are currently disabled.
- Do not push directly to `main`, even while rulesets are disabled. New contributors use a feature
  branch and pull request.
- Use verified signed commits and linear history; do not include merge commits in contribution
  branches.
- Run the required code-scanning and coverage checks before merging through GitHub's approved
  UI/API flow; do not assume GitHub enforces these checks while rulesets are disabled.

## User acceptance scenarios

Scenarios 1–7 and 22–27 define r2.0 behavior, and 9–14 define the later backup feature. None of them
are V1 `r1.0` release gates.

1. **Pause protection:** Given protection is on and an incoming number matches an active rule, when
   the user turns protection off, that call is allowed. Rules remain present. Turning
   protection on again restores matching behavior.
2. **Missing Android role:** Given global protection is on but Android's call-screening role has
   been removed in system settings, the app reports protection as unavailable and offers the
   supported role request. It does not show a false active state.
3. **Deactivate one rule:** Given an active matching rule, when the user deactivates it, the rule
   remains visible but calls matching only that rule are allowed. The number tester also reports
   that it is not blocked by that inactive rule.
4. **Upgrade existing rules:** Given a user upgrades with saved rules, every previously active rule
   remains active unless the user changes it.
5. **Choose multiple regions:** Given first-run setup, the user can select and save more than one
   region, see the associated calling codes, and later change the selection.
6. **Normalize numbers:** Given selected regions, an explicit `+` international number is
   interpreted as written. An unprefixed number is interpreted consistently with the selected
   region scope in rule entry, screening, and number testing.
7. **No ambiguous rule surprises:** Given more than one selected region, saving an unprefixed rule
   requires choosing its region, and the rule shows it. Changing region settings does not silently
   rewrite saved rules.
8. **No automatic upload:** Given rules and call activity exist, using Solace normally produces no
   network request containing that data. Android automatic backup/device transfer does not copy
   Solace's private data to another device.
9. **Optional sign-in:** Given a user who never signs in, every call-blocking feature works and no
   backup is created or uploaded.
10. **Restore preview and cancel:** Given a valid selected backup, the app previews its metadata and
    configuration. Canceling leaves current configuration unchanged.
11. **Restore valid backup:** Given a valid, supported backup for this account, after preview and
    confirmation the selected configuration is restored atomically and the prior configuration is
    recoverable.
12. **Reject unsafe restore:** Given a corrupt, unsupported, tampered, or different-account backup,
    the app explains the failure and leaves current configuration unchanged.
13. **Same-account recovery:** Given a new phone or a reinstall, signing in with the same Google
    account lets the user restore their backup. A different account cannot read it.
14. **Five-version limit:** Given five backups exist, creating another prompts the user that the
    oldest will be removed. Confirming retains the five newest; canceling preserves all five.
15. **Store disclosures:** Before production release, the privacy policy and Play Console
    declarations accurately describe the implemented behavior and do not promise unverified
    protections.
16. **Billion-number range:** The rule `+91 70000 00000` through `+91 79999 99999` matches its
    endpoints and an interior number on Android without enumerating candidates. iOS rejects the
    same range before expansion and explains that it exceeds the supported range size.
17. **Tagged Play bundle:** Pushing `r1.0` builds a signed AAB whose Android version name is `r1.0`
    and whose integer version code increases. The user manually uploads the artifact in Play
    Console; malformed tags do not produce a release bundle.
18. **New personal Play account:** Given the account has not yet received production access, when
    Solace is uploaded, it is released to Closed testing first. At least 12 testers stay opted in
    continuously for 14 days before the developer applies for production access.
19. **Customer feedback:** Given a customer receives the Solace thank-you email, they can report an
    issue with reproduction details or send general feedback without being asked to include real
    call numbers.
20. **Protected contribution:** Given a new contributor proposes a change, it is submitted through
    the approved PR process with verified signatures, linear history, and required checks; branch
    protections and permissions remain unchanged.
21. **Build downloads:** Given unexpired Android and iOS artifacts exist from `main`, running the
    PowerShell downloader saves the debug APK and signed IPA to separate local folders. If no iOS
    artifact exists yet, it reports that clearly without discarding the downloaded Android APK.
22. **Settings can be changed:** Given any setting was chosen earlier, the user can open settings and
    change it, and the next incoming call follows the new value.
23. **Silence unknown callers:** Given the option is on, a call from a number that is not in contacts
    and matches no rule does not ring, stays in the phone's call log, and shows as silenced in
    activity. A saved contact still rings.
24. **Always allow:** Given a number on the always-allow list that also matches an active rule, the
    call rings.
25. **Hidden number:** Given hidden numbers are set to block, a call with no visible number is
    rejected. Set to ring, it rings.
26. **Edit a rule:** Given a saved rule, editing and saving it changes which numbers it matches.
    Canceling leaves it unchanged.
27. **Starts with:** Given a "starts with 0845" rule in the UK region, `0845 123 4567` is blocked and
    `0846 123 4567` is not.

## Decisions and verification still required

- **Backup location:** Compare the user's own Google Drive app-data folder, which needs no Solace
  server, with a Solace-operated service, which would bring running costs, security duties, and
  account-deletion obligations.
- **Backup key:** Decide how the encryption key is created and recovered so that only the same account
  can restore. State honestly who could technically read a backup under the chosen design. Consider
  an optional password for stronger protection.
- **Google sign-in setup:** Confirm the required Google Cloud project, consent screen, minimum
  permissions, and any Google verification.
- **Policy impact:** Confirm the Google Play account-deletion, Data safety, and privacy policy
  requirements, and the effect of adding internet access to an app that has none today.
- **Lost account:** Decide what the user is told if they lose access to their Google account.
- **iPhone:** Decide whether Google-account backup is also needed on iOS.
- **Security verification:** Review encryption, key lifecycle, backup format, sign-in handling, and
  rejection of other-account restores before marking PRIV/BACKUP requirements complete.
