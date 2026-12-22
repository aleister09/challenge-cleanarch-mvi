# CLAUDE.md

Native Android app with three screens: Splash, multi-user Login and a list of 500 transactions per user. It works offline; the data comes from JSON files inside the app.

Kotlin, Jetpack Compose, Material 3, Navigation 3, Hilt, Clean Architecture and MVI.

## Commands

```
./gradlew ktlintFormat          # format the code
./gradlew ktlintCheck           # check the format
./gradlew testDebugUnitTest     # unit tests of the Android modules
./gradlew :core:domain:test     # unit tests of the domain
./gradlew lintDebug             # Android lint
./gradlew assembleDebug         # build
```

Before each commit:

```
./gradlew ktlintFormat ktlintCheck testDebugUnitTest :core:domain:test lintDebug assembleDebug
```

## Modules

| Module | Contents |
| --- | --- |
| `:app` | `MainActivity`, navigation and the Hilt graph |
| `:feature:auth` | Splash and Login |
| `:feature:transactions` | Transaction list |
| `:core:domain` | Models, contracts and use cases, in pure Kotlin |
| `:core:data` | JSON, simulated server, encrypted session and repositories |
| `:core:designsystem` | Material 3 theme and components |
| `:core:mvi` | Base class for the ViewModels |
| `:core:testing` | Shared fakes and rules, only for tests |

Shared Gradle configuration lives in `build-logic/`. Versions live in `gradle/libs.versions.toml`.

## Architecture rules

- `:core:domain` does not depend on Android or on any other module.
- `:feature` modules do not depend on `:core:data` or on each other.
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
- Tests use fakes from `:core:testing`, not mocks.
- Do not mention real companies or brands in code, documents, test data, commits or pull requests.
- Kotlin stays on 2.4 until Hilt can read 2.5 metadata.

## Documents

Read the matching document before you change that part. If you change the behavior, update the document and the tests in the same pull request.

- `docs/architecture.md`: modules, dependencies, MVI flow and where each thing goes.
- `docs/security.md`: user isolation, simulated server, risks and limits.

Each flow gets its own document in `docs/`, added together with its code.

## Skills

`.claude/skills/` holds copies of five official Android skills: `testing-setup`, `navigation-3`, `jetpack-compose-performance`, `edge-to-edge` and `r8-analyzer`. Do not edit them; `.claude/skills/README.md` records their version.

If a skill contradicts this file or the documents, this file and the documents win.

For example, `testing-setup` suggests JaCoCo, Robolectric and an `AGENTS.md`. This project does not use them unless someone asks for them.
