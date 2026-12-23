# NoRing

A call-blocking app, based on fixed value, range of numbers and a regular expression.

Numbers are normalised to +<country code><number>; the default country code is 44.

## Android (Android 10+)
1. Open the `android` folder in Android Studio and let it sync.
2. Run on a real phone, tap **Enable call blocking** and accept both prompts
   (call screening role, and Contacts so saved callers are screened too).
3. Tests: run `MatcherTest` in Android Studio.

Rules are checked live as each call arrives. Hidden numbers are let through.

## iOS (16+)
1. `brew install xcodegen`, then `cd ios && xcodegen && open CallBlocker.xcodeproj`.
2. Set your signing team on both app targets. Change `com.example.callblocker` to your own ID
   everywhere (project.yml, RuleStore.swift, CallBlockerApp.swift), including the App Group.
3. Run on a real iPhone. Turn the app on under Settings > Apps > Phone >
   Call Blocking & Identification, return to the app and tap **Reload block list**.

### iOS limits
- No app code runs when a call arrives, so every blocked number is loaded in advance.
- A regex rule therefore needs a number block to apply to.
- Rules are capped at 2,000,000 candidate numbers. Apple's real limit is unpublished, and a
  large list may fail to load on an older phone.
- Apple developer forum reports say iOS 26 may let a blocked number ring if you have
  previously called it.

## What has been tested
The Kotlin matching logic passed its 5 tests. The Android UI and service and all of the
Swift code have **not** been compiled or run.

## Before publishing
Add an app icon, use your own bundle/application ID, and write a privacy policy.
