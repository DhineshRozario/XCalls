# Compliance checklist

What applies to Solace, and how it is met. Check it again before each release, and whenever Solace gains an
account, internet access, payments, adverts or a website. This is a working checklist, not legal advice.

| Topic | Applies | How it is met |
|---|---|---|
| Privacy policy | Yes | [PRIVACY.md](../store/PRIVACY.md), linked in the app's Settings and in the store |
| Terms and conditions | No separate terms | Free app without accounts or payments. The [MIT license](../LICENSE) and the store's own terms apply |
| Cookie policy and consent | No | No website, cookies or web views. The app saves only what the user's own rules and settings need |
| Refund policy | No | Nothing is sold |
| Consent in forms | Contacts only | The app explains why before Android asks. Saying no keeps every feature that does not need contacts |
| Only necessary data | Yes | Rules, settings and the last 100 calls, on the phone only. History can be turned off |
| Analytics and tracking | None | No analytics, adverts or crash reporting. No internet permission on Android |
| Third-party code | Yes | Listed in the [notices](../THIRD_PARTY_NOTICES.md). The Play Store app does the update check |
| Accessibility | Yes | See below |
| Claims and reviews | Yes | Store text describes only what is built and tested, with its limits. No reviews, ratings or awards are quoted, and testers are never paid or asked for good reviews |
| Image rights | Yes | Own icon and artwork, own screenshots, made-up phone numbers |
| Contact details | Yes | Email in the policy, the store and [SECURITY.md](../SECURITY.md) |

## Accessibility

- Text contrast is at least 6:1 in light and dark mode, and outlines at least 4:1. WCAG AA asks for 4.5:1 and 3:1.
- Colour is never the only signal: blocked, silenced and off are also written out.
- Every button has a text label or a description that names the rule or caller it changes.
- Headings are marked for screen readers, and form errors are read out.
- Forms use standard fields with visible labels and the phone keyboard for numbers.
- Every README image has alt text, and the text for store images is in [LISTING.md](../store/LISTING.md).

Before each release, go through the app once with TalkBack, once with the largest text size and once with a
keyboard. The automated tests do not cover this.
