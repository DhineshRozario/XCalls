# Solace requirements and plan

The one place for what Solace must do, what comes next, and what was decided and why.
[LOW_LEVEL_DESIGN.md](LOW_LEVEL_DESIGN.md) explains how it works. V1 means release r1.0.

[Main goal](#main-goal) · [Status](#status) · [Release plan](#release-plan) · [Requirements](#functional-requirements) ·
[Acceptance](#user-acceptance-scenarios) · [Ideas](#ideas-from-similar-apps) · [Decisions](#decisions) · [Open decisions](#open-decisions)

## Main goal

Every feature is checked against this one.

- Calls that the user does not want never ring, at any hour. Solace stops them and never answers.
- The people who matter still ring.
- The caller hears what the carrier plays: usually "user busy", or voicemail if it is set up.

## Status

Updated 31 December 2026. **Done**: built and tested. **In progress**: being worked on now. **Pending**: agreed, not started.
**To decide**: waits for the owner. **Later**: no date.

| Item | What | Status |
|---|---|---|
| r1.0 to r2.3 | Everything in those releases | Done |
| Closed test | r2.3 with the testers. They need to stay 14 days in a row | In progress |
| This plan | Requirements for r2.4 to r2.6 and the website | In progress |
| ACT-01 | Activity: numbers always fit, also with large text | Done, r2.4: phone tests pass on Android 10 and 14. In the internal test since 31 Dec 2026 |
| ACT-02 | Activity: tap or long press for all actions, such as save contact, exception, rule | Done, r2.4: phone tests pass on Android 10 and 14. In the internal test since 31 Dec 2026 |
| ACT-03 | Activity: days, filters and the reason | Done, r2.4: phone tests pass on Android 10 and 14. In the internal test since 31 Dec 2026 |
| HOME-03 | Widgets without empty space, in several kinds | Done, r2.4: phone tests pass on Android 10 and 14. In the internal test since 31 Dec 2026 |
| HOME-04 | Choose what a widget shows | Done, r2.4: phone tests pass on Android 10 and 14. In the internal test since 31 Dec 2026 |
| UX-01 | Every screen looked at again, with large text | In progress, r2.4: large text and search are done. New order of Rules and Settings: pictures are drawn, waits for a choice |
| WEB-10 | Website: one page, the same menu everywhere | Done |
| WEB-11 | Website: tabs like in the app | Done. Design B |
| IDEA-01 to IDEA-07 | The best ideas from similar apps | To decide, r2.6 |
| LEGAL-01 | India's rules for call-blocking apps | Confirmed. Done, r2.4. In the internal test since 31 Dec 2026 |
| LEGAL-02 | Rules in other countries | Decided: the same four limits everywhere |
| LEGAL-03 | Google Play's rule for access to contacts | Answers for the form are drafted. Pending, with A17 |
| LEGAL-04 | Terms of service on the website, for the store page | The page is made. Then add its address in Play Console |
| A17-01 to A17-05 | Made for Android 17 | Planned, r2.8 |
| APPTRIAL-01 to 05 | Trial: calls in WhatsApp and other apps | To decide, r2.7 |
| APP-01 to APP-05 | Calls in other apps | Waits for the trial |
| BACKUP-01 to 03 | Backup to the user's Google account | Pending, r3.0 |
| 1.0.0 | First official release | Pending, not before 12 January 2027 |
| LANG, WORLD | More languages and countries | Order decided, work comes later |
| VOICE-01 to 03 | Voicemail | Later |
| IOS-01 | iPhone: rules, exceptions, regions, number test, settings | In progress: being built and tested |
| IOS-02 to IOS-04 | iPhone: certain hours, widget and shortcuts, App Store | Planned |
| VIDEO-01, SPEED-04 | Video, older update test | Later |

## Release plan

New versions go only to the internal test, so that the owner can try them. Nothing goes to other testers or to production
unless the owner says so for that version.


| Release | Contents | State |
|---|---|---|
| **r1.0** | Block a number, a range or a pattern. Activity and number test | Released to testers |
| **r2.0** | Settings, silence or block per rule, "starts with", unknown and hidden callers, regions, encryption, notifications, update reminder | Released to testers |
| **r2.1** | Exceptions, country rules, certain hours, light or dark, collapsible sections, help page | Released to testers |
| **r2.2** | Shortcuts, widget, links to the website | Released to testers with r2.3 |
| **r2.3** | Schedules: days and hours with a name, for any rule | Released to testers |
| **r2.4** | A better Activity tab, widgets that can be chosen, clearer screens | In the internal test since 31 Dec 2026 (build 10) |
| **r2.5** | Widgets: a picture of each kind, and help when the home screen does not add one | In the internal test since 31 Dec 2026 (build 11) |
| **r2.6** | The chosen ideas from similar apps | To decide, internal test only |
| **r2.7** | Calls in other apps, such as WhatsApp and Messenger | A trial comes first, internal test only |
| **r2.8** | Made for Android 17, with Google's form for access to contacts | Planned, after 1.0.0, internal test first |
| **r3.0** | Optional backup to the user's own Google account | Planned, internal test only |
| **1.0.0** | The first official release: the newest version that testers have approved when Google opens production | Production |
| **Languages** | Texts in more languages, number rules for more countries | Last, after all other features |
| **iPhone 0.1** | Rules, exceptions, regions, number test and settings, like on Android (IOS-01) | In progress, only for the owner's own iPhone |
| **iPhone, later** | Certain hours, widget and shortcuts, then TestFlight and the App Store | Planned |
| **Voicemail** | Voicemail for blocked callers | Later, no date |

### r2.2: for testers

- [x] HOME-01: shortcuts on the launcher icon
- [x] HOME-02: home screen widget, with a switch and four actions
- [x] WEB-09: the privacy policy and licences open on the website, and Settings has a **Contact us** link
- [ ] Testers use it for some days in the closed test

### 1.0.0: the first official release

- [ ] Problems found by testers are fixed, and the last test version is the same code as 1.0.0
- [ ] New store screenshots and description
- [ ] Google gives production access. It needs 12 testers for 14 days in a row, so not before 12 January 2027
- [ ] On that day: remove the "closed test" notes and the version marks from the README, help and website. Nobody new has
  used an older version
- [ ] Start with a part of the users, and raise it when no problems are reported

- [ ] On real phones: a blocked, a silenced and a hidden call, a saved contact, two SIMs, a rule for certain hours
- [ ] On real phones: saved rules still open after a restart and an update
- [ ] Every screen in dark mode, with TalkBack, and with the largest text size

### r2.3: schedules

- [x] TIME-02: schedules with days, hours and a switch, for rules, unknown callers and hidden numbers
- [x] TIME-03: the number test answers for any day and time
- [x] Tried on a real phone
- [ ] Used by testers for some days

### r2.7: calls in other apps

Not started. Nothing is built for release before the trial has answers. What is possible, and why, is in [APP-01](#app-01--calls-in-other-apps-planned).

Step 1, trial on real phones, with a test version that is not published:

- [ ] APPTRIAL-01: does pressing the app's own Decline button from Solace end the call, on Android 10 and on the newest
  Android, with the screen on, off and locked
- [ ] APPTRIAL-02: how long the phone rings before that
- [ ] APPTRIAL-03: what the notification says about the caller: a saved contact, a number that is not saved, a group call, a
  video call
- [ ] APPTRIAL-04: the same for WhatsApp, WhatsApp Business, Messenger, Telegram, Signal and Viber. The result is a list of apps
  that work
- [ ] APPTRIAL-05: can a single call be silenced without muting the whole phone
- [ ] Decision: go on, only for the apps that work, or stop

Step 2, the feature:

- [ ] APP-01 to APP-05
- [ ] A small test app that shows call notifications like these apps do, for the automatic tests on Android 10 and 14

Step 3, before it goes to anyone:

- [ ] Privacy policy, store answers, store description and help page say what notification access is used for
- [ ] The current Google Play rules for notification access are checked again

### r3.0: backup

- [ ] BACKUP-01: link a Google account, back up the rules and settings encrypted, unlink, delete backups
- [ ] BACKUP-02: preview, then restore
- [ ] BACKUP-03: keep the five newest backups
- [ ] Privacy policy and store answers are updated before the release, because this needs internet access

### Languages

- [ ] LANG-01: all texts in resource files, with correct plurals
- [ ] LANG-02: follow the phone's language, or choose another one for Solace
- [ ] LANG-03: Hindi, Spanish, Brazilian Portuguese, Indonesian and Tamil, in this order. Each is checked by a native
  speaker, above all the warnings about missed calls. Without one, that language waits and the next one goes first
- [ ] LANG-05: then Arabic, French, Vietnamese and Telugu, in an order that follows where Solace is really installed by then
- [ ] LANG-04: right-to-left layout. Phone numbers and patterns stay left to right
- [ ] WORLD-01: number rules of more countries, such as Russia, Mexico and Brazil
- [ ] WORLD-02: store page and privacy policy in those languages

### Later

- [ ] iPhone: finish the code on the branch `archive/ios-r2`. iOS cannot silence a single number for an app, and wants every
  blocked number listed in advance
- [ ] Voicemail for blocked callers, not before the owner asks for it again:
  - [ ] VOICE-01: trial on real SIMs: does a call that Solace blocks reach the carrier's voicemail, and what does it cost
  - [ ] VOICE-02: "Voicemail for blocked callers" in Settings explains it, warns about the cost and opens the phone's own
    call-forwarding settings. Off by default
  - [ ] VOICE-03: "Call back" and "Open voicemail" on a blocked call in Activity
- [ ] VIDEO-01: a short product video and a guide, with sample numbers only
- [ ] SPEED-04: remove the test that updates from r1.0, once nobody uses r1.0

## Functional requirements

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

### HELP-01 — Help page (r2.1)

- A public web page explains the setup, which rule fits which unwanted calls, and what to check if something does not work.
  It marks what is new in the latest version, because users can have an older one.
- "Help" in Settings opens it in the browser. The address never changes; if the page moves, a redirect stays there.

### THEME-01 — Appearance (r2.1)

- Settings has an Appearance choice: Phone, Light or Dark.
- Phone is the default, also after an update from r2.0. It follows the phone's setting, including when the
  phone changes mode while Solace is open.
- Light and Dark win over the phone's setting inside Solace. They do not change the phone or other apps.
- The choice applies at once to every screen and is kept after a restart.

### THEME-02 — Collapsible sections (r2.1)

- While protection is on, its card is one line with the switch. A touch opens or closes the explanation. While protection
  is off, the explanation always shows.
- The rules, other callers, exceptions, favourites and groups, and each part of Settings collapse and open with a touch on
  their heading. The heading keeps the number of rules or exceptions. The choice is remembered.
- An arrow marks everything that collapses, also a repeated caller in Activity. A cross removes a card for good.
- The notice about Contacts access (PERM-02) has both.

### HOME-01 — Shortcuts on the icon (r2.2)

- A long press on the Solace icon offers Add rule, Add exception, Test a number and Activity. Launchers show at most four.
- Each opens its form or tab at once. On a new phone, the first question about the region comes before it.
- Turning the phone, or coming back from the recent apps, does not open the form again.
- No shortcut changes anything by itself.

### HOME-02 — Home screen widget (r2.2)

- It shows the Solace icon and whether calls are really being checked: protection on, and the Android role held. Words and
  the position of the switch say so, not only a colour.
- While protection is on, it shows when a call was last blocked or silenced, never a number or a name.
- Its switch turns protection on or off at once. While the role is missing or the saved data cannot be opened, there is a
  warning sign in its place, and a touch opens Solace.
- While it is high enough, it has the same four actions as the icon.
- A touch anywhere else opens Solace. Solace is never open twice, whether it is opened from the icon, the widget or a
  notification, so Back leaves it at once.
- It follows the phone's light or dark mode, and is updated after every stopped call and every change in Solace. A role taken
  away in Android's settings shows within about an hour, because Android does not tell the app.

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

### Call decision order (r2.1)

Apply the first step that matches:

1. Protection is off: ring.
2. The number is hidden: use the hidden-number setting, or ring outside its schedules.
3. An active exception matches: do what the exception says (EXCEPT-01).
4. The caller is in a chosen contact group, or is a favourite while "favourites always ring" is on: ring
   (EXCEPT-03, EXCEPT-04).
5. The caller is a saved contact and "apply rules to saved contacts" is off: ring.
6. An active rule matches, at a time when it works (TIME-01, TIME-02): do what the rule says (RULE-03).
7. The caller is unknown: use the unknown-caller setting, or ring outside its schedules.
8. Otherwise: ring. If screening fails for any reason, let the call ring.

The number tester uses the same order and names the step that decided the result.

### UPDATE-01 — Update reminder (r2.0)

- When the user opens Solace and a newer version is on Google Play, offer: update, remind me
  tomorrow, or don't remind me. The app stays usable, whatever the user chooses.
- "Remind me tomorrow" asks again after a day. "Don't remind me" stops the automatic check until the
  user turns reminders back on in settings.
- A test shows the message over the Rules tab, taps all three answers, and keeps a picture for the
  website and the README.
- The user can check for an update from settings at any time.
- The Google Play Store app does the check. Solace itself still has no internet permission and sends
  no rules, numbers, contacts, or call history.

### CTRL-02 — Per-rule activation (r2.0)

- Each rule can be activated or deactivated without deleting it.
- An inactive rule never blocks a call and is excluded from the app's number-test result.
- A rule's active state is visible in the rules list and persists across app restarts. From r2.1, a rule or exception that
  has no effect because it is off is crossed out. That includes every exception while the whole list is off.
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
- If several rules match a call, Block wins over Silence. Exceptions win over both (EXCEPT-01). A matching rule always wins over the choice for
  unknown callers.
- **Block** in Activity makes the number's rule block, also if that rule silenced it.

### RULE-02 — "Starts with" rule (r2.0)

- The user can block numbers that start with given digits without writing a regular expression.
- Match prefixes directly; never expand them into a list of numbers.

### COUNTRY-01 — Block a whole country (r2.1)

- The form for a rule or exception offers Country. The user's own regions are one tap away; others are found by name or code.
- It saves a "starts with" rule for the calling code, so existing rules such as "+91" are also shown as a country.
- Countries that share a code, such as the United States and Canada, are named together. For the main region, the form says
  that calls without a country code are included.
- The form says whether saved contacts in that country still ring.
- Android does not tell a call-blocking app which SIM a call is for, so Solace cannot block all calls to one SIM.

### TIME-01 — Rules for certain hours (r2.1)

- A rule works all day (the default, also for saved rules) or between two times of every day. The second time is not included.
  If it is earlier than the first, the rule works past midnight. Two equal times are refused.
- Outside its hours, a rule does nothing: other rules and settings decide.
- The phone's clock at the moment of the call counts, also after a change of the clock or time zone.
- The rule list shows the hours in the phone's 12 or 24-hour style. The number test says what happens now and at another time.
- Exceptions have no hours and win at any time. **Block** in Activity makes a rule for the number that works all day.

### TIME-02 — Schedules (r2.3)

- A schedule has a name, one or more days of the week, the whole day or two times, and its own switch. The Rules tab lists
  them. The form offers Night, Work and Weekend to start with; all of it can be changed.
- A rule works all day, during one or more schedules, or at its own hours (TIME-01). During any one of its schedules is
  enough. A new schedule can be made inside the rule form. Rules saved before r2.3 work as before.
- Changing a schedule changes it for everything that uses it.
- Hours past midnight belong to the day they start: Friday 22:00 to 09:00 ends on Saturday morning.
- A schedule that is off or deleted never makes a rule work all day. If a rule has no other schedule that is on, it does
  nothing and is crossed out. Deleting says so and offers Undo.
- Unknown callers and hidden numbers can use schedules too. At other times they ring.
- Exceptions have no schedules and win at any time.
- Settings has **Week starts on**: as on the phone (the default), Monday, Saturday or Sunday. It only changes the order in which
  days are shown, never when a rule works.

### TIME-03 — Test a number at another time (r2.3)

- If the time makes a difference, the number test can answer for any day and time, not only for now.

### ACT-01 — Activity: numbers always fit (r2.4)

- Why: the **Always ring** button is on the same line as the number and takes its room. With large text, the number breaks or
  is cut off.
- The number, or the contact's name, has the whole width of the card. Below it: blocked, silenced or allowed, then when, and
  how often. No button is beside the number.
- Numbers are written with spaces, as is usual in their country, so they are easier to read.
- At 200% text size, on a narrow phone, a number with 15 digits is complete: it may use two lines, but is never cut off.
- "Just now" instead of "0 minutes ago".
- A test takes pictures at normal and at the largest text size.

### ACT-02 — Activity: actions for a caller (r2.4)

- A tap or a long press on a caller opens the same sheet. A long press alone would be hard to find, and hard with a screen reader.
- The sheet shows the full number, every call with its time, and only the actions that make sense for this caller:
  - **Save as contact**: opens the phone's own contacts app with the number filled in, for a new or an existing contact. It
    needs no permission
  - **Always ring**: moves the number to the exceptions
  - **Block** or **Silence**: makes a rule for the number, or an exception where a rule would not be enough: inside a stronger
    rule or a wider exception, and for a saved contact
  - **More rules**: opens the rule form with the number filled in, to choose starts with, country or schedule first
  - **Call back**: opens the phone app with the number. Solace does not call by itself
  - **Copy number** and **Remove from Activity**
- If the number already is a rule or an exception, the sheet says so and offers to change it. Moving from one to the other never
  leaves both behind. Every change offers **Undo**.
- A hidden caller has no number, so only the choice for hidden numbers is offered.

### ACT-03 — Activity: find and understand calls (r2.4)

- Calls are listed under Today, Yesterday and the date. Filters: All, Blocked, Silenced, Allowed.
- Each call says why: the rule, exception or setting that decided. Calls saved by older versions show no reason.
- With Contacts access, saved contacts show their name.
- **Clear history** moves into a menu, so that it is not touched by accident, and asks first.

### HOME-03 — Widgets without empty space (r2.4)

- Why: the widget asks for two rows. On many phones two rows are nearly twice as high as its content, and the rest is empty.
- The content fills the space the home screen gives: larger buttons, or more of them, never an empty border. Checked with home
  screens of 4x5, 4x6 and 5x5.
- Three kinds, each with its own preview:
  - **Switch**: small, only the protection switch and its state
  - **Actions**: one row of buttons, chosen by the user
  - **Overview**: the switch, the last stopped call and buttons
- A widget that is already on a home screen keeps working after the update.

### HOME-04 — Choose what a widget shows (r2.4)

- When adding a widget, and later with a long press on it (Android 12 and newer), the user chooses:
  - the buttons, from Add rule, Add exception, Test a number, Activity, Settings
  - switches for a rule or schedule, such as "Night"
  - the look: as on the phone, light, dark or see-through
- On Android 10 and 11, the choice opens when the widget is added. **Home screen widgets** in Settings changes it later, on every
  Android version.
- **Home screen widgets** shows a picture of each kind, with an Add button. Found on a real phone with r2.4: some home screens do
  nothing when Solace asks them to add a widget. From r2.5, Solace notices this and explains how to add it by hand.
- Each widget has its own choices, up to eight buttons. If a chosen rule is deleted, its switch disappears from the widget.
- It still shows no whole phone number. A rule's switch shows the contact's name, the country, the first digits of a "starts with"
  rule, or the last three digits of a number.

### UX-01 — Every screen looked at again (r2.4)

- Each screen gets pictures at normal and largest text size, on a small and a large phone. What is cut off or crowded is fixed.
- **Rules** is the longest screen: protection, notices, rules, other callers and schedules. Proposal: rules first, and schedules
  and other callers as one line each that opens its own screen.
- **Settings** is one long list. Proposal: short groups that open their own screen, with the most used ones on top.
- With more than ten rules or exceptions, a search field appears.
- For larger changes, the owner sees pictures of the choices before anything is built.

### iPhone (IOS-01 to IOS-04)

The iPhone app follows the Android app: the same tabs, words, colours and way of reading numbers. What differs comes from iOS.
Android asks Solace about each call. An iPhone never does: Solace gives it a list of blocked numbers in advance, and iOS blocks
them by itself.

| Android | iPhone |
|---|---|
| Number, range, "starts with", pattern | Yes. All rules together can list up to 2,000,000 numbers, so at most 6 digits can be open |
| A whole country | Not possible: too many numbers |
| Block or silence | Block only. iOS has no silence for an app |
| Exceptions: a contact, number, range, start or pattern that rings | Yes. They take numbers off the list, so they can be as wide as the user wants |
| Saved contacts | They always ring. iOS decides that, and a rule cannot change it |
| Unknown and hidden callers | The iPhone's own settings do this. Solace says where |
| Certain hours and schedules | Not by itself. Planned with the Shortcuts app, which can change protection at a time of day (IOS-02) |
| Activity, notifications | Not possible: iOS does not tell the app about a call |
| Regions, number test, appearance, encryption | Yes |
| Widget and shortcuts on the icon | Planned (IOS-03) |
| Update reminder | Not needed: TestFlight and the App Store do this |

- **IOS-01:** everything marked yes. The Rules tab shows how many numbers the iPhone has taken over, so the user can see that the
  rules arrived. A rule that lists too many numbers is refused, with the reason.
- **IOS-02:** actions for the Shortcuts app: turn protection, or one rule, on or off. Try on a real iPhone first whether they run on time
  while the phone is locked.
- **IOS-03:** a widget with the protection switch, and shortcuts on the icon.
- **IOS-04:** TestFlight and the App Store. This needs a paid Apple developer account.
- The tests run on a simulated iPhone, which cannot receive calls. Only a real iPhone shows that a call is blocked.

### WEB-10 — One website, one kind of menu

- Why: Rules, Features and Privacy scroll on the home page, but Help, Contact and Screens open another page. The same menu does
  two different things.
- Proposal: one page. Help, Contact and Screens become parts of it, and every link in the menu moves to a part of this page.
- The addresses `help/`, `help/#schedules`, `contact/` and the others keep working and lead to the right part. Solace itself and
  emails that were already sent use them.
- The privacy policy, security page and licences stay pages of their own, linked at the end only. Google Play needs the address of
  the privacy policy.
- Text and pictures of a feature that is only in the internal test do not appear on the website until others can get it. The
  pictures stay at the version that testers have. Text for a new feature waits until that version goes to them.

### WEB-11 — Tabs like in the app

- The page looks and works like the app: tabs for Rules, Exceptions, Activity, Settings, Privacy and Help. A touch on a tab, a
  swipe or the arrow at the end shows the next part, without loading another page.
- Help is there once, as a tab. The bar at the top has only the name, Contact and Get started.
- In Rules, buttons for the five kinds of rule change the picture and the text next to it.
- Every tab has its own address, so a link can open it. Old addresses such as `help/#schedules` lead to the right tab and part.
- It works with a keyboard and a screen reader, without animations if the visitor's device asks for that. If scripts are off, all
  parts are shown below each other.
- Examples are general. No personal story behind the app is published.

### LEGAL-01 — India's rules for call-blocking apps (confirmed, before 1.0.0)

Read in the official texts of the regulator, TRAI, on 31 December 2026:
[the regulation of 18 September 2026](https://www.trai.gov.in/sites/default/files/2026-09/Regulation_18092026.pdf) (34A on page 12,
explained on page 51), [the press note](https://www.trai.gov.in/sites/default/files/2026-09/PR_No119of2026.pdf) (point x), and
[the clarification of 10 July 2026](https://www.trai.gov.in/sites/default/files/2026-07/PR_No91of2026.pdf).

- Rule 34A is for apps that let users **report spam**. They may not tag, block or filter calls from the series 140 (advertising),
  1600 (banks, finance and government) and 1601 (service calls of others), and must pass reports on to the operators.
- The same rule leaves everyone free to filter or block any call on their own phone for themselves, if it does not affect others.
- Solace has no spam reports, labels or shared lists, and only the user's own rules decide. So Solace as it is seems to fit.
  This is our reading, not legal advice.
- Confirmed on 31 December 2026:
  1. never add spam reports, labels or shared lists;
  2. never offer a ready-made or suggested rule for numbers of these series, also not in IDEA-05;
  3. show a hint in the form when a rule that blocks or silences covers 1600 or 1601 numbers in India: banks and government
     use them. The rule can still be saved. A rule for all of India covers them too;
  4. link to [the official Do Not Disturb register](https://trai.gov.in/preference-registration) for 140 calls. It shows in
     Settings, only with India among the regions. The website cannot know that, so it is not there.

### LEGAL-02 — Rules in other countries

What we found on 31 December 2026. It is not a complete legal check of every country, and not legal advice.

| Where | What we found | For Solace |
|---|---|---|
| United States, Canada, United Kingdom, Australia | The regulators themselves name call-blocking apps as a choice for consumers. Duties to block, and to let emergency calls through, are for phone companies | Fits |
| European Union | Privacy law decides. France's authority says it does not apply to the software if the user alone decides and [the maker cannot reach the data](https://cnil.fr/sites/cnil/files/2025-05/recommendation-mobiles-app.pdf) | Fits, as long as nothing leaves the phone. A backup (r3.0) needs a new look |
| Turkey, Kazakhstan | In 2018 they blocked apps that showed how other people had saved a number | Fits: Solace never uploads or shares contacts |
| South Africa | The regulator looked into a caller name app that collects contacts | Fits, for the same reason |
| Brazil | New rules make phone companies check who is calling. We found none for apps like Solace | Look again before Portuguese |
| Indonesia, Saudi Arabia, United Arab Emirates and others | No rule for call-blocking apps found. That does not prove that there is none | Look again before the language of that country |

Decided: one app for all countries, with four limits that also cover the strictest rules found:

1. No spam reports, labels, caller names from others, or shared lists.
2. Contacts, calls and rules never leave the phone. The backup of r3.0 goes only to the user's own account, encrypted.
3. Only the user's own rules block. Nothing is blocked from the start, and suggestions never name official or emergency numbers.
4. If something is not certain, the call rings. Still to check: calls back from an emergency service, with a hint on the help page.

### LEGAL-03 — Google Play's rule for access to contacts

- [Google Play limits access to all contacts](https://support.google.com/googleplay/android-developer/answer/16935362) for apps made for
  Android 17 or newer. They must explain in Play Console why Android's contact picker is not enough. The rule starts on 27 January 2027.
- Google names call blocking that has to know all saved contacts as an example of an allowed use. That is what Solace does.
- Solace is made for Android 16 today. The declaration is due when it moves to Android 17, or earlier if Play Console asks for it.
- An exception for one person can use the picker, without access to all contacts. Solace does that already.
- Draft for the form. Category: **Call Screening**. Why the picker is not enough: "Solace is a call blocker. Saved contacts ring,
  and rules skip them unless the user wants otherwise. When a call arrives, the app must check at once whether the number belongs
  to any saved contact, contact group or favourite, also to one added later. The picker shares only the people chosen at that
  moment. Contacts are read on the phone only, are never stored elsewhere or shared, and the app has no internet permission. The
  permission is optional."
- If Play Console shows the form earlier, it can be sent earlier. It does not need a new version.

### A17 — Made for Android 17 (planned, r2.8)

Solace made for Android 16 already runs on newer phones, so this is not urgent. Google Play asks for Android 16 today and has not
announced a date for 17. If it follows other years, that would be the end of August 2027. That date is our guess.

When: after 1.0.0, so that a new review does not meet the first one. Then there are still months left.

- [ ] A17-01: build with the tools for Android 17 and set it as the target. First check that they are final, not a preview
- [ ] A17-02: phone tests also on Android 17, in the same few jobs, each under 10 minutes
- [ ] A17-03: the form for contacts (LEGAL-03) is sent and accepted **before** such a version goes to anyone
- [ ] A17-04: try Android's new contact picker for exceptions. It exists only on Android 17 and newer, so older phones keep today's
- [ ] A17-05: go through the changes below on a real phone or emulator

| [What changes for apps made for 17](https://developer.android.com/about/versions/17/behavior-changes-17) | For Solace, from a first look at the code |
|---|---|
| Widgets with large pictures are refused | The widgets use no pictures of that kind. Test all sizes |
| On tablets and foldables, an app can no longer refuse other sizes or turning | Solace never did. Test the layout on a wide screen |
| Stricter questions to the contacts list without contacts access | Look at each one, with access allowed and refused |
| Stricter rules for opening screens from the background | Solace does this only from its notification, shortcuts and widgets. Test each |

### APP-01 — Calls in other apps (planned)

Android asks Solace only about normal phone calls. Its own code skips the check for calls that apps such as WhatsApp handle
themselves, so rules cannot reach them. The ways that are left:

| Way | Result |
|---|---|
| The check Android offers to call-blocking apps | Not possible. Android skips it for these calls, on Android 10 as well as in the newest code |
| Remove the app's call notification | Not possible. Android does not let another app remove a notification that is marked as ongoing |
| **Notification access:** see the call notification and press the app's own Decline button | Possible in principle, to be proven in the trial. Other apps say they do it for WhatsApp |
| Accessibility access: read the screen and tap Decline | Not chosen. It can read the whole screen and is meant for people with disabilities |
| The app's own setting, such as **Silence unknown callers** in WhatsApp | Works today without Solace. The help page and the setup should mention it first |

Requirements:

- Off by default. The user turns it on for each app, and only then does Solace explain and ask for notification access.
- For each app: ring or block, everyone or only callers who are not saved contacts, always or during schedules (TIME-02).
- Only an incoming call is declined. Never an outgoing or a running call, never a call of the phone app itself, never a message.
- If the notification has no clear Decline button, or anything else fails, the call rings. Solace never answers.
- The protection switch and "Use exceptions" count here too.

### APP-02 — Who is calling in another app (planned)

- These apps give a name, not always a number. Rules for numbers, ranges and countries therefore do not apply, and the screen
  says so.
- "Not a saved contact" compares the shown name or number with the contacts. Without Contacts access this choice is not offered.
- A caller can choose any name. A caller who uses the name of a saved contact rings.
- Favourites, groups and exceptions ring when their saved name or number is the one shown.

### APP-03 — Which apps (planned)

- The list shows the apps from the trial that are installed. Another app is offered after its first call with a Decline
  button, and is marked as not tested by us.
- After an update of such an app it can stop working. The list shows when a call was last declined.

### APP-04 — Honest about the limits (planned)

- The phone may ring or light up for a moment, because Solace sees the call only once it is shown.
- The caller sees a declined call. The call stays in the other app's own list, and other devices with that account may ring.
- "Silence" is offered only if the trial finds a way that does not mute other calls.
- Activity shows these calls with the name of the app.

### APP-05 — Privacy (planned)

- Android's notification access covers the notifications of all apps, not only calls. Solace looks at the app and the type first,
  and drops everything that is not a call from a chosen app. It never saves or logs the text of a message.
- The explanation before Android asks says this in plain words. When the last app is turned off, Solace stops listening and
  offers the way to take the access back.
- Turning it off or refusing it changes nothing for normal phone calls.

### EXCEPT-01 — Exception list (r2.1, replaces ALLOW-01)

- The Exceptions tab lists numbers, ranges, "starts with" entries and patterns that decide before every rule, before
  "apply rules to saved contacts" and before the unknown-caller setting.
- Each entry has its own action: Ring (the default), Silence or Block. Whatever it is, it wins over the rules.
- Each entry has its own switch. While it is off, the normal rules and settings apply.
- If several entries match, a single number wins over a range, "starts with" entry or pattern. Otherwise Ring wins
  over Block, and Block over Silence.
- **Use exceptions** in Settings turns the whole list off or on, favourites included. The list is kept, and the
  Exceptions tab says that it is off.
- A rule from r2.0 that always rings becomes an exception on update. None is lost, and one that was off stays off.
  Rules themselves offer Block and Silence.

### EXCEPT-02 — Add an exception (r2.1)

- By typing it, by choosing one contact in the phone's own contact list, from the last 20 callers in Activity, or with **Always ring** in Activity.
- Choosing a contact needs no Contacts access. Solace reads only the chosen name and number, and saves both.
- The same number cannot be added twice, also not when it is written in another way.
- **Block** in Activity changes the exception if an exception decides about that number; otherwise it adds a rule.
  A button is shown only if it would change something.
- Recent calls come from Solace's own Activity, and the form says so. Solace does not ask for access to the phone's call
  log: Google Play allows that only for an app's core function, after a review.
- Without Contacts access, Android 11 and newer do not ask Solace about saved contacts. With access, rules reach them
  only if the user chose that. The form for a rule or exception says so when a saved contact would still ring.

### EXCEPT-03 — Favourites always ring (r2.1)

- A switch on the Exceptions tab, off by default. Contacts with a star ring whatever the rules say.
- The star is read at each call, so later changes count. It needs Contacts access; without it the switch is off.
- An entry on the exception list wins over the star. If the contact lookup fails, the call rings.

### EXCEPT-04 — Contact groups always ring (r2.1)

- The user can choose groups (labels) from the phone's contacts. Everyone in them rings, like favourites.
- Membership is read at each call, so later changes count. It needs Contacts access.
- Groups are remembered by title, so the same label in two accounts counts as one. Android's automatic groups are not shown.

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

### PERM-02 — Say what missing Contacts access means (r2.1)

- While Solace has no Contacts access and an active rule or exception silences or blocks, the Rules tab says what that means
  and offers **Allow Contacts access**. The user can close the notice; it does not come back.
- While access is missing, Settings gives the same explanation next to "apply rules to saved contacts".
- Only the text for this phone's Android version is shown, never the others:
  - Android 10: a rule can also block a saved contact, and unknown callers always ring.
  - Android 11 and newer: saved contacts ring even if a rule matches. To block one, allow Contacts access, then turn on
    "apply rules to saved contacts" or add the number as an exception set to Block.
- "Needs Contacts access" is shown next to a setting only while the access is missing.

### PRIV-01 — Local app data and encryption at rest (r2.0)

- **V1:** Keep currently supported app data on-device, require no account, and describe actual
  storage protections accurately. Verify data flow and disclosures before release.
- **r2.0:** Encrypt all saved app data at rest using a device-bound key held by Android Keystore, so it
  can only be opened on the same phone. Encrypt data saved by r1.0 on upgrade without losing it.
- Calls must still be checked while the phone is locked.
- If the data cannot be opened, let calls ring, say so in the app, and never overwrite it unless the
  user chooses to start again.
- Do not put the at-rest encryption key in exported files, app backups, cloud storage, or
  Solace-operated services.
- Android automatic cloud backup and device-to-device app-data transfer for Solace data are
  disabled in V1.

### PRIV-02 — Solace does not upload or automatically sync app data

- **V1:** Solace must not send rules, selected regions, call numbers, call activity, or contacts to
  a Solace server or any analytics, advertising, crash-reporting, or synchronization service.
- Do not add network-capable third-party SDKs that collect app or call data.

### PERF-01 — Optimized release build (r2.0)

- Enable code and resource optimization (R8) for the Android release build.
- Test the optimized build itself, including blocking a call and loading rules saved by the previous
  version, before releasing it.

### SCALE-01 — Very large number ranges

- Android must match inclusive numeric ranges directly from their endpoints and must never expand
  the covered numbers into a list.

## User acceptance scenarios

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
9. **Billion-number range:** The rule `+91 70000 00000` through `+91 79999 99999` matches its
    endpoints and an interior number on Android without enumerating candidates.
10. **Settings can be changed:** Given any setting was chosen earlier, the user can open settings and
    change it, and the next incoming call follows the new value.
11. **Silence unknown callers:** Given the option is on, a call from a number that is not in contacts
    and matches no rule does not ring, stays in the phone's call log, and shows as silenced in
    activity. A saved contact still rings.
12. **Exception:** Given a number on the exception list and an active rule that blocks it, the call rings. Set the
    exception to Block, and it is blocked. Turn the exception or the whole list off, and the rule decides.
13. **Hidden number:** Given hidden numbers are set to block, a call with no visible number is
    rejected. Set to ring, it rings.
14. **Edit a rule:** Given a saved rule, editing and saving it changes which numbers it matches.
    Canceling leaves it unchanged.
15. **Quiet hours:** Given France is blocked from 22:00 to 09:00, a call from +33 at 02:00 is blocked and one at 12:00 rings.
    A number on the exception list rings at 02:00.
16. **Starts with:** Given a "starts with 0845" rule in the UK region, `0845 123 4567` is blocked and
    `0846 123 4567` is not.
17. **Widget:** Given protection is off, a touch on the widget's switch turns it on and the next matching call is blocked.
    Another touch turns it off, and that call rings.
18. **Schedule:** Given France is blocked during Night (every day, 22:00 to 09:00) and Weekend, a call from +33 is blocked on
    Sunday at 12:00 and rings on Monday at 12:00. Turn Weekend off, and it rings on Sunday at 12:00 but not at 02:00.

## Ideas from similar apps

Looked at on 31 December 2026: SpamBlocker, CallShield, Call Blocker, Corta Spam and CallStop, from their own descriptions, and
reviews of the large ones. A common complaint is a wanted call that was blocked, so ideas that prevent this come first.

| ID | Idea | Why it fits | Proposal |
|---|---|---|---|
| IDEA-01 | **Expecting a call:** unknown callers ring for 1 or 3 hours, or until a time, then everything is as before | Deliveries, doctors. Today people turn protection off and forget it | r2.6, first |
| IDEA-02 | **Second call rings:** a caller who tries again within some minutes gets through. Off by default | Emergencies at night. Some spam calls twice too, so the user chooses | r2.6 |
| IDEA-03 | **Buttons on the notification:** Always ring, Block | A mistake is corrected at once | r2.6 |
| IDEA-04 | **Quick Settings tile** for protection and "Expecting a call" | Works from every screen, also without a widget | r2.6 |
| IDEA-05 | **Suggested rule:** several stopped calls start with the same digits, so Solace offers one rule for them. Worked out on the phone | Spam from a block of numbers | r2.6 |
| IDEA-06 | **People you called ring:** a number you dialled gets through for some days | They call back. Needs a trial: Android's documentation says call-screening apps are told about outgoing calls too | r2.6, after a trial |
| IDEA-07 | **Save rules to a file** and load them, protected with a password | A new phone, without internet access or an account | r2.6 or with the backup |
| IDEA-08 | Numbers like those of a contact ring, such as other lines of a clinic | Useful, but hard to explain | Later |
| IDEA-09 | Calls that fail the network's check of the caller's number | Depends on the carrier. Is it used in India and the UK? | Later |
| IDEA-10 | Numbers over weeks: how many calls were stopped, and when | Nice to have | Later |
| IDEA-11 | A PIN before protection can be turned off | For parents and older people | Later |

Not taken over: shared spam lists and online lookups (need internet, and see LEGAL-01), answering and hanging up (Solace never
answers), checking text messages, windows over other apps, and access to the call log.

## Decisions

A later decision replaces an earlier one. Replaced ones stay here, so that nobody goes the same way twice.

### How calls are handled

| Date | Decision | Why |
|---|---|---|
| 28 Dec 2026 | Protection and every setting can be changed at any time | In r1.0, protection could only be turned on |
| 28 Dec 2026 | Unknown callers can ring, be silenced or be blocked. The default is ring | Wanted calls often come from unknown numbers |
| 28 Dec 2026 | Each rule has its own action, Block or Silence. Block wins if several rules match | One setting for all rules was not enough |
| 28 Dec 2026 | If anything goes wrong, the call rings | A missed wanted call is worse than one spam call |
| 29 Dec 2026 | One region is the main one. Changing regions never changes what a saved rule means | No surprises in saved rules |
| 29 Dec 2026 | Solace never answers a call | The user decides who to talk to, and an answered call can cost money |
| 29 Dec 2026 | No own voice note for blocked callers. The carrier's voicemail does that | An app can only play one after answering the call |
| 29 Dec 2026 | "Always ring" is an exception list, no longer an action of a rule | One place for numbers that decide before all rules |
| 29 Dec 2026 | Exceptions can come from contacts, favourites, contact groups and recent callers, and can be turned off as a whole | Easier than typing numbers |
| 29 Dec 2026 | A rule cannot be for one SIM only | Android does not tell a call-blocking app which SIM a call is for |
| 29 Dec 2026 | A country can be blocked as a whole, and a rule can work at certain hours only | Unwanted calls often share a country, and often matter most at certain hours |
| 29 Dec 2026 | Saved contacts ring by default. One contact is stopped with an exception, all of them with "Apply rules to saved contacts" | A rule for a country must not stop family by accident |
| 30 Dec 2026 | Schedules have a name and are shared by rules, instead of days in each rule | One change is enough for all rules. Hours inside a rule stay, for simple cases |
| 30 Dec 2026 | The first day of the week follows the phone, and can be changed in Settings | Calendars differ between countries |
| 30 Dec 2026 | A rule whose schedules are all off or deleted does nothing | It must not suddenly block all day |

### Privacy and permissions

| Date | Decision | Why |
|---|---|---|
| 28 Dec 2026 | Saved data is encrypted and opens only on the same phone. With a linked account later: only for the same user | It holds phone numbers |
| 28 Dec 2026 | No internet permission, analytics, ads or account | Nothing can leave the phone |
| 28 Dec 2026 | Settings show the permissions Android gives now, and the app follows changes made in Android | They can be taken back at any time |
| 29 Dec 2026 | No access to the phone's call log. Recent callers come from Solace's own Activity | Google Play allows it only for core functions, after a review |
| 29 Dec 2026 | Contacts access stays optional, and is explained before Android asks | It is the user's choice |
| 29 Dec 2026 | Backup goes to the user's own Google account, only if the user links one. Solace stores no login details | No Solace server is needed |

### Screens

| Date | Decision | Why |
|---|---|---|
| 28 Dec 2026 | The number test is in Settings, not a main tab | It is a tool, not an everyday screen |
| 28 Dec 2026 | Repeat callers are one entry with a count | Shorter lists |
| 29 Dec 2026 | Light, dark or as on the phone. The phone's setting is the default | Not everyone wants the same as on the phone |
| 29 Dec 2026 | Texts show only what applies to this phone's Android version | Nobody should read about other versions |
| 29 Dec 2026 | Sections collapse, notices have a cross, and rules that are off are crossed out | More room, and the state is clear at a glance |
| 30 Dec 2026 | The widget can turn protection on, not off | One accidental touch must not let calls ring at night. Replaced on the same day |
| 30 Dec 2026 | The widget has a switch for on and off | After trying it on a real phone: a switch is expected there, and it shows its state |
| 30 Dec 2026 | The widget shows no numbers | Anyone near the phone can see a home screen |

### Releases and updates

| Date | Decision | Why |
|---|---|---|
| 28 Dec 2026 | Android first, from version 10 | |
| 28 Dec 2026 | The update reminder never stops the app from being used, and opens Google Play | Forced updates were considered again and refused on 30 Dec 2026 |
| 28 Dec 2026 | Rules are never lost in an update. A test really updates from r1.0 | |
| 29 Dec 2026 | The iPhone code is kept on the branch `archive/ios-r2` | It needs an Apple developer account |
| 29 Dec 2026 | Languages and worldwide use come last | Texts still change with every feature |
| 30 Dec 2026 | Backup moves from r2.1 to r2.3, voicemail is r2.2 | Backup needs internet access and new store answers |
| 30 Dec 2026 | The package name stays `io.github.dhineshrozario.xcalls`. Everything people see is named Solace | A new package name would be a new app, and testers would have to start again |
| 30 Dec 2026 | The company name is DR Services everywhere | |
| 30 Dec 2026 | The production release is 1.0.0, the first official one. Every feature goes to testers first, in r2.2, r2.3, r3.0 and so on | A fix found in testing must not use up the number 1.0.0. Google Play goes by the build number, which keeps rising |
| 30 Dec 2026 | Voicemail waits, without a date. Calls in other apps take its place in the plan, first as a trial | The owner wants to wait with voicemail. Calls in other apps also ring at bad moments |
| 31 Dec 2026 | New versions go only to the internal test. The owner decides for each version whether others get it | The owner tries everything first |
| 31 Dec 2026 | r2.4 is the Activity tab, widgets and clearer screens. Calls in other apps move to r2.6 | Found while using r2.3 on a real phone |
| 31 Dec 2026 | All five accounts stay in the internal test | The owner wants it so |
| 31 Dec 2026 | Languages: Hindi, Spanish, Brazilian Portuguese, Indonesian, Tamil. It replaces a first proposal (Hindi, Tamil, Spanish, French, Arabic) that had no numbers behind it | India, Brazil, Indonesia and Mexico are four of the five countries with the most installs from Google Play in 2025, and Spanish works in many more. Unknown calls are most often spam in Indonesia and Chile, with Brazil and India in the first five. In India, Tamil is among the languages people really use online. Arabic also needs a right-to-left layout |
| 31 Dec 2026 | The four points for India (LEGAL-01) are confirmed | They keep Solace outside the rule for apps with spam reports |
| 31 Dec 2026 | Android 17 gets its own release, r2.7, after 1.0.0. The form for contacts is prepared now | Two reviews at the same time could slow down the first official release |
| 31 Dec 2026 | One app for all countries, inside the four limits of LEGAL-02 | Rules that forbid apps are about shared data and reports, which Solace does not have |
| 31 Dec 2026 | r2.5 is only the fix for adding widgets. The ideas move to r2.6, calls in other apps to r2.7 and Android 17 to r2.8 | A fault found on a real phone should not wait for new features |
| 31 Dec 2026 | The status of every item is kept in this file | One place to see what is done, pending or later |
| 30 Dec 2026 | No new release for now | r2.3 is with the testers |
| 30 Dec 2026 | Schedules are r2.3, voicemail moves to r2.4. Replaced on the same day | They help against night calls at once, and do not depend on the carrier |

### Project

| Date | Decision | Why |
|---|---|---|
| 28 Dec 2026 | Only what a new contributor needs is in the repository. No private notes or personal details | It is public |
| 28 Dec 2026 | A change is merged only when all checks pass, and only by the owner | |
| 29 Dec 2026 | Test pictures are not stored in the repository. The newest go from the test run to the website | The repository stays small |
| 31 Dec 2026 | Examples in the app, website and repository are general. No personal story behind the app is published | It is private |
| 31 Dec 2026 | No drawn diagrams in the documents, only lists and tables | GitHub draws them with a separate service that fails in some browsers |
| 30 Dec 2026 | Few test jobs, similar tests together, each under 10 minutes, every check kept | Earlier limits of 6 and 7 minutes needed too many jobs |
| 30 Dec 2026 | The builds and phone tests run only for changes to the app, its tests or their setup. Text and website changes do not start them | They take 12 machines and test nothing that such a change can break |
| 30 Dec 2026 | The product website has the features, help, pictures, contact, privacy, terms, security and licences. It is made from the files here | Each text exists once |
| 31 Dec 2026 | The website gets tabs like the app (design B), with Help only once | Chosen by the owner from three pictures |
| 1 Jan 2027 | The iPhone app is built now, like the Android app as far as iOS allows. Until there is an Apple developer account, it is only for the owner's own iPhone | Asked by the owner |
| 1 Jan 2027 | The app has terms of service, in `store/TERMS.md`, under the name DR Services | Google Play asks traders for them |
| 30 Dec 2026 | Every page of the website has the same bar, look and footer as the home page | Help and contact felt like another website |

## Open decisions

| Question | Proposal | For |
|---|---|---|
| Which ideas from similar apps | IDEA-01 to IDEA-05 | r2.6 |
| Go on with calls in other apps | After the trial, only for apps where Decline works each time | r2.7 |
| When calls in other apps are released | After 1.0.0. New access to all notifications could make Google's review for production harder | r2.7 |
| Notification access together with internet access | Not in the same version without a new look at privacy: today nothing can leave the phone, because Solace has no internet access | r2.7 and r3.0 |
| Cost of voicemail | Only if the carrier confirms that it costs nothing | Voicemail |
| Internet access | Used for the backup only. Otherwise, save an encrypted file by hand | r3.0 |
| A password for the backup | Optional. Without it, whoever controls the Google account can open the backup | r3.0 |
