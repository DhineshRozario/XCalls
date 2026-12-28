# Build and test Solace

Both apps are built online with GitHub Actions, so a Windows laptop is enough. Back to the
[README](../README.md).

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
If `F:\MyExperiments\XCalls` is empty or does not exist:
```powershell
gh repo clone DhineshRozario/XCalls F:\MyExperiments\XCalls
cd F:\MyExperiments\XCalls
```
If it already has files:
```powershell
cd F:\MyExperiments\XCalls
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
gh run download $id -n xcalls-debug-apk -D "apk-$id"
explorer "apk-$id"
```

### Install on your phone (Android 10+)
1. Copy `app-debug.apk` to the phone (USB, or upload it to your own Drive).
2. Open it and allow installation from that source.
3. Open Solace, tap **Turn on protection**, choose Solace and confirm.
4. To block numbers that are in your Contacts too, turn on **Settings > Apply rules to saved contacts**.

Solace uses the app ID `io.github.dhineshrozario.xcalls`; old NoRing test installs are separate
apps, and their rules are not migrated. Each online debug build is signed with a new key, so
uninstall Solace before installing a later debug build; this deletes Solace's local rules.

### Prepare a Google Play release
The Play release flow uses an Android App Bundle (`.aab`), not the debug APK. Follow
[store/PUBLISHING.md](../store/PUBLISHING.md) to configure signing secrets, then push a tested release
tag such as `r1.0`. The workflow builds a signed AAB artifact; upload it manually to Play Console.

## 4. Build the iOS app online
```powershell
gh workflow run ios.yml
Start-Sleep 10
gh run watch
```
This compiles the app and runs its tests on a simulator. It does **not** give you a file you can
install on an iPhone.

To get it on your iPhone you need the Apple Developer Program (US$99 a year). Follow the
App Store section of [store/PUBLISHING.md](../store/PUBLISHING.md), add the four secrets, then:
```powershell
gh workflow run release.yml -f platform=ios
```
The build appears in the TestFlight app. This release step has not been run yet.

## 5. Test it
### Android
1. Add a fixed rule for a second phone's number. Check that number is not in your Contacts.
2. Use **Settings > Test a number** in the app: it should say Blocked.
3. Call from the second phone. It should not ring, and the **Activity** tab should list it.

### iPhone
1. Add a fixed rule for a second phone's number.
2. Enable Solace under **Call Blocking & Identification** in Settings and confirm the app says
   **Active**.
3. Call from the second phone. It should not ring. iOS does not provide Solace with a blocked-call
   activity log.

## Cost
GitHub Free gives private repositories 2,000 Actions minutes a month. macOS minutes use them
about 10x faster than Linux minutes.

## If a build fails
```powershell
gh run view --log-failed
```
Paste the output into your chat with Claude.
