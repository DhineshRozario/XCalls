# Solace: Low-Level Design

Version 2.0 in progress (Android), 1.0 (iOS). See [PLAN.md](PLAN.md) for what is still to come.

## 1. Scope
Solace rejects **incoming** phone calls that match user-defined rules: a fixed number, an inclusive
number range, or a regular expression. On Android it can also silence or block unknown callers and
hidden numbers. Outgoing calls are never changed.

Not in scope: SMS, VoIP calls (WhatsApp, Teams and similar), online spam lists, accounts, sync.

## 2. Architecture
There is no server. Each platform is a native app with on-device storage.

```mermaid
flowchart LR
  subgraph Android
    UI[MainActivity + Compose screens] <--> Store[(SharedPreferences: rules)]
    Telecom[Android Telecom] -->|onScreenCall| Svc[BlockerService]
    Svc --> Matcher
    Svc <--> Store
    UI --> Matcher
  end
  subgraph iOS
    App[SwiftUI app] <--> Group[(App Group UserDefaults)]
    App -->|reloadExtension| Ext[Call Directory extension]
    Ext --> Group
    Ext -->|sorted number list| CallKit
  end
```

| | Android | iOS |
|---|---|---|
| Minimum OS | 10 (API 29), targets API 36 | 16 |
| Language / UI | Kotlin, Jetpack Compose, Material 3 | Swift, SwiftUI |
| Blocking API | `CallScreeningService` + `ROLE_CALL_SCREENING` | CallKit `CXCallDirectoryProvider` |
| When rules run | As each call arrives | In advance, when the list is loaded |
| App display name | Solace | Solace |

## 3. Android

### 3.1 Files (`android/app/src/main/java/io/github/dhineshrozario/xcalls`)
| File | Responsibility |
|---|---|
| `Rules.kt` | `Rule`, `Numbers`, `Matcher`. Pure Kotlin, no Android imports |
| `Decision.kt` | `AppSettings`, `Decider` (ring, silence or block, and why), `UpdateReminder`. Pure Kotlin |
| `Contacts.kt` | Whether a number is a saved contact |
| `RuleStore.kt` | Rules, settings and checked calls, saved as one encrypted text |
| `Vault.kt` | Encrypts and decrypts with an Android Keystore key |
| `CallNotifier.kt` | One silent notification per caller, with a count since it was last dismissed |
| `CallHistory.kt` | Groups checked calls by caller |
| `BlockerService.kt` | Applies the decision to each incoming call |
| `Updates.kt` | Asks the Play Store app whether an update exists, opens the store page |
| `MainActivity.kt` | `UiState`, role and permission requests, wiring |
| `Screens.kt` | Rules and Activity tabs, rule sheet, number test |
| `SettingsScreen.kt` | Settings tab, update dialog, screen for data that cannot be opened |
| `Theme.kt` | Light and dark colour schemes |

### 3.2 Classes
```mermaid
classDiagram
  class Rule { RuleType type; String value; String end; Boolean active }
  class CallEntry { String number; CallAction action; Long time }
  class AppSettings { protection; unknownCallers; hiddenNumbers; rulesApplyToContacts; keepHistory; updateReminders }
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
2. Hidden number: the hidden-number setting.
3. Saved contact, or the lookup failed, while rules do not apply to contacts: ring.
4. A rule matches: the rule's action. If several match, ring wins over block, and block over silence.
5. Not a saved contact: the unknown-caller setting.
6. Otherwise: ring.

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
| Rules | Protection status and switch, rule list with a switch and action per rule, tap to edit, delete with Undo, **Add rule**. Below it, "Other callers": unknown callers and hidden numbers |
| Add or edit rule (bottom sheet) | Number, Range, Starts with or Pattern; Block or Silence; example chips; validation on save |
| Activity | Last 100 incoming calls checked, one row per caller with a count, with a **Block** action on allowed ones |
| Test a number (from Settings) | What would happen to a typed number, and why |
| Settings | Protection, contacts, notifications, regions, number test, history, permissions, updates, links |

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
| `rules` | JSON array | `[{"type":"RANGE","value":"02079460000","end":"02079460999","active":true,"action":"BLOCK"}]`. No `active` (r1.0) means on; no `action` means block |
| `cc` | String | `44` |
| `calls` | JSON array, newest first, max 100 | `[{"number":"+447700900123","action":"BLOCK","time":1798060000000}]`. r1.0 wrote `"blocked":true` instead of `action`; both are read |
| `notifyCalls` | Boolean, default false | `true` |
| `protection`, `history`, `updateReminders` | Boolean, default true | `true` |
| `unknown`, `hidden` | `RING` (default), `SILENCE` or `BLOCK` | `SILENCE` |
| `contactRules` | Boolean. First set to whether Contacts access is granted, which keeps r1.0 behaviour on upgrade | `false` |
| `remindAfter` | Time before which no update is mentioned | `1798060000000` |

iOS, `UserDefaults` in `group.io.github.dhineshrozario.xcalls`: `rules` (JSON-encoded `[Rule]` with
`id`, `type`, `value`, `start`, `end`) and `cc`.

Android system backup and device transfer of this data are disabled. iOS allows system backup.

## 5. Matching

### 5.1 Normalisation
1. Remove spaces and `- ( ) .`
2. `+x` becomes `x`; `00x` becomes `x`; `0x` becomes country code + `x`. Italy keeps the 0
   - Android: in countries that leave out the 0, such as India (10 digits), a number of that length gets the country code
3. Require 3 to 15 digits
4. Android keeps `+digits` as text. iOS keeps an `Int64`.

**Regions (Android).** The country code comes from the rule's own `region`, or else from the main region. A call
without a country code always belongs to the main region. The main region is saved as `cc`, as in r1.0, and all of
them as `regions`. When the main region changes, rules without their own region first get the old one, so their
meaning stays the same. The first choice is different: r1.0 saved `cc` only if the user changed it, so without it
the 44 was just a default. Saved rules then follow the chosen region, and the screen says how many.

### 5.2 Rule types
| Type | Match condition | Validation |
|---|---|---|
| Fixed | Normalised numbers are equal | Valid number |
| Range | Same length and `first <= n <= last` | Both valid, same length, in order |
| Starts with (Android) | Normalised number begins with the normalised digits | Starts with 0 or +, up to 15 digits |
| Regex | The **whole** number matches | Compiles and is not blank |

Rules that are off are skipped. If several others match, ring wins over block and block over silence, so their
order does not matter.

**Platform behavior:** Android and iOS try a pattern against both the international form (for
example `+447700900123`) and the configured country's national form (for example `07700900123`).
iOS still requires a from/to range and expands matching candidates into CallKit entries.

Complexity on Android is O(number of rules) per call.

### 5.3 Very large ranges

The inclusive Indian mobile range `+91 70000 00000` through `+91 79999 99999` contains exactly
1,000,000,000 numbers:

```text
7,999,999,999 - 7,000,000,000 + 1 = 1,000,000,000
```

- **Android:** store this as one `RANGE` rule with its two endpoints. The call-screening service
  normalizes the incoming number and compares it to the endpoints; it does not generate the
  numbers in between. The cost is per rule and number length, not per number covered. A regex such
  as `\+917\d{9}` is also evaluated once per incoming call, but an inclusive range is the clearer
  rule for this use case.
- **iOS:** CallKit's directory extension must submit individual blocking entries before calls
  arrive. Solace currently limits the combined ranges to 2,000,000 candidate numbers and rejects
  larger rules before expansion. One billion is 500 times that app-imposed limit. Adding a regex
  over the same billion-number bounds does not avoid the candidate check or expansion.

Therefore the example works as a single efficient range rule on Android, but is rejected on iOS.
Do not enumerate a billion numbers or raise the iOS limit to that size. The iOS UI should explain
the platform limitation and require a narrower range; the Android rule remains usable.

## 6. iOS

### 6.1 Files
| File | Responsibility |
|---|---|
| `Shared/Rules.swift` | `Rule`, `Numbers`, `Interval`, `BlockList` |
| `Shared/RuleStore.swift` | App Group persistence |
| `Extension/CallDirectoryHandler.swift` | Loads blocked numbers into CallKit |
| `App/XCallsApp.swift` | Solace app and single-screen SwiftUI UI |

### 6.2 Loading the list
iOS runs no app code when a call arrives, so the extension lists every blocked number.

1. Turn each rule into an interval `[low, high]`, with an optional regex filter. A regex rule
   therefore needs a from and to number.
2. Reject the set if the intervals cover more than 2,000,000 candidates.
3. Split all intervals at their edges and walk the segments in order, which gives ascending numbers
   without duplicates and without building a large array.
4. Call `addBlockingEntry` for each, replacing earlier entries on an incremental load.

CallKit does not tell the app about blocked calls, so iOS has no Activity tab. The user enables the
extension under Settings > Apps > Phone > Call Blocking & Identification.

## 7. Error handling
| Case | Behaviour |
|---|---|
| Invalid rule input | Message under the fields; nothing saved |
| Unreadable rules during a call | Call rings |
| Saved data cannot be decrypted | Calls ring. The app says so and offers to try again or start fresh; nothing is overwritten |
| Contact lookup fails | Call rings, unless rules apply to contacts and one matches |
| Hidden number | Follows its setting, listed as "Hidden number" if Android sends it |
| Google Play cannot answer the update check | Nothing is shown, unless the user asked for the check |
| iOS extension load failure | Error shown in the app's status section |

## 8. Privacy and security
- No network permission on Android and no network code of our own on either platform. The Play Store
  app does the update check.
- Numbers are not written to the system log.
- The only exported Android components are the launcher activity and the service, which needs a
  system permission to bind.

## 9. Testing
| Level | What | Where |
|---|---|---|
| Unit | Matching, validation, call decisions, reminder timing | `MatcherTest.kt`, `DecisionTest.kt`, `BlockListTests.swift` |
| Screen | Rules, settings, protection switch, update dialog | `AddRuleTest.kt`, `SettingsTest.kt`, `AppScreenTest.kt` |
| Encryption | Real Keystore: file unreadable, upgrade from r1.0, missing key | `EncryptionTest.kt` |
| End to end | Simulated incoming and outgoing calls and the notification prompt, on Android 10 and Android 14 emulators | `tools/e2e.sh` |
| Upgrade | Installs the r1.0 code, lets it save data, updates it to this version, then updates again. Rules, country code, history and the call-screening role must stay | `tools/e2e.sh upgrade` |
| Manual | Real SIM, dual SIM, phone maker's own dialler | Your phone |

They install the release build, optimized by R8 as on Google Play but signed with a throwaway key. The screen tests
use the debug build. The parts of `tools/e2e.sh` run side by side. **Each job must finish within 7 minutes**; if one takes longer,
split it and keep every check.

If the emulator itself crashes or hangs, `tools/e2e.sh` stops within 5 minutes with `STOPPED`. That says nothing
about the app; run the job again.

## 10. Build and release
| Workflow | Trigger | Output |
|---|---|---|
| `android.yml` | Pull requests and `main` with Android changes, or manual | Unit tests, debug APK, unsigned release bundle, emulator tests, screenshots on branch `ci-screenshots` |
| `ios.yml` | Paused. Pull requests and `main` with iOS changes, or manual | Simulator build and unit tests |
| `release.yml` | Android `rX.Y` tag or manual dispatch | Signed `.aab` for manual Play upload, or TestFlight upload. Needs signing secrets |

See [PUBLISHING.md](../store/PUBLISHING.md). Google Play may require a declaration to justify
`READ_CONTACTS`.

## 11. Limitations and next steps
- No schedules.
- Patterns are not checked for catastrophic backtracking.
- Debug APKs from CI are signed with a new key each time, so uninstall before reinstalling.
- iOS UI has not had the redesign that Android has.
