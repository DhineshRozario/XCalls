# NoRing

A call-blocking app for Android and iOS. Blocks a fixed number, a number range or a regular expression.
Design details: [docs/LOW_LEVEL_DESIGN.md](docs/LOW_LEVEL_DESIGN.md).
You can build both apps online with GitHub Actions, so a Windows laptop is enough.

## 1. Set up your laptop (once)
In PowerShell:

```powershell
winget install --id Git.Git -e
winget install --id GitHub.cli -e
```
Close PowerShell, open it again, then sign in:
```powershell
gh auth login
```

## 2. Get the code
If `F:\MyExperiments\NoRing` is empty or does not exist:
```powershell
gh repo clone DhineshRozario/NoRing F:\MyExperiments\NoRing
cd F:\MyExperiments\NoRing
```
If it already has files:
```powershell
cd F:\MyExperiments\NoRing
git status
git pull
```
If `git status` says it is not a repository, rename that folder and clone as above.

## 3. Build the Android app online
```powershell
gh workflow run android.yml
Start-Sleep 10
gh run list --workflow android.yml --limit 1
gh run watch
```
Pick the running build when asked (about 3 minutes). Then download the APK:
```powershell
$id = gh run list --workflow android.yml --status success --limit 1 --json databaseId --jq ".[0].databaseId"
gh run download $id -n noring-debug-apk -D "apk-$id"
explorer "apk-$id"
```

### Install on your phone (Android 10+)
1. Copy `app-debug.apk` to the phone (USB, or upload it to your own Drive).
2. Open it and allow installation from that source.
3. Open NoRing, tap **Turn on protection**, choose NoRing and confirm.
4. To block numbers that are in your Contacts too, tap **Allow** on the contacts card.

Each online build is signed with a new debug key. Uninstall the old version before installing
a new one; this deletes your rules.

## 4. Build the iOS app online
```powershell
gh workflow run ios.yml
Start-Sleep 10
gh run watch
```
This compiles the app and runs its tests on a simulator. It does **not** give you a file you can
install on an iPhone.

To get it on your iPhone you need the Apple Developer Program (US$99 a year). Follow the
App Store section of [store/PUBLISHING.md](store/PUBLISHING.md), add the four secrets, then:
```powershell
gh workflow run release.yml -f platform=ios
```
The build appears in the TestFlight app. This release step has not been run yet.

## 5. How blocking works
| | Android | iOS |
|---|---|---|
| When a call arrives | The phone asks NoRing, which checks your rules | iOS checks a list NoRing loaded earlier |
| After changing rules | Applies at once | The app reloads the list |
| Turn it on | Tap **Turn on protection** | Settings > Apps > Phone > Call Blocking & Identification |

Android lets saved contacts through unless you allow Contacts access.

### Rule format
Write numbers as `+447700900123` or `07700900123`. The default country code is 44.

| Type | Android | iOS |
|---|---|---|
| Fixed number | `+447700900123` | `+447700900123` |
| Range (both ends included, same length) | start `+442079460000`, end `+442079460999` | same |
| Regex (matched against the whole `+44...` number) | `\+44845\d{7}` | `\+4420794600\d{2}`, from `+442079460000` to `+442079460999` |

On iOS a regex needs the from/to range, and all rules together can cover up to 2,000,000 numbers.
Apple developer forum reports say iOS 26 may let a blocked number ring if you have called it before.

## 6. Test it
1. Add a fixed rule for a second phone's number. Check that number is not in your Contacts.
2. Use **Test** in the app: it should say Blocked.
3. Call from the second phone. It should not ring, and the **Activity** tab should list it.

## Cost
GitHub Free gives private repositories 2,000 Actions minutes a month. macOS minutes use them
about 10x faster than Linux minutes.

## If a build fails
```powershell
gh run view --log-failed
```
Paste the output into your chat with Claude.
