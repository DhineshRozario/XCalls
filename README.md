# NoRing

A call-blocking app, based on fixed value, range of numbers and a regular expression.

Numbers are normalised to +<country code><number>; the default country code is 44.

## Android (Android 10+)
1. Open the `android` folder in Android Studio and let it sync.
2. Run on a real phone, tap **Enable call blocking** and accept the call
   screening role.
3. Tests: run `MatcherTest` in Android Studio.

Rules are checked live as each call arrives. Hidden numbers and callers saved in your
Contacts are let through.

## iOS (16+)
1. `pip install pillow && python3 tools/make_icons.py` to draw the icon.
   Then `brew install xcodegen` and `cd ios && xcodegen && open NoRing.xcodeproj`.
2. Set your signing team on both app targets. The bundle ID is
   `io.github.dhineshrozario.noring`.
3. Run on a real iPhone. Turn the app on under Settings > Apps > Phone >
   Call Blocking & Identification, return to the app and tap **Reload block list**.

### iOS limits
- No app code runs when a call arrives, so every blocked number is loaded in advance.
- A regex rule therefore needs a number block to apply to.
- Rules are capped at 2,000,000 candidate numbers. Apple's real limit is unpublished, and a
  large list may fail to load on an older phone.
- Apple developer forum reports say iOS 26 may let a blocked number ring if you have
  previously called it.

## Builds and publishing
GitHub Actions builds and tests each platform on push. Private repositories on GitHub Free get
2,000 minutes a month, and macOS minutes use them about 10x faster. To publish, see
[store/PUBLISHING.md](store/PUBLISHING.md).
