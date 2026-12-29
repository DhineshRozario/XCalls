# Publishing Solace on Google Play

The release guide for Android and iOS. The GitHub Release workflow builds a signed Android App Bundle (AAB)
from a version tag. It never publishes anything: uploading and rolling out are done by hand in Play Console.
[PLAN.md](../docs/PLAN.md) shows the state of each release.

## Download Android and iOS builds

From PowerShell at the repository root, run:

```powershell
.\tools\download-builds.ps1
```

The script uses GitHub CLI authentication to download the latest unexpired artifacts produced from
`main` into `$HOME\Downloads\Solace`:

- `xcalls-debug-apk`: Android debug APK for local testing; it is not the signed Play release AAB.
- `xcalls-ios-ipa`: signed App Store distribution IPA from the iOS Release workflow. Run that
  workflow on `main` with platform `ios`; the IPA artifact is retained before the separate
  TestFlight upload step. This requires the `APPLE_TEAM_ID`, `ASC_KEY_ID`, `ASC_ISSUER_ID`, and
  `ASC_KEY_BASE64` repository Actions secrets.

The repository is public, so the signed IPA artifact is publicly downloadable. Installing it on a
device still follows Apple's App Store/TestFlight signing and distribution rules. The script requires
GitHub CLI and Git for Windows; it can find their default installation directories, but you must
authenticate with `gh auth login` first.

The support contact for the listing and policy is `contactdrexpo@gmail.com`. Current app IDs:

- Android application ID: `io.github.dhineshrozario.xcalls`
- iOS app ID: `io.github.dhineshrozario.xcalls`
- iOS extension ID: `io.github.dhineshrozario.xcalls.CallDirectory`
- iOS App Group: `group.io.github.dhineshrozario.xcalls`

Do not change the Android application ID after creating the Play app. Existing NoRing test builds
use different IDs and will not update to Solace or share their stored rules.

## 1. Create the Solace app in Play Console

The developer account is verified. Create the app in Play Console with the display name **Solace**
and Android application ID above. Choose the default language, app/game type, and free/paid status
carefully; the package name is permanent.

Complete the Play Console setup sections before creating a Closed testing release:

- Store listing: use **Solace** as the app name; add short and full descriptions, app icon,
  screenshots from a real device, category, contact details, and countries/regions.
- App content: content rating, target audience, ads declaration, app access, and any required
  permission declarations.
- Data safety: answer based on the shipped build. Solace processes call screening on-device and
  stores up to 100 Android incoming-call history entries locally; the app does not send these to
  Solace servers. Contacts permission is optional. From
  r2.0 the Google Play in-app update library checks for updates; review
  [what it collects](https://developer.android.com/guide/playcore/in-app-updates#data-safety)
  before answering. Android cloud backup and device-to-device
  transfer are disabled.
- Privacy policy: use the public
  [Solace privacy policy](https://github.com/DhineshRozario/XCalls/blob/main/store/PRIVACY.md) in
  Play Console. Its raw-text fallback is
  `https://raw.githubusercontent.com/DhineshRozario/XCalls/main/store/PRIVACY.md`.

## 2. Create and protect the Android upload key

Keep the upload keystore outside the repository and retain a secure offline copy. Never commit the
keystore, passwords, or encoded key to Git, and never paste them into chat.

In PowerShell on Windows, generate the key outside the checkout:

```powershell
$uploadKey = Join-Path $HOME "xcalls-upload.jks"
keytool -genkeypair -v -keystore $uploadKey -alias xcalls-upload `
  -keyalg RSA -keysize 2048 -validity 10000
$keystoreBase64 = [Convert]::ToBase64String(
  [IO.File]::ReadAllBytes($uploadKey)
)
Set-Clipboard -Value $keystoreBase64
```

If `keytool` is not recognized, it is not installed or is not on `PATH`. Install a JDK (17 or
newer) or create the keystore using Android Studio's **Build > Generate Signed Bundle / APK**
wizard. Do not run the Base64 step unless `Test-Path $uploadKey` returns `True`.

The Base64 value is now on the clipboard. Add these repository secrets in
`DhineshRozario/XCalls` > **Settings** > **Secrets and variables** > **Actions** > **New repository
secret**:

| Secret name | Value |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64-encoded upload keystore from the clipboard |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password chosen when generating the key |
| `ANDROID_KEY_ALIAS` | `xcalls-upload` |
| `ANDROID_KEY_PASSWORD` | Key password chosen when generating the key |

Never share these values. The GitHub Release workflow checks for the
secrets and fails rather than producing a signed bundle if they are absent.

When creating the Play app, opt into Google Play App Signing. Keep the upload key safe: it signs
future uploads, while Google Play manages the app-signing key used for distribution.

## 3. Build the signed AAB

Only create the tag after the source on `main` is the exact release candidate, CI is green, the
privacy policy is publicly hosted, and all four signing secrets are present. Check that `r1.0` has
never been used; release tags are immutable.

From the repository:

```powershell
git checkout main
git pull --ff-only
git tag -a r1.0 -m "Solace r1.0"
git push origin r1.0
```

Pushing the tag runs **Actions > Release**. The workflow validates the `rX.Y` tag format, sets
`versionName` to `r1.0`, assigns an increasing integer `versionCode`, signs the AAB, and uploads
the `xcalls-release-aab` workflow artifact. It does not publish to Play. Do not reuse or move a
published tag; use a new label such as `r1.1` for a later release.

In GitHub, open the successful Release workflow run and download its `xcalls-release-aab` artifact.
Keep the downloaded `.aab` as the release candidate; Google Play requires an AAB for a new app.

## 4. Upload to Closed testing

An internal test is optional. For this new personal developer account, a qualifying Closed test is
required before production access:

1. In Play Console, open **Testing > Closed testing** and create a track.
2. Create a tester list (email list or Google Group), add the testers, and publish the tester
   opt-in link. Testers must opt in through that link with their Google accounts.
3. Create a release, upload the signed `.aab`, add release notes, review the validation messages,
   and start the rollout to the closed track.
4. Confirm at least 12 testers are opted in and keep at least 12 opted in continuously for 14
   consecutive days. Monitor the tester status in Play Console; replacements must opt in too.
5. Use the closed test to verify installation, call-screening role setup, blocking, permissions,
   and the support/privacy information on real devices. Fix any release issue with a new,
   higher-versionCode bundle.

Google's current requirement for new personal accounts is documented at
[App testing requirements for new personal developer accounts](https://support.google.com/googleplay/android-developer/answer/14151465).

### Tell the testers by email

Only after the release is live. Put the addresses in `lld/testers.txt`, one per line, and the message in
`lld/TESTER_EMAIL.txt`, with the subject on the first line. Git ignores that folder; never commit the addresses or the
messages.

```powershell
python tools/email_testers.py          # shows the message and the number of testers, sends nothing
python tools/email_testers.py --test   # sends one copy to yourself
python tools/email_testers.py --send   # asks first, then sends one separate email to each tester
```

Add `--only "*smith@gmail.com"` to email only the addresses that match. For internal testers, add
`--message lld/TESTER_EMAIL_INTERNAL.txt`. Never send that one to closed testers: accepting the internal invitation
removes them from the closed test.

It asks for a Gmail [app password](https://support.google.com/accounts/answer/185833), which is never saved. Running it
again skips everyone who already got the same message.

## 5. Apply for production access and release

After the closed test meets the tester and duration requirements, use the Play Console Dashboard
to apply for production access. Answer Google's questions accurately about the app, tester
recruitment, feedback, and changes made from testing. Production remains unavailable until Google
approves the request.

After approval, create a **Production** release, upload the approved AAB, complete review, and
choose the rollout percentage. A tag or GitHub Actions run never publishes a Play release
automatically.

## Checklist for each release

- [ ] All checks are green on the commit to release
- [ ] Updating from the previous release keeps rules, settings and history
- [ ] Tested on a real phone
- [ ] Store text, screenshots, privacy policy and Data safety answers match this version
- [ ] Version tag pushed once, and the signed AAB downloaded
- [ ] AAB uploaded, release notes added and rollout started

## App Store (separate release)

The iOS release is not part of the Google Play flow. It requires an Apple Developer Program
membership, App Store Connect record, Apple signing credentials, and TestFlight/review. See
`.github/workflows/release.yml` for the iOS workflow and configure Apple secrets only when starting
that release.
