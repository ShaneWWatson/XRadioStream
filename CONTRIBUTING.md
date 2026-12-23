# Contributing to XRadioStream

Thanks for your interest in improving XRadioStream. This guide covers how to set up the project,
the conventions the code follows, and what a pull request needs before it can be merged.

## Ways to contribute

- **Report a bug.** Open an issue with your Android version, device or emulator, the stream
  protocol (HTTP or HTTPS), what you expected, what happened, and a logcat excerpt if you have one.
  Remove your server's address or credentials before posting.
- **Suggest a feature.** Open an issue describing the problem it solves before you start on a
  large change, so the approach can be agreed first.
- **Send a pull request** for a bug fix, a feature that has been discussed, documentation, or
  tests.

## Development setup

Follow [Getting started](README.md#getting-started) in the README. In short:

1. Install Android Studio, Android SDK Platform 37.2 and JDK 17 (or 21).
2. Clone the repository and open it in Android Studio.
3. Let Gradle sync, then run the `app` configuration.

Never commit `local.properties`, `.idea/` files, signing keys, keystores, or real stream server
credentials. They are listed in `.gitignore`.

## Branches and commits

- Branch from `main` and give the branch a short descriptive name, such as
  `fix/buffering-status` or `feature/sleep-timer`.
- Keep each commit focused on one change.
- Write commit messages in the imperative mood with a short summary line (about 72 characters
  or fewer), then a blank line and any detail:

  ```text
  Show stream title from ICY metadata

  Read the title from MediaMetadata and fall back to the
  configured station name when the server sends none.
  ```

## Code style

- **Kotlin:** follow the official
  [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html)
  (`kotlin.code.style=official` is set in `gradle.properties`). Use Android Studio's
  **Code > Reformat Code** before committing.
- **Indentation:** Kotlin and Gradle scripts use 4 spaces (no tabs), enforced by `.editorconfig`,
  ktlint, and Spotless. Run `./gradlew spotlessApply` to format and `./gradlew spotlessCheck` to
  verify. Do not mix unrelated reformatting with functional changes in one commit.
- **Compose:** keep composables small and stateless where possible, hoist state to the ViewModel,
  and add `@Preview` functions for new screens.
- **Strings:** put user-facing text in `res/values/strings.xml`, never hard-coded in Kotlin.
- **Dependencies:** add or bump versions only in `gradle/libs.versions.toml`, and reference them
  through the `libs` catalog in build scripts.

## Documentation comments

Every public class, function and property needs a KDoc comment. A good KDoc says what the
element does, what each parameter means, and anything a caller must know (threading, nullability,
lifecycle). For example:

```kotlin
/**
 * Connects to [PlaybackService] and stores the resulting [MediaController].
 *
 * Safe to call more than once; later calls are ignored while a connection exists.
 *
 * @param context Context used to build the [SessionToken]. Must be able to bind to services.
 */
fun connectToService(context: Context)
```

Update the README when you change setup steps, configuration, permissions, or user-visible
behavior.

## Testing

- Add unit tests under `app/src/test` for logic that does not need Android (URL building, input
  validation, state mapping).
- Add instrumented or Compose UI tests under `app/src/androidTest` for UI and playback behavior.
- Before opening a pull request, run:

  ```bash
  ./gradlew spotlessCheck lintDebug assembleDebug compileDebugAndroidTestKotlin testDebugUnitTest assembleRelease
  ```

- Test manually on at least one device or emulator. For networking changes, try an HTTP stream,
  an HTTPS stream, and (on Android 17) a LAN server.

## Pull request checklist

- [ ] The branch is up to date with `main`.
- [ ] `./gradlew spotlessCheck lintDebug assembleDebug compileDebugAndroidTestKotlin testDebugUnitTest assembleRelease` passes.
- [ ] New or changed public APIs have KDoc comments.
- [ ] The README is updated if setup, configuration or behavior changed.
- [ ] No secrets, server addresses, `local.properties` or IDE files are included.
- [ ] The description explains what changed, why, and how it was tested (screenshots for UI
      changes).

## License

By contributing, you agree that your contributions are licensed under the project's
[MIT License](LICENSE).
