# Build and test Solace

The app is built online with GitHub Actions, so a Windows laptop is enough. Back to the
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
Open PowerShell in the folder where you keep your projects:
```powershell
gh repo clone DhineshRozario/solace
cd solace
```
To update it later, run `git pull` inside the `solace` folder.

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
gh run download $id -n solace-debug-apk -D "apk-$id"
explorer "apk-$id"
```

### Install on your phone (Android 10+)
1. Copy `app-debug.apk` to the phone (USB, or upload it to your own Drive).
2. Open it and allow installation from that source.
3. Open Solace, tap **Turn on protection**, choose Solace and confirm.
4. To block numbers that are in your Contacts too, turn on **Settings > Apply rules to saved contacts**.

Each online debug build is signed with a new key, so
uninstall Solace before installing a later debug build; this deletes Solace's local rules.

## 4. Test it
1. Add a fixed rule for a second phone's number. Check that number is not in your Contacts.
2. Use **Settings > Test a number** in the app: it should say Blocked.
3. Call from the second phone. It should not ring, and the **Activity** tab should list it.

## If a build fails
```powershell
gh run view --log-failed
```
This shows only the steps that failed.
