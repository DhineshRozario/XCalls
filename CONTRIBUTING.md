# Contributing to Solace

Bug reports, ideas and pull requests are welcome. For anything larger than a small fix, please open an issue
first, so that the approach is agreed before you spend time on it.

## Find your way around

| Folder | Contents |
|---|---|
| `android/` | The Android app (Kotlin, Jetpack Compose) and its tests |
| `ios/` | The iPhone app (Swift, SwiftUI) and its Call Directory extension |
| `docs/` | [Plan](docs/PLAN.md), [requirements](docs/REQUIREMENTS.md), [design](docs/LOW_LEVEL_DESIGN.md) and [build guide](docs/BUILDING.md) |
| `store/` | Google Play text and images, [privacy policy](store/PRIVACY.md) and [publishing guide](store/PUBLISHING.md) |
| `tools/` | Emulator tests, icon generator and build downloader |

## Make a change

1. Create a branch from `main`, such as `feat/allow-list` or `fix/range-check`.
2. Make the change and add a test for it. [Build and test Solace](docs/BUILDING.md) explains how to build.
3. If behaviour changes, update the requirements, the design and the plan in the same pull request.
4. Open a pull request to `main`. All checks must pass. It is merged as one squashed commit.

## Rules that keep Solace trustworthy

- **When in doubt, the call rings.** An error must never block or silence a call.
- **Nothing leaves the phone.** No internet permission on Android, no analytics and no tracking.
- **Updates never lose data.** `tools/e2e.sh upgrade` updates the r1.0 app to your version and checks this.
- **Keep it simple.** Do not add a setting, dependency or layer that the change does not need.

Use made-up numbers in tests and examples, such as `07700 900123`, which is reserved for that. Never commit
real numbers, keys, passwords or signed builds.

By contributing, you agree that your work is released under the [MIT license](LICENSE).
