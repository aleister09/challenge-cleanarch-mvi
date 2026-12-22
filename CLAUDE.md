# CLAUDE.md

Native Android app with three screens: Splash, multi-user Login and a list of 500 transactions per user. It works offline; the data comes from JSON files inside the app.

Kotlin, Jetpack Compose, Material 3, Navigation 3, Hilt, Clean Architecture and MVI.

## Commands

```
./gradlew ktlintFormat          # format the code
./gradlew ktlintCheck           # check the format
./gradlew testDebugUnitTest     # unit tests of the Android modules
./gradlew :core:domain:test     # unit tests of the shared domain
./gradlew lintDebug             # Android lint
./gradlew assembleDebug         # build
./gradlew assembleRelease       # build with R8, signed with the debug key
./gradlew connectedDebugAndroidTest   # Keystore, screen and end-to-end tests, need an emulator or a device
```

Before each commit:

```
./gradlew ktlintFormat ktlintCheck testDebugUnitTest :core:domain:test lintDebug assembleDebug
```

## Modules

| Module | Contents |
| --- | --- |
| `:app` | `MainActivity`, Splash, navigation and the Hilt graph |
| `:feature:auth` | Login and lockout |
| `:feature:transactions` | Transaction list and amounts |
| `:core:domain` | User, session and `Outcome`, in pure Kotlin |
| `:core:data` | Encrypted session and simulated server |
| `:core:designsystem` | Material 3 theme and components |
| `:core:mvi` | Base class for the ViewModels |
| `:core:testing` | Shared fakes and rules, only for tests |

Each feature is one module with three packages: `domain` (models, contracts, errors and use cases), `data` (repositories) and `presentation` (screens and ViewModels). `:core` holds only what several features share.

Shared Gradle configuration lives in `build-logic/`. Versions live in `gradle/libs.versions.toml`.

## Architecture rules

- `:core:domain` does not depend on Android or on any other module.
- The `domain` package of a feature imports only `:core:domain`: no Android, `data` or `presentation`.
- The `presentation` package does not import `data` or `:core:data`. The compiler does not check the layers inside a feature; `LayersTest` in `:app` does.
- Features do not depend on each other.
- Each screen defines `Intent`, `State` and `Effect`. The reducer is a pure function.
- Expected errors are sealed types in the domain, not exceptions.
- Amounts are integers in cents, never `Double` or `Float`.
- Time comes from an injected clock, so that lockout and expiry can be tested.
- Screens use the components, colors and spacing of `:core:designsystem`, with no hardcoded values.

## Security rules

- A user's transaction never reaches another user. No presentation or domain function takes a user id to request transactions: the identity comes from the session.
- Never log passwords, tokens, amounts or transaction data.
- The password lives only in the text field. Keep it out of `State`, `SavedStateHandle` and `rememberSaveable`.
- Do not add the Internet permission.
- Do not use `EncryptedSharedPreferences`; it is deprecated. Use Android Keystore.

## Conventions

- Write code, test names, commits and this file in English. Write `docs/`, the README files and the UI text in Spanish.
- Commits follow Conventional Commits, for example `feat(auth): add login screen`. Each commit compiles and includes its tests.
- Pull requests are in Spanish and follow `.github/pull_request_template.md`. Check an item only after you verify it, and merge without squash.
- Tests use fakes, not mocks. The fakes of a feature live in its `src/test`; shared ones live in `:core:testing`. Instrumented tests are in `src/androidTest` and draw each screen with a given state; `MultiUserTest` in `:app` runs the whole app with its real Hilt graph. Tests that need the real data layer use `PhoneDataLayer`, from the test fixtures of `:core:data`.
- Do not mention real companies or brands in code, documents, test data, commits or pull requests.
- Kotlin stays on 2.4 until Hilt can read 2.5 metadata.

## Documents

Read the matching document before you change that part. If you change the behavior, update the document and the tests in the same pull request.

- `docs/ai-usage.md`: prompts of each phase and tokens used.
- `docs/architecture.md`: modules, dependencies, MVI flow and where each thing goes.
- `docs/decisions.md`: every technical decision, its reason and its cost.
- `docs/demo-data.md`: demo users, the JSON files and the script that creates them.
- `docs/domain.md`: entities, their fields and their rules.
- `docs/implementation-plan.md`: the original plan, kept as a record. Do not update it; the other documents win.
- `docs/login.md`: login flow, lockout rules and errors.
- `docs/security.md`: user isolation, simulated server, risks and limits.
- `docs/session.md`: session expiry, activity, logout and navigation.
- `docs/splash.md`: first destination and the splash of Android.
- `docs/transactions.md`: how transactions load, owner check and errors.

Each flow gets its own document in `docs/`, added together with its code.

When a document mentions a domain entity, link to its section in `docs/domain.md` instead of describing its fields again.

## Skills

`.claude/skills/` holds copies of five official Android skills: `testing-setup`, `navigation-3`, `jetpack-compose-performance`, `edge-to-edge` and `r8-analyzer`. Do not edit them; `.claude/skills/README.md` records their version.

If a skill contradicts this file or the documents, this file and the documents win.

For example, `testing-setup` suggests JaCoCo, Robolectric and an `AGENTS.md`. This project does not use them unless someone asks for them.
