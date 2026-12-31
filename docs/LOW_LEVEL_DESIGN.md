# Solace: Low-Level Design

Describes version r2.3 for Android.

## 1. Scope
Solace rejects **incoming** phone calls that match user-defined rules: a fixed number, an inclusive
number range, or a regular expression. It can also silence or block unknown callers and
hidden numbers. Outgoing calls are never changed.

Not in scope: SMS, VoIP calls (WhatsApp, Teams and similar), online spam lists, accounts, sync.

## 2. Architecture
There is no server. Solace is a native app with on-device storage.

```mermaid
flowchart LR
  subgraph Android
    UI[MainActivity + Compose screens] <--> Store[(SharedPreferences: rules)]
    Telecom[Android Telecom] -->|onScreenCall| Svc[BlockerService]
    Svc --> Matcher
    Svc <--> Store
    UI --> Matcher
  end
```

| | |
|---|---|
| Minimum OS | 10 (API 29), targets API 36 |
| Language / UI | Kotlin, Jetpack Compose, Material 3 |
| Blocking API | `CallScreeningService` + `ROLE_CALL_SCREENING` |
| When rules run | As each call arrives |

## 3. Android

### 3.1 Files (`android/app/src/main/java/io/github/dhineshrozario/xcalls`)
| File | Responsibility |
|---|---|
| `Rules.kt` | `Rule`, `Hours`, `Schedule`, `Moment` (a day and time), `Numbers`, `Matcher`. Pure Kotlin, no Android imports |
| `Decision.kt` | `AppSettings`, `Decider` (ring, silence or block, and why), `UpdateReminder`. Pure Kotlin |
| `Contacts.kt` | Whether a number is a saved contact or a favourite, and choosing one contact |
| `ContactNote.kt` | What missing Contacts access means, per Android version |
| `RuleStore.kt` | Rules, settings and checked calls, saved as one encrypted text |
| `Vault.kt` | Encrypts and decrypts with an Android Keystore key |
| `CallNotifier.kt` | One silent notification per caller, with a count since it was last dismissed |
| `CallHistory.kt` | Groups checked calls by caller |
| `BlockerService.kt` | Applies the decision to each incoming call |
| `Updates.kt` | Asks the Play Store app whether an update exists, opens the store page |
| `MainActivity.kt` | `UiState`, role and permission requests, wiring |
| `HoursChoice.kt` | Hours and country in the rule form |
| `ScheduleScreens.kt` | Schedule cards and form, and choosing schedules in a rule or setting |
| `Screens.kt` | Rules, Exceptions and Activity tabs, sheet for a rule or exception, number test |
| `SettingsScreen.kt` | Settings tab, update dialog, screen for data that cannot be opened |
| `Start.kt` | Where a shortcut on the launcher icon opens Solace. The shortcuts are in `res/xml/shortcuts.xml` |
| `StatusWidget.kt` | Home screen widget: its texts, its switch, its size, and when it is updated |
| `Theme.kt` | Light and dark colour schemes, and which one applies |

### 3.2 Classes
```mermaid
classDiagram
  class Rule { RuleType type; String value; String end; Boolean active; CallAction action; Boolean exception; String name; Hours hours; Set~Int~ schedules }
  class Schedule { Int id; String name; Set~DayOfWeek~ days; Hours hours; Boolean active }
  class CallEntry { String number; CallAction action; Long time }
  class AppSettings { protection; unknownCallers; hiddenNumbers; schedules; unknownSchedules; hiddenSchedules; rulesApplyToContacts; useExceptions; favouritesRing; keepHistory; updateReminders }
  class Decision { CallAction action; Reason reason; Rule? rule }
  class Decider { decide(number, rules, cc, settings, isContact) Decision }
  class Numbers { normalise(raw, cc) String?; national(n, cc) String? }
  class Matcher { validate(rule, cc) String?; matches(rule, number, cc) Boolean; match(rules, number, cc) Rule? }
  class RuleStore { regions; settings; remindAfter; load(); save(rules); calls(); log(entry); saveCalls(list) }
  class BlockerService { onScreenCall(details) }
  class MainActivity { UiState state; refresh(); changeProtection(on); changeSettings(settings) }
  BlockerService --> RuleStore
  BlockerService --> Decider
  MainActivity --> Decider : number tester
  Decider --> Matcher
  MainActivity --> RuleStore
  Matcher --> Rule
  Matcher --> Schedule
  Matcher --> Numbers
  RuleStore --> CallEntry
```

### 3.3 Permissions and role
| Item | Why | Required |
|---|---|---|
| `ROLE_CALL_SCREENING` (the "caller ID & spam app") | Lets Android send calls to `BlockerService` | Yes |
| `READ_CONTACTS` | Without it Android does not send calls from saved contacts. With it, Solace looks up whether a number is saved | No, user opts in |
| `POST_NOTIFICATIONS` | To show blocked and silenced calls. Android 13+ grants it with the role; if it was removed, the app asks | No, user opts in |
| `BIND_SCREENING_SERVICE` on the service | Only the system can bind to it | Declared in the manifest |

The app does not request call log, phone state or internet permissions. The role is not listed
under the app's permissions in Settings; it is under **Default apps > Caller ID & spam app**.

If the role prompt returns without the role (Android stops showing it after repeated refusals), the
app opens the default apps screen. If Contacts is permanently refused, it opens the app's settings.

Access can be removed or given back in Android at any time, so it is read again for every call and each time
the app comes to the front. Settings lists the current state of all three. A setting that lacks its access is
shown as off (`AppSettings.limitedTo`), but the saved choice stays (`AppSettings.changedFrom`) and works again
once access is back.

### 3.4 Incoming call sequence
```mermaid
sequenceDiagram
  participant C as Caller
  participant T as Android Telecom
  participant S as BlockerService
  participant R as RuleStore
  participant D as Decider
  C->>T: incoming call
  T->>S: onScreenCall(details)
  alt direction is not incoming
    S->>T: allow
  else incoming
    S->>R: load(), main region and settings
    S->>D: decide(number, rules, settings, contact lookup)
    D-->>S: ring, silence or block (ring on any error)
    S->>T: respondToCall(allow, silence, or reject)
    S->>R: log(number, action, time) if history is on
  end
```
The service answers before it writes the log, so storage cannot delay the decision. Android allows
a few seconds for a response. Any error lets the call through.

The first step that applies decides:

1. Protection off: ring, and do not log.
2. Hidden number: the hidden-number setting, or ring outside its schedules.
3. An exception matches, and exceptions are used: the exception's action. Contacts are not looked up.
4. In a chosen contact group, or a favourite while favourites always ring: ring. Also if the lookup failed, because it could be one.
5. Saved contact, or the lookup failed, while rules do not apply to contacts: ring.
6. A rule matches, at this day and time: the rule's action. If several match, block wins over silence.
7. Not a saved contact: the unknown-caller setting, or ring outside its schedules.
8. Otherwise: ring.

Without Contacts access, Android 11 and newer never send calls from contacts, so every caller Solace sees
is unknown. Android 10 usually sends them (it checks contacts only after a carrier's own screening app).
There Solace cannot tell, so rules still block but nobody is treated as an unknown caller. Choosing to
silence or block unknown callers on Android 10 asks for Contacts access first.

A silenced call uses `setSilenceCall`: Android plays no ringtone, but the call is still shown and
can be answered.

A blocked call is rejected with `setDisallowCall` and `setRejectCall`. No missed-call notification
is shown. The call still appears in the phone's call log.

### 3.5 Screens
| Screen | Content |
|---|---|
| Rules | Protection status and switch, rule list with a switch and action per rule, tap to edit, delete with Undo, **Add rule**. Below it, "Other callers": unknown callers and hidden numbers, and "Schedules" |
| Add or edit schedule (bottom sheet) | Three ideas to start with, name, days, whole day or two times |
| Add or edit rule (bottom sheet) | Number, Range, Starts with, Country or Pattern; all day, schedules or certain hours; Block or Silence; example chips; validation on save |
| Exceptions | Switch for favourites, exception list like the rule list, **Add exception**. The sheet also offers Ring and **Choose from contacts** |
| Activity | Last 100 incoming calls checked, one row per caller with a count, with a **Block** action on allowed ones |
| Test a number (from Settings) | What would happen to a typed number, now or on another day and time, and why |
| Settings | Protection, contacts, notifications, regions, number test, history, permissions, appearance, updates, links |

State is one immutable `UiState`, re-read from `RuleStore` on start, on resume, on window focus and
after every change.

## 4. Data model
Android keeps one entry, `sealed`, in the SharedPreferences file `rules`. It is a JSON object encrypted
with AES-256-GCM, stored as Base64 of the 12-byte IV followed by the ciphertext. The key (`solace-data`)
is created in Android Keystore, cannot leave the phone, and is deleted when Solace is uninstalled. It
does not require the phone to be unlocked, because calls arrive while it is locked.

r1.0 stored the values unencrypted under their own names. On the first read after an upgrade they are
encrypted, checked by decrypting, and only then removed. The object contains:

| Key | Type | Example |
|---|---|---|
| `rules` | JSON array | `[{"type":"RANGE","value":"02079460000","end":"02079460999","active":true,"action":"BLOCK"}]`. No `active` (r1.0) means on; no `action` means block. `exception` puts it on the exception list; r2.0 did not write it, and there the action `RING` means the same. `name` is the contact it was picked from. `from` and `to` are its hours, in minutes after midnight; without them it works all day. `schedules` has the ids of its schedules instead, comma-separated |
| `cc` | String | `44` |
| `calls` | JSON array, newest first, max 100 | `[{"number":"+447700900123","action":"BLOCK","time":1798060000000}]`. r1.0 wrote `"blocked":true` instead of `action`; both are read |
| `notifyCalls` | Boolean, default false | `true` |
| `protection`, `history`, `updateReminders` | Boolean, default true | `true` |
| `unknown`, `hidden` | `RING` (default), `SILENCE` or `BLOCK` | `SILENCE` |
| `schedules` | JSON array. `days` are names of `DayOfWeek`; no `from` and `to` means the whole day | `[{"id":7,"name":"Work","days":"MONDAY,FRIDAY","active":true,"from":540,"to":1020}]` |
| `unknownSchedules`, `hiddenSchedules` | Ids of the schedules during which `unknown` and `hidden` apply. Empty means always | `7,8` |
| `contactRules` | Boolean. First set to whether Contacts access is granted, which keeps r1.0 behaviour on upgrade | `false` |
| `exceptions` | Whether the exception list is used. Boolean, default true | `true` |
| `favourites` | Favourites always ring. Boolean, default false | `true` |
| `groups` | JSON array with the titles of contact groups that always ring | `["Family"]` |
| `appearance` | `PHONE` (default), `LIGHT` or `DARK` | `DARK` |
| `weekStart` | First day in lists of days, a name of `DayOfWeek`. Empty (default) means as on the phone | `MONDAY` |
| `closed` | Collapsed sections, comma-separated. Default none | `RULES,APP` |
| `contactNotice` | Show the notice about Contacts access. Boolean, default true | `false` |
| `remindAfter` | Time before which no update is mentioned | `1798060000000` |

Android system backup and device transfer of this data are disabled.

## 5. Matching

### 5.1 Normalisation
1. Remove spaces and `- ( ) .`
2. `+x` becomes `x`; `00x` becomes `x`; `0x` becomes country code + `x`. Italy keeps the 0
   - In countries that leave out the 0, such as India (10 digits), a number of that length gets the country code
3. Require 3 to 15 digits
4. Keep `+digits` as text

**Regions.** The country code comes from the rule's own `region`, or else from the main region. A call
without a country code always belongs to the main region. The main region is saved as `cc`, as in r1.0, and all of
them as `regions`. When the main region changes, rules without their own region first get the old one, so their
meaning stays the same. The first choice is different: r1.0 saved `cc` only if the user changed it, so without it
the 44 was just a default. Saved rules then follow the chosen region, and the screen says how many.

### 5.2 Rule types
| Type | Match condition | Validation |
|---|---|---|
| Fixed | Normalised numbers are equal | Valid number |
| Range | Same length and `first <= n <= last` | Both valid, same length, in order |
| Starts with | Normalised number begins with the normalised digits | Starts with 0 or +, up to 15 digits |
| Regex | The **whole** number matches | Compiles and is not blank |

A country is a "starts with" rule whose value is a known calling code. Rules that are off, or outside their hours or schedules on the
phone's clock, are skipped. Hours past midnight belong to the day they start. A rule whose schedules are all off or deleted never matches. If several others match, exceptions come first, and among those a fixed number
before the wider types. Then ring wins over block and block over silence, so their order does not matter.

A pattern is tried against both the international form (for example `+447700900123`) and the national form
(for example `07700900123`).

Complexity is O(number of rules) per call.

### 5.3 Very large ranges

The inclusive Indian mobile range `+91 70000 00000` through `+91 79999 99999` contains exactly
1,000,000,000 numbers:

```text
7,999,999,999 - 7,000,000,000 + 1 = 1,000,000,000
```

Store this as one `RANGE` rule with its two endpoints. The call-screening service
normalizes the incoming number and compares it to the endpoints; it does not generate the
numbers in between. The cost is per rule and number length, not per number covered. A regex such
as `\+917\d{9}` is also evaluated once per incoming call, but an inclusive range is the clearer
rule for this use case.

## 6. Error handling
| Case | Behaviour |
|---|---|
| Invalid rule input | Message under the fields; nothing saved |
| Unreadable rules during a call | Call rings |
| Saved data cannot be decrypted | Calls ring. The app says so and offers to try again or start fresh; nothing is overwritten |
| Contact lookup fails | Call rings, unless rules apply to contacts and one matches |
| Hidden number | Follows its setting, listed as "Hidden number" if Android sends it |
| Google Play cannot answer the update check | Nothing is shown, unless the user asked for the check |

## 7. Privacy and security
- No network permission and no network code of our own. The Play Store
  app does the update check.
- Numbers are not written to the system log.
- The only exported Android components are the launcher activity and the service, which needs a
  system permission to bind. Another app can open the launcher activity with a shortcut's action. That only shows a
  form or a tab; nothing is saved without the user.
- The widget shows no numbers, and its receiver is not exported.

## 8. Testing
| Level | What | Where |
|---|---|---|
| Unit | Matching, validation, call decisions, reminder timing | `MatcherTest.kt`, `DecisionTest.kt`, `WidgetTextTest.kt` |
| Screen | Rules, settings, protection switch, update dialog | `AddRuleTest.kt`, `SettingsTest.kt`, `AppScreenTest.kt`, `ThemeTest.kt` |
| Home screen | Shortcuts, the widget's layout in light and dark, its switch | `HomeScreenTest.kt` |
| Encryption | Real Keystore: file unreadable, upgrade from r1.0, missing key | `EncryptionTest.kt` |
| End to end | One rule of each type made in the form, with pictures. Simulated incoming and outgoing calls and the notification prompt, on Android 10 and Android 14 emulators | `tools/e2e.sh` |
| Upgrade | Installs the r1.0 code, lets it save data, updates it to this version, then updates again. Rules, country code, history and the call-screening role must stay | `tools/e2e.sh upgrade` |
| Manual | Real SIM, dual SIM, phone maker's own dialler | Your phone |

They install the release build, optimized by R8 as on Google Play but signed with a throwaway key. The screen tests
use the debug build. `tools/ci_tests.sh` puts similar parts together: five groups, each on Android 10 and Android 14, side by side.
**Each job must finish within 10 minutes**, with as few jobs as possible and every check kept.

If no test could start, usually because of a damaged emulator download, the job deletes the emulator and tries once more. After the tests, `tools/ci_tests.sh` ends an emulator that
does not stop by itself.

If the emulator itself crashes or hangs, `tools/e2e.sh` stops within 5 minutes with `STOPPED`. That says nothing
about the app; run the job again.

## 9. Build and release
| Workflow | Trigger | Output |
|---|---|---|
| `android.yml` | Pull requests and `main` with Android changes, or manual | Unit tests, debug APK, unsigned release bundle, emulator tests, screenshots on branch `ci-screenshots` |
| `pages.yml` | A passed build of `main`, or a change of the README or the website there | The website: every page from `docs/site`, the README and the policy files, made by `tools/home_page.py`, which also gives them all the same bar, links and styles (`bar.html`, `links.html`, `site.css`, `site.js`), and `/pictures/` with the pictures of five runs up to the version that testers have (`RELEASED` in the workflow), made by `tools/test_pages.py` with one section per topic and both Android versions side by side. A new picture needs a title and a sentence in `TOPICS` there. The list of runs loads live from GitHub; the pictures go from the runs to GitHub Pages, not into the repository |
| `release.yml` | Android `rX.Y` tag or manual dispatch | Signed `.aab` for manual Play upload. Needs signing secrets |

Google Play may require a declaration to justify
`READ_CONTACTS`.

## 10. Limitations
- Patterns are not checked for catastrophic backtracking.
- Debug APKs from CI are signed with a new key each time, so uninstall before reinstalling.
