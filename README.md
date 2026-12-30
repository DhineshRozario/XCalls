<p align="center">
  <img src="store/images/feature-graphic-1024x500.png" alt="Solace: a calmer way to block calls" width="100%">
</p>

<p align="center">
  <b>Block unwanted calls by number, range, first digits, country or pattern.</b><br>
  No account. No ads. No tracking. Your rules and call history stay on your phone, encrypted.
</p>

<p align="center">
  <a href="https://github.com/DhineshRozario/solace/actions/workflows/android.yml"><img src="https://github.com/DhineshRozario/solace/actions/workflows/android.yml/badge.svg?branch=main" alt="Android build status"></a>
  <img src="https://img.shields.io/badge/Android-10%2B-1F2A5C" alt="Android 10 or newer">
  <img src="https://img.shields.io/badge/internet%20permission-none-2E7D4F" alt="No internet permission on Android">
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-FF6B57" alt="MIT license"></a>
</p>

<p align="center">
  <a href="#features">Features</a> &nbsp;·&nbsp;
  <a href="#how-a-call-is-decided">How it works</a> &nbsp;·&nbsp;
  <a href="#privacy">Privacy</a> &nbsp;·&nbsp;
  <a href="#get-started">Get started</a> &nbsp;·&nbsp;
  <a href="https://dhineshrozario.github.io/solace/">Website</a> &nbsp;·&nbsp;
  <a href="https://dhineshrozario.github.io/solace/help/">Help</a> &nbsp;·&nbsp;
  <a href="https://dhineshrozario.github.io/solace/contact/">Contact us</a> &nbsp;·&nbsp;
  <a href="docs/BUILDING.md">Build it</a>
</p>

<table align="center">
  <tr>
    <td align="center"><img src="https://dhineshrozario.github.io/solace/latest/android-14/show-rules.png" alt="Rules tab: each rule silences or blocks and has its own switch" width="200"></td>
    <td align="center"><img src="https://dhineshrozario.github.io/solace/latest/android-14/show-add-rule.png" alt="Adding a rule that silences numbers starting with the same digits" width="200"></td>
    <td align="center"><img src="https://dhineshrozario.github.io/solace/latest/android-14/show-settings.png" alt="Settings for protection, contacts, notifications and permissions" width="200"></td>
    <td align="center"><img src="https://dhineshrozario.github.io/solace/latest/android-14/show-dark.png" alt="Rules tab in dark mode" width="200"></td>
  </tr>
  <tr>
    <td align="center"><b>Your rules</b></td>
    <td align="center"><b>Add a rule</b></td>
    <td align="center"><b>Settings</b></td>
    <td align="center"><b>Dark mode</b></td>
  </tr>
</table>

<details open>
<summary><b>Pictures from the latest test run</b></summary>
<br>
<p>Taken on simulated phones with every new version. They load from the <a href="https://dhineshrozario.github.io/solace/pictures/">pictures page</a>, which has the newest runs, Android 10 and Android 14.</p>
<p>
  <img src="https://dhineshrozario.github.io/solace/latest/android-14/rule-list.png" alt="Rules, one of them turned off" width="180">
  <img src="https://dhineshrozario.github.io/solace/latest/android-14/rules-with-hours.png" alt="A country blocked at night" width="180">
  <img src="https://dhineshrozario.github.io/solace/latest/android-14/exceptions.png" alt="Exceptions" width="180">
  <img src="https://dhineshrozario.github.io/solace/latest/android-14/activity.png" alt="Checked calls" width="180">
  <img src="https://dhineshrozario.github.io/solace/latest/android-14/widget.png" alt="The Solace widget on a home screen" width="180">
  <img src="https://dhineshrozario.github.io/solace/latest/android-14/icon-menu.png" alt="The menu after a long press on the Solace icon" width="180">
  <img src="https://dhineshrozario.github.io/solace/latest/android-14/update-available.png" alt="The message that a new version is on Google Play" width="180">
</p>
</details>

> [!NOTE]
> Version r2.1 is in an invitation-only closed test on Google Play. **r2.0** marks what is new since r1.0.
> **r2.2** and **r2.3** come next. **1.0.0** will be the first official release. Screenshots come from the latest build, so they
> can show those already.

## Features

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🚫 Block by rule</h3>
      <ul>
        <li><b>One number</b>, such as <code>07700 900123</code></li>
        <li><b>A range</b>, from a first to a last number, even a billion numbers wide</li>
        <li><b>Starts with</b>, such as <code>0845</code> or <code>+1</code> <sub><b>r2.0</b></sub></li>
        <li><b>A pattern</b> (regular expression), for full control</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🎛️ Control each rule</h3>
      <ul>
        <li>Choose <b>block</b> or <b>silence</b> for each rule <sub><b>r2.0</b></sub></li>
        <li>Turn a rule off without deleting it <sub><b>r2.0</b></sub></li>
        <li>Block a whole country <sub><b>r2.1</b></sub></li>
        <li>Let a rule work only at certain hours, such as 22:00 to 09:00 <sub><b>r2.1</b></sub></li>
        <li>Make schedules with days and hours, such as Night, Work or Weekend, and use them in any rule <sub><b>r2.3</b></sub></li>
        <li>Tap a rule to edit it <sub><b>r2.0</b></sub></li>
        <li>Delete a rule, and undo if it was a mistake</li>
        <li>Block a caller straight from the call history</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td colspan="2" valign="top">
      <h3>⭐ Exceptions <sub>r2.1</sub></h3>
      <ul>
        <li>Callers on this list win over every rule: they ring, or you choose silence or block</li>
        <li>Choose a contact or a recent caller, or type a number, a range or a pattern</li>
        <li>Let all your favourites, or a contact group such as Family, always ring</li>
        <li>Turn off one exception, or the whole list in Settings, without deleting anything</li>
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
        <li>You can choose to apply your rules to them too. This needs Contacts access; from Android 11, Solace cannot
          block a saved contact without it</li>
        <li>To stop just one contact, add it as an exception set to <b>Block</b> or <b>Silence</b> <sub>r2.1</sub></li>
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
  <tr>
    <td valign="top">
      <h3>🏠 On your home screen <sub>r2.2</sub></h3>
      <ul>
        <li>Long press the Solace icon to add a rule or an exception, test a number, or see checked calls</li>
        <li>A widget with a switch for protection. It shows when a call was last stopped, never a number</li>
        <li>Made larger, the widget has the same four actions as the icon</li>
        <li><a href="https://dhineshrozario.github.io/solace/help/#home">How to add the widget</a></li>
      </ul>
    </td>
    <td valign="top">
      <h3>🎨 Easy on the eyes <sub>r2.1</sub></h3>
      <ul>
        <li>Light, dark, or the same as your phone</li>
        <li>Close the sections you do not need; Solace remembers it</li>
        <li><a href="https://dhineshrozario.github.io/solace/help/">Help</a> with examples, one tap away in Settings</li>
      </ul>
    </td>
  </tr>
</table>

<details open>
<summary><b>How to write rules</b></summary>
<br>

Write numbers with a country code, as `+447700900123`, or the way you dial them at home, as `07700900123`.
Solace asks for your region on first start, and you can add more in Settings. With more than one region,
a rule for a number without a country code says which one it means. In India, `98765 43210` works without the 0.

| Type | Example | Notes |
|---|---|---|
| Number | `07700900123` | |
| Range | `02079460000` to `02079460999` | Both ends included; same number of digits |
| Starts with | `0845` or `+44845` | Begin with 0 or + |
| Pattern | `\+44845\d{7}` or `0845\d{7}` | Must match the whole number |

</details>

## How a call is decided

The first step that applies decides. If anything goes wrong, the call rings.

```mermaid
flowchart LR
  A([Incoming call]) --> B{Protection on?}
  B -- No --> R([Ring])
  B -- Yes --> H{Number hidden?}
  H -- Yes --> HS([Your hidden-number choice])
  H -- No --> E{On your exception list?}
  E -- Yes --> ES([Ring, silence or block,<br/>as the exception says])
  E -- No --> F{Favourite or contact group<br/>that always rings?}
  F -- Yes --> R
  F -- No --> C{Saved contact, and rules<br/>do not apply to contacts?}
  C -- Yes --> R
  C -- No --> M{Rule matches<br/>at this time?}
  M -- Yes --> X([Block or silence,<br/>as the rule says])
  M -- No --> K{Saved contact?}
  K -- Yes --> R
  K -- No --> U([Your unknown-caller choice])
```

If several rules match, block wins over silence. If several exceptions match, a single number wins over a range or
pattern, then ring over block, and block over silence. Outgoing calls are never touched.

## Privacy

- **No internet permission.** Solace cannot go online by itself.
- **No account, ads, analytics or tracking.**
- **Encrypted storage** <sub>r2.0</sub>, with a key that cannot leave the phone.
- **Contacts access is optional**, and contacts are only looked up on the phone. You can choose one contact for an exception without it.
- The Google Play Store app does the update check. Your rules, numbers and history are not part of it.

Read the full [privacy policy](https://dhineshrozario.github.io/solace/privacy/).

## Get started

1. Open Solace and tap **Turn on protection**.
2. Choose Solace as your caller ID and spam app.
3. If you want, allow **Contacts** access under **Settings > Permissions**. Solace then recognises your saved contacts,
   favourites and groups. You can say no, or take it back at any time.
4. Tap **Add rule**, then try a number in **Settings > Test a number**.

> [!IMPORTANT]
> **Your contacts are never shared.** Solace only looks up the caller's number in your contacts, on your phone. It has no
> internet permission, so it cannot upload them. On Android 10, a rule can also block a saved contact until you allow
> this access.

To install a test build yourself, see [Build and test Solace](docs/BUILDING.md).

## Project

| Read this | For |
|---|---|
| [Requirements and plan](docs/REQUIREMENTS.md) | Exact behaviour, what comes next, and the decisions so far |
| [Design](docs/LOW_LEVEL_DESIGN.md) | How the app works inside |
| [Build and test](docs/BUILDING.md) | Building online and installing on a phone |
| [Contributing](CONTRIBUTING.md) | Folder guide and how to propose a change |
| [Security](https://dhineshrozario.github.io/solace/security/) | Reporting a problem privately |

Solace is written in Kotlin with Jetpack Compose. Released under the
[MIT license](LICENSE). Libraries keep
their own licences, listed in the [third-party notices](https://dhineshrozario.github.io/solace/licences/).
