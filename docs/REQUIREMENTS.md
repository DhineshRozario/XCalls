# Solace requirements

What Solace must do, and how to check it. [PLAN.md](PLAN.md) shows what is done and what comes next, and
[LOW_LEVEL_DESIGN.md](LOW_LEVEL_DESIGN.md) explains how it works. The IDs are used in all three. V1 means
release r1.0.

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

### ABOUT-01 — Version details (r2.0)

- Settings shows the installed version, its build number, and the date Solace was installed or last updated on this
  phone. All three come from Android, so they need no internet access and cannot be out of date.

### THEME-01 — Appearance (r2.1)

- Settings has an Appearance choice: Same as phone, Light or Dark.
- Same as phone is the default, also after an update from r2.0. It follows the phone's setting, including when the
  phone changes mode while Solace is open.
- Light and Dark win over the phone's setting inside Solace. They do not change the phone or other apps.
- The choice applies at once to every screen and is kept after a restart.

### CALL-01 — Unknown callers (r2.0)

- An unknown caller is a visible number that is not in the user's contacts and that no rule
  matches.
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
2. A rule that always rings matches: ring.
3. The caller is a saved contact and "apply rules to saved contacts" is off: ring.
4. An active rule matches: do what the rule says (RULE-03).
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

- Every rule has its own action, Block, Silence or Ring (ALLOW-01), chosen when adding or editing it. New rules start on
  Block, and rules from earlier versions stay on Block.
- The rule list shows each rule's action.
- If several rules match a call, Ring wins over Block, and Block over Silence. A matching rule always wins over the choice for
  unknown callers.
- **Block** in Activity makes the number's rule block, also if that rule silenced it.
- iOS rules can only block, because iOS does not let apps silence chosen numbers.

### RULE-02 — "Starts with" rule (r2.0)

- The user can block numbers that start with given digits without writing a regular expression.
- Match prefixes directly; never expand them into a list of numbers. State clearly if iOS cannot
  support a prefix.

### ALLOW-01 — Always-allow list (r2.0)

- "Ring" is the third action of a rule (RULE-03), next to Block and Silence. Any rule type can use it, and it
  is added, edited, turned off and deleted like every other rule. There is no separate list.
- A number that such a rule matches always rings, even when another rule matches or unknown callers are
  silenced or blocked.
- A blocked or silenced call in Activity offers **Always ring**; a call that rang offers **Block**. The button
  is shown only if it would change something.
- iOS has no such rule yet.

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
- r1.0 saved a country code only if the user changed it. Without one, saved rules follow the first region the
  user chooses, and the screen says so before saving.
- One region is the main region. A call that arrives without a country code belongs to it.
- Where people leave out the leading 0, such as in India, a number of the usual length without it is
  national. This also applies to rules saved before r2.0, which could not match such a call.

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
- Before Android asks for Contacts access, Solace explains what it is for and that contacts stay on the phone.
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
- **Backup (later):** A backup contains configuration only: rules, active states, settings, selected regions, and format metadata. Exclude call activity, contacts, device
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

### PERF-01 — Optimized release build (r2.0)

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

### STORE-01 — Accurate store disclosures

- Before release, verify the implementation and make the Play Store privacy policy and Data safety
  answers match actual V1 behavior, including contacts access, local call screening, call history,
  automatic-backup exclusions, and actual storage protections. Do not claim encryption or backup
  features before they are implemented.
- Before releasing account-based backup, update the privacy policy, Data safety answers, store
  description, and rating answers. The current "no account" and "data stays on your phone" wording
  will no longer be accurate for users who turn backup on.

## User acceptance scenarios

Scenarios 1–7 and 19–24 define r2.0 behavior, and 9–14 define the later backup feature. None of them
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
19. **Settings can be changed:** Given any setting was chosen earlier, the user can open settings and
    change it, and the next incoming call follows the new value.
20. **Silence unknown callers:** Given the option is on, a call from a number that is not in contacts
    and matches no rule does not ring, stays in the phone's call log, and shows as silenced in
    activity. A saved contact still rings.
21. **Always allow:** Given a number with a rule that always rings, and another active rule that blocks it, the
    call rings.
22. **Hidden number:** Given hidden numbers are set to block, a call with no visible number is
    rejected. Set to ring, it rings.
23. **Edit a rule:** Given a saved rule, editing and saving it changes which numbers it matches.
    Canceling leaves it unchanged.
24. **Starts with:** Given a "starts with 0845" rule in the UK region, `0845 123 4567` is blocked and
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
