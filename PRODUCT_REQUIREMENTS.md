# XCalls product requirements

**Status:** XCalls V1 is built; Google Play release setup is in progress
**Last updated:** 24 December 2026
**Scope:** Branding and app identities apply to Android and iOS; functional requirements are
Android-first unless separately agreed.

This document tracks accepted product requirements and user acceptance criteria. A requirement
marked **Pending** is not a claim that the behavior already exists. Keep implementation status,
verification evidence, and release blockers current here. Do not publish privacy claims for controls
that have not been implemented and checked.

## Requirement status

| ID | Requirement | Status | Remaining action |
| --- | --- | --- | --- |
| BRAND-01 | XCalls branding and pre-release app identifiers | **Done** | Android build/tests and iOS CI passed; repository and local checkout use XCalls |
| CTRL-01 | Global protection pause and resume | **Pending** | Implement and test; not part of the current Play candidate |
| CTRL-02 | Activate or deactivate individual rules | **Pending** | Implement and test; not part of the current Play candidate |
| REGION-01 | Select one or more default regions | **Pending** | Decide rule scope and implement; not part of the current Play candidate |
| PRIV-01 | Keep app data local and encrypted | **In progress** | Android backup and device transfer are disabled; implement and verify encryption at rest |
| PRIV-02 | XCalls does not upload or automatically sync app data | **In progress** | Policy updated; finish the privacy/data-flow audit before production declarations |
| BACKUP-01 | User-controlled configuration export and restore | **Pending** | Implement after resolving same-device recovery design |
| BACKUP-02 | Preview and safely validate before restoring | **Pending** | Depends on BACKUP-01 |
| BACKUP-03 | Device-bound recovery and version retention | **Pending** | Resolve key recovery and factory-reset behavior first |
| SCALE-01 | Efficient handling of very large number ranges | **In progress** | Android tests and iOS CI pass; complete release-device verification |
| RELEASE-01 | Build a signed V1 AAB from a version tag for manual Play upload | **In progress** | Add signing secrets, then build and upload the AAB to Closed testing |
| PLAY-01 | Complete new-personal-account testing and request production access | **In progress** | Account verification is pending; then create app entry and run the required closed test |
| STORE-01 | Store disclosures match verified behavior | **In progress** | Policy is public; enter its URL and finish Play Console declarations |
| SUPPORT-01 | Provide a customer thank-you and feedback email template | **Done** | Reusable template: `store/SUPPORT_EMAIL.md` |

## Current action order

| Order | Action | Status |
| --- | --- | --- |
| 1 | Rename the product, repository, local checkout, and Android/iOS identities to XCalls / `xcalls` | **Done** |
| 2 | Implement and test the one-billion-number `+91 7xxxxxxxxx` range behavior | **In progress** — automated tests pass; release-device checks remain |
| 3 | Disable Android app-data cloud backup and device transfer; align privacy wording | **Done** — Android manifest/resources and policy updated |
| 4 | Complete Google Play developer verification and create the XCalls app entry | **In progress** — account verification pending |
| 5 | Publish the privacy policy and configure upload signing secrets in GitHub | **In progress** — public policy URL is available; secrets have not been added |
| 6 | Build `r1.0` signed AAB and upload it to Closed testing | **Pending** — do not tag until steps 4–5 are complete |
| 7 | Keep 12 testers opted in for 14 consecutive days, then apply for production access | **Pending** |

## Current Play release state

- Developer account: new personal account created; Google verification is pending.
- Play app entry: not created yet; wait for account verification.
- Signing: the four `ANDROID_*` GitHub Actions secrets are not configured.
- Privacy policy: public at
  `https://github.com/DhineshRozario/XCalls/blob/main/store/PRIVACY.md`; contact email is
  `contactdrexpo@gmail.com`.
- Release tag and artifact: `r1.0` has not been tagged; no signed release AAB has been produced.
- Track: Closed testing must precede production for this new personal account. Google requires at
  least 12 testers to remain opted in continuously for 14 days before applying for production access.
- Validation: local Android unit tests/build passed; GitHub Android build passed for commit
  `5117bca`; its E2E job was still running when this tracker was updated. iOS CI passed on the
  previous release commit.

The GitHub repository is named `DhineshRozario/XCalls`. Local clone directories are user-selected
and are independent of the app and repository identities.
The old `io.github.dhineshrozario.noring` installation is a different app identity and its data will
not migrate automatically to XCalls.

## Functional requirements

### BRAND-01 — Product brand and discoverability wording

- Use **XCalls** as the user-facing brand and lowercase `xcalls` in Android package and iOS bundle
  identifiers.
- Describe the core use case with phrases such as "block calls by number, range, or pattern" in
  store metadata. Use only tag/category options the relevant store actually provides.
- Use `DhineshRozario/XCalls` as the GitHub repository name and URL.
- Complete identifier changes before creating the first Play Store or App Store release; changing
  identifiers after publication creates a different app and cannot update the existing listing.
- Make clear that current NoRing installs are separate apps and their rules/settings are not
  automatically migrated.

### CTRL-01 — Global protection pause and resume

- Provide a clear global protection control in the Android app.
- Turning protection off immediately causes XCalls to allow all incoming calls, regardless of
  matching rules. It preserves the user's rules and settings.
- Turning protection back on resumes rule-based screening. If Android's call-screening role is
  missing, explain that and request the role using Android's supported flow.
- Show the app's protection setting separately from whether Android currently grants the
  call-screening role. Do not imply protection is active when the role is absent.
- Do not remove the Android role merely because the user pauses protection; this avoids requiring
  another system-settings flow on resume.

### CTRL-02 — Per-rule activation

- Each rule can be activated or deactivated without deleting it.
- An inactive rule never blocks a call and is excluded from the app's number-test result.
- A rule's active state is visible in the rules list and persists across app restarts.
- Existing rules are active by default when upgrading, so an update does not silently change
  blocking behavior.
- Effective blocking requires both global protection to be on and at least one active matching
  rule.

### REGION-01 — Select one or more default regions

- On first-run setup, let the user select one or more default country/regions and show their
  country calling codes. The user can change the selection later in settings.
- A device-region suggestion may be offered, but the user confirms the selection; do not rely
  silently on SIM, locale, or network information.
- A number with an explicit international prefix takes precedence over the selected defaults.
- For numbers without an international prefix, normalization and matching use the selected
  region(s), consistently in rule entry, call screening, and the in-app number tester.
- When an unprefixed rule has different meanings across selected regions, show its region scope
  before saving. Existing rules must not be silently reinterpreted when the selected regions
  change.

### PRIV-01 — Local, encrypted app data

- Keep rules, rule activation states, selected regions, configuration, and locally recorded call
  activity on the device. Encrypt sensitive app data at rest using a device-bound key protected by
  Android Keystore or an equally strong Android-supported mechanism.
- Do not put decryption keys in exported files, app backups, cloud storage, or XCalls-operated
  services.
- Disable Android automatic cloud backup and device-to-device app-data transfer for XCalls data.
  Only the explicit user-directed export flow in BACKUP-01 may create a configuration backup.
- XCalls must not require an account.

### PRIV-02 — XCalls does not upload or automatically sync app data

- XCalls must not send rules, selected regions, call numbers, call activity, contacts, or backup
  contents to an XCalls server or any analytics, advertising, crash-reporting, or synchronization
  service.
- Do not add network-capable third-party SDKs that collect app or call data.
- XCalls must not scan for backup files, sync them in the background, or access files other than
  those the user selects through Android's document picker.
- If the user explicitly selects a cloud-backed document provider for an export or import, explain
  that the provider may store or sync the selected file. The provider's transfer is user-directed;
  XCalls must not implement its own cloud upload or sync.
- A backup contains configuration only: rules, active states, selected regions, and the backup
  format metadata. Do not include call activity, contacts, device identifiers, or Android
  permission state.

### BACKUP-01 — User-controlled configuration export and restore

- Let the user explicitly export configuration to a location chosen with Android's system document
  picker. Do not choose a network location or upload anything on the user's behalf.
- Let the user explicitly select a backup file to restore with Android's document picker. Request
  access only to that selected file; do not request broad storage access or search the device.
- Encrypt and integrity-protect backup contents. Bind them to the originating device so they cannot
  be restored on a different phone.
- Provide a recovery path for restoring on the same phone after reinstalling XCalls, without an
  XCalls account or server and without weakening the other-device restriction.
- Explain that selecting a cloud-backed provider may let that provider sync the exported file.

### BACKUP-02 — Preview and safe restore

- Before changing current configuration, show a local preview of the selected backup, including its
  creation time, format version, selected regions, and the rules that would be restored.
- The user can cancel from the preview without changing anything.
- Verify device binding, integrity, and supported format version before offering confirmation.
- Confirming restore replaces configuration as one atomic operation. On an invalid, corrupt,
  incompatible, or wrong-device backup, show an actionable error and leave current data unchanged.
- Preserve a recoverable pre-restore version before applying a confirmed restore.

### BACKUP-03 — Version retention

- Version backup snapshots and expose their creation time and format version in the local backup
  history.
- XCalls-managed history retains at most the five most recent versions.
- Before creating a sixth version and removing the oldest managed version, explain what will be
  removed and ask the user to confirm. Canceling leaves existing versions and configuration
  unchanged.
- Never silently delete a managed version. Users may keep exported files outside XCalls using a
  location they choose.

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

### PLAY-01 — New personal account testing and production access

- Create the Play app entry with application ID `io.github.dhineshrozario.xcalls`.
- For this new personal developer account, publish to Closed testing before applying for production.
- Keep at least 12 testers opted in continuously for 14 consecutive days, then apply for production
  access in Play Console and answer its readiness questions.
- Do not claim production availability until Google grants production access and approves the release.

### STORE-01 — Accurate store disclosures

- Before release, verify the implementation and make the Play Store privacy policy and Data safety
  answers match actual behavior, including contacts access, local call screening, encryption,
  automatic-backup exclusions, and the explicitly user-selected file-provider flow.
- Do not claim that data is never transferred by any provider if the user chooses a cloud-backed
  destination. Distinguish XCalls' lack of uploads/sync from the provider's handling of a file
  selected by the user.

### SUPPORT-01 — Customer thank-you and feedback email

- Provide a reusable thank-you email signed by Dhinesh Rozario for XCalls.
- Invite customers to report app issues with reproduction steps and device details, and to share
  general feedback.
- Avoid soliciting real phone numbers or other private call data unless essential to investigate an
  issue.

## User acceptance scenarios

1. **Pause protection:** Given protection is on and an incoming number matches an active rule, when
   the user turns global protection off, that call is allowed. Rules remain present. Turning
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
7. **No ambiguous rule surprises:** Given an unprefixed rule that can mean different numbers in
   multiple selected regions, the app shows the regions the rule will affect before saving.
   Changing region settings does not silently rewrite saved rules.
8. **No automatic upload:** Given rules and call activity exist, using XCalls normally produces no
   network request containing that data. Android automatic backup/device transfer does not copy
   XCalls' private data to another device.
9. **Explicit export:** Given the user requests an export, the system picker lets them choose a
   destination. Canceling creates no export. If the chosen provider may sync files, XCalls explains
   this before writing the backup.
10. **Restore preview and cancel:** Given a valid selected backup, the app previews its metadata and
    configuration. Canceling leaves current configuration unchanged.
11. **Restore valid backup:** Given a valid, supported backup for this device, after preview and
    confirmation the selected configuration is restored atomically and the prior configuration is
    recoverable.
12. **Reject unsafe restore:** Given a corrupt, unsupported, tampered, or different-device backup,
    the app explains the failure and leaves current configuration unchanged.
13. **Same-device recovery:** Given XCalls has been reinstalled on the same phone, the user can
    complete the documented local recovery flow and restore a valid backup without contacting a
    XCalls service.
14. **Five-version limit:** Given five managed versions exist, creating another prompts the user
    that the oldest version will be removed. Confirming retains the five newest; canceling preserves
    all five existing versions.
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
    XCalls is uploaded, it is released to Closed testing first. At least 12 testers stay opted in
    continuously for 14 days before the developer applies for production access.
19. **Customer feedback:** Given a customer receives the XCalls thank-you email, they can report an
    issue with reproduction details or send general feedback without being asked to include real
    call numbers.

## Decisions and verification still required

- **Multiple-region rule scope:** Decide whether an unprefixed rule applies to every selected region
  or the user selects a region for that rule. The UI must make the resulting scope explicit either
  way.
- **Same-device recovery security:** Validate how Android can securely recover the device-bound
  decryption capability after app reinstall without a server, exportable device key, or
  cross-device restore. Do not ship a weaker substitute silently.
- **Factory reset:** Confirm whether recovery after a factory reset is required. A reset may destroy
  device-local cryptographic keys; if recovery cannot preserve device binding, explain the
  limitation before export.
- **Security verification:** Review encryption, key lifecycle, backup format, file-provider
  interaction, and rejection of other-device restores before marking PRIV/BACKUP requirements
  complete.
