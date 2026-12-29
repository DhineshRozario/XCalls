<p align="center">
  <img src="store/images/feature-graphic-1024x500.png" alt="Solace: a calmer way to block calls" width="100%">
</p>

<p align="center">
  <b>Block unwanted calls by number, range, first digits or pattern.</b><br>
  No account. No ads. No tracking. Your rules and call history stay on your phone, encrypted.
</p>

<p align="center">
  <a href="https://github.com/DhineshRozario/XCalls/actions/workflows/android.yml"><img src="https://github.com/DhineshRozario/XCalls/actions/workflows/android.yml/badge.svg?branch=main" alt="Android build status"></a>
  <img src="https://img.shields.io/badge/Android-10%2B-1F2A5C" alt="Android 10 or newer">
  <img src="https://img.shields.io/badge/iOS-16%2B-1F2A5C" alt="iOS 16 or newer">
  <img src="https://img.shields.io/badge/internet%20permission-none-2E7D4F" alt="No internet permission on Android">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-FF6B57" alt="MIT license"></a>
</p>

<p align="center">
  <a href="#features">Features</a> &nbsp;·&nbsp;
  <a href="#how-a-call-is-decided">How it works</a> &nbsp;·&nbsp;
  <a href="#privacy">Privacy</a> &nbsp;·&nbsp;
  <a href="#get-started">Get started</a> &nbsp;·&nbsp;
  <a href="docs/PLAN.md">Plan</a> &nbsp;·&nbsp;
  <a href="docs/BUILDING.md">Build it</a>
</p>

<table align="center">
  <tr>
    <td align="center"><img src="docs/images/rules.png" alt="Rules tab: each rule rings, silences or blocks and has its own switch" width="200"></td>
    <td align="center"><img src="docs/images/add-rule.png" alt="Adding a rule that silences numbers starting with the same digits" width="200"></td>
    <td align="center"><img src="docs/images/settings.png" alt="Settings for protection, contacts, notifications and permissions" width="200"></td>
    <td align="center"><img src="docs/images/dark.png" alt="Rules tab in dark mode" width="200"></td>
  </tr>
  <tr>
    <td align="center"><b>Your rules</b></td>
    <td align="center"><b>Add a rule</b></td>
    <td align="center"><b>Settings</b></td>
    <td align="center"><b>Dark mode</b></td>
  </tr>
</table>

> [!NOTE]
> Version r1.0 is in an invitation-only closed test on Google Play. Features marked
> **r2.0** are built and tested here, and are not in the test version yet. Screenshots show r2.0 on Android.

## Features

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🚫 Block by rule</h3>
      <ul>
        <li><b>One number</b>, such as <code>07700 900123</code></li>
        <li><b>A range</b>, from a first to a last number, even a billion numbers wide on Android</li>
        <li><b>Starts with</b>, such as <code>0845</code> or <code>+1</code> <sub><b>r2.0</b></sub></li>
        <li><b>A pattern</b> (regular expression), for full control</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🎛️ Control each rule</h3>
      <ul>
        <li>Choose <b>block</b>, <b>silence</b> or <b>always ring</b> for each rule <sub><b>r2.0</b></sub></li>
        <li>Turn a rule off without deleting it <sub><b>r2.0</b></sub></li>
        <li>Tap a rule to edit it <sub><b>r2.0</b></sub></li>
        <li>Delete a rule, and undo if it was a mistake</li>
        <li>Block a caller straight from the call history</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td valign="top">
      <h3>🛡️ Protection switch <sub>r2.0</sub></h3>
      <ul>
        <li>Turn all protection on or off at any time</li>
        <li>While it is off, every call rings</li>
        <li>Your rules and settings are kept for later</li>
      </ul>
    </td>
    <td valign="top">
      <h3>🔕 Unknown and hidden callers <sub>r2.0</sub></h3>
      <ul>
        <li>Choose <b>ring</b>, <b>silence</b> or <b>block</b> for each</li>
        <li>A silenced call does not ring, but still shows on screen and in the call log</li>
        <li>Solace warns you first, because you could miss a wanted call</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td valign="top">
      <h3>👥 Saved contacts</h3>
      <ul>
        <li>People in your contacts always ring by default. Android 10 needs Contacts access for this</li>
        <li>You can choose to apply your rules to them too</li>
        <li>They are never treated as unknown callers</li>
      </ul>
    </td>
    <td valign="top">
      <h3>🔎 Test a number</h3>
      <ul>
        <li>Open it from Settings <sub><b>r2.0</b></sub></li>
        <li>Type any number to see what would happen to the call</li>
        <li>See the reason, such as the exact rule that blocks it</li>
        <li>It uses the same logic as real calls</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td valign="top">
      <h3>📋 Call history</h3>
      <ul>
        <li>The last 100 checked calls: blocked, silenced or allowed</li>
        <li>A repeat caller is listed once, with a count; tap to see each call <sub><b>r2.0</b></sub></li>
        <li>Stored only on your phone, and cleared whenever you like</li>
        <li>Can be turned off completely <sub><b>r2.0</b></sub></li>
      </ul>
    </td>
    <td valign="top">
      <h3>⬆️ Update reminders <sub>r2.0</sub></h3>
      <ul>
        <li>See when a new version is on Google Play</li>
        <li>Update, be reminded tomorrow, or turn reminders off</li>
        <li>The app never makes you wait for an update</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td valign="top">
      <h3>🔔 Quiet notifications <sub>r2.0</sub></h3>
      <ul>
        <li>Know when a call was blocked or silenced, without a sound</li>
        <li>One notification per caller, with a count</li>
        <li>Off until you turn it on</li>
      </ul>
    </td>
    <td valign="top">
      <h3>🔒 Encrypted on your phone <sub>r2.0</sub></h3>
      <ul>
        <li>Rules, settings and history are encrypted</li>
        <li>They can only be opened on the same phone</li>
        <li>Uninstalling Solace deletes them</li>
      </ul>
    </td>
  </tr>
</table>

<details>
<summary><b>Android and iPhone compared</b></summary>
<br>

| | Android | iPhone |
|---|:---:|:---:|
| Block a number, a range or a pattern | ✅ | ✅ |
| "Starts with" rules | ✅ | Use a range |
| Turn single rules on or off, edit rules | ✅ | – |
| Silence instead of block, for each rule | ✅ | Not offered by iOS |
| Silence or block unknown and hidden callers | ✅ | – |
| Call history and notifications | ✅ | Not offered by iOS |
| Encrypted saved data | ✅ | – |
| Very large ranges | ✅ | Up to 2,000,000 numbers |
| When rules are checked | As each call arrives | From a list loaded earlier |

Apple developer forum reports say iOS 26 may let a blocked number ring if you have called it before.

</details>

<details>
<summary><b>How to write rules</b></summary>
<br>

Write numbers with a country code, as `+447700900123`, or the way you dial them at home, as `07700900123`. On
Android, Solace asks for your region on first start, and you can add more in Settings. With more than one region,
a rule for a number without a country code says which one it means. In India, `98765 43210` works without the 0.

| Type | Example | Notes |
|---|---|---|
| Number | `07700900123` | |
| Range | `02079460000` to `02079460999` | Both ends included; same number of digits |
| Starts with | `0845` or `+44845` | Android only; begin with 0 or + |
| Pattern | `\+44845\d{7}` or `0845\d{7}` | Must match the whole number; iPhone also needs a range |

</details>

## How a call is decided

On Android, the first step that applies decides. If anything goes wrong, the call rings.

```mermaid
flowchart LR
  A([Incoming call]) --> B{Protection on?}
  B -- No --> R([Ring])
  B -- Yes --> H{Number hidden?}
  H -- Yes --> HS([Your hidden-number choice])
  H -- No --> C{Saved contact, and rules<br/>do not apply to contacts?}
  C -- Yes --> R
  C -- No --> M{Rule matches?}
  M -- Yes --> X([Block, silence or ring,<br/>as the rule says])
  M -- No --> K{Saved contact?}
  K -- Yes --> R
  K -- No --> U([Your unknown-caller choice])
```

If several rules match, ring wins over block, and block over silence. Outgoing calls are never touched.

## Privacy

- **No internet permission on Android.** Solace cannot go online by itself.
- **No account, ads, analytics or tracking.**
- **Encrypted storage on Android** <sub>r2.0</sub>, with a key that cannot leave the phone.
- **Contacts access is optional**, and contacts are only looked up on the phone.
- The Google Play Store app does the update check. Your rules, numbers and history are not part of it.

Read the full [privacy policy](store/PRIVACY.md).

## Get started

1. Open Solace and tap **Turn on protection**.
2. Choose Solace as your caller ID and spam app.
3. Tap **Add rule**, then try a number in **Settings > Test a number**.

On iPhone, turn Solace on in **Settings > Apps > Phone > Call Blocking & Identification** (on iOS 16 and
17: **Settings > Phone**).

To install a test build yourself, see [Build and test Solace](docs/BUILDING.md).

## Project

| Read this | For |
|---|---|
| [Plan](docs/PLAN.md) | What is done, what is next and open decisions |
| [Requirements](docs/REQUIREMENTS.md) | Exact behaviour and acceptance checks |
| [Design](docs/LOW_LEVEL_DESIGN.md) | How the apps work inside |
| [Build and test](docs/BUILDING.md) | Building online and installing on a phone |
| [Publishing](store/PUBLISHING.md) | Signing and store releases |
| [Contributing](CONTRIBUTING.md) | Folder guide and how to propose a change |
| [Security](SECURITY.md) | Reporting a problem privately |
| [Compliance](docs/COMPLIANCE.md) | Privacy, accessibility and legal checklist |

Android is written in Kotlin with Jetpack Compose, and iOS in Swift with SwiftUI. Released under the
[MIT license](LICENSE). Libraries keep
their own licences, listed in the [third-party notices](THIRD_PARTY_NOTICES.md).
