# Publishing NoRing

The app ID `io.github.dhineshrozario.noring` cannot be changed after the first upload.

## Before you start
- Put a contact email in PRIVACY.md and host it at a public URL (both stores ask for one).
- Test blocking on a real phone on each platform.

## Google Play
1. Open a Play Console account (one-off US$25) and verify your identity.
2. Create an upload key and keep a safe copy:
   `keytool -genkeypair -v -keystore upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000`
3. Add repository secrets: ANDROID_KEYSTORE_BASE64 (`base64 -i upload.jks`),
   ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS, ANDROID_KEY_PASSWORD.
4. Run Actions > Release > android, download the .aab and upload it in Play Console.
5. New personal accounts: run a closed test with at least 12 testers opted in for 14 days in a row,
   then apply for production access.

## App Store
1. Join the Apple Developer Program (US$99 a year).
2. Register the bundle IDs `io.github.dhineshrozario.noring` and `...noring.CallDirectory`, with the
   App Group `group.io.github.dhineshrozario.noring`. Create the app record in App Store Connect.
3. Create an App Store Connect API key with the Admin role. Add secrets: APPLE_TEAM_ID,
   ASC_KEY_ID, ASC_ISSUER_ID, ASC_KEY_BASE64 (`base64 -i AuthKey_XXXX.p8`).
4. Run Actions > Release > ios. Test the build in TestFlight, then submit it for review.

The Release workflow has not been run, because the secrets do not exist yet.
