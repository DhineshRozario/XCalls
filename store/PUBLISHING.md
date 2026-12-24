# Publishing XCalls

The Android application ID is `io.github.dhineshrozario.xcalls`; the iOS bundle IDs are
`io.github.dhineshrozario.xcalls` and `io.github.dhineshrozario.xcalls.CallDirectory`.
The iOS App Group is `group.io.github.dhineshrozario.xcalls`. Register these identities before the
first store upload; store identifiers cannot be changed after publication.
Existing NoRing test builds use different IDs and will not update to XCalls or share their stored
rules. Create the Play Console app and App Store Connect record using the XCalls IDs above.

## Before you start
- Put a contact email in PRIVACY.md and host it at a public URL (both stores ask for one).
- Test blocking on a real phone on each platform.

## Google Play
1. Open a Play Console account (one-off US$25) and verify your identity.
2. Create an upload key and keep a safe copy:
   `keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000`
3. Add repository secrets: ANDROID_KEYSTORE_BASE64 (`base64 -i upload.jks`),
   ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS, ANDROID_KEY_PASSWORD.
4. After the release commit is tested, create and push a version tag such as `r1.0`:
   `git tag -a r1.0 -m "XCalls r1.0"` then `git push origin r1.0`.
   The tag triggers Actions > Release, which builds a signed AAB with `versionName=r1.0` and an
   increasing integer `versionCode`. Download the `xcalls-release-aab` artifact and upload the
   `.aab` manually in Play Console; Play does not accept an APK for a new app.
   For later releases, use a new tag such as `r1.1` or `r2.0`; do not reuse or move a published tag.
5. New personal accounts: run a closed test with at least 12 testers opted in for 14 days in a row,
   then apply for production access.

## App Store
1. Join the Apple Developer Program (US$99 a year).
2. Register the bundle IDs `io.github.dhineshrozario.xcalls` and
   `io.github.dhineshrozario.xcalls.CallDirectory`, with the App Group
   `group.io.github.dhineshrozario.xcalls`. Create the app record in App Store Connect.
3. Create an App Store Connect API key with the Admin role. Add secrets: APPLE_TEAM_ID,
   ASC_KEY_ID, ASC_ISSUER_ID, ASC_KEY_BASE64 (`base64 -i AuthKey_XXXX.p8`).
4. Run Actions > Release > ios. Test the build in TestFlight, then submit it for review.

The Release workflow has not been run, because the secrets do not exist yet.
