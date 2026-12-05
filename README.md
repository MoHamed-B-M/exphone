# Exphone

[![Android CI](https://img.shields.io/badge/Android%20CI-2088FF?style=for-the-badge&logo=githubactions&logoColor=white)](https://github.com/MoHamed-B-M/exphone/actions/workflows/android.yml)
[![Test Release](https://img.shields.io/badge/Test%20Release-2088FF?style=for-the-badge&logo=githubactions&logoColor=white)](https://github.com/MoHamed-B-M/exphone/actions/workflows/test-release.yml)
[![Release](https://img.shields.io/badge/Release-v1.0.0-6E40C9?style=for-the-badge&logo=github&logoColor=white)](https://github.com/MoHamed-B-M/exphone/releases/tag/v1.0.0)
[![License](https://img.shields.io/badge/License-Apache_2.0-D22128?style=for-the-badge&logo=apache&logoColor=white)](./LICENSE)
[![Android](https://img.shields.io/badge/Android-24%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/about/versions/nougat)
[![Kotlin](https://img.shields.io/badge/kotlin-%237F52FF.svg?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Material 3](https://img.shields.io/badge/Material%203-6750A4?style=for-the-badge&logo=materialdesign&logoColor=white)](https://m3.material.io/)
[![Discord](https://img.shields.io/badge/Discord-%235865F2.svg?style=for-the-badge&logo=discord&logoColor=white)](https://discord.gg/hKXzFFMTFN)

Exphone is an open-source Android phone app that provides a clean, modern calling experience with a Material 3 Expressive interface. Manage contacts and recent calls, place and receive calls, screen unwanted callers, and personalize the dialer to match your device.

Exphone must be selected as the device's default phone app to make and receive calls.

[Join our community on Discord](https://discord.gg/hKXzFFMTFN)

**Table of Contents**

- [Features](#features)
- [Screenshots](#screenshots)
- [Build and Run](#build-and-run)
- [Performance](#performance)
- [Tech Stack](#tech-stack)
- [Modularization](#modularization)
- [Roadmap](#roadmap)
- [Releases](#releases)
- [Contributing](#contributing)
- [Credits](#credits)
- [License](#license)

## Features

**Calling**

- Incoming, outgoing, and conference calls with merge, split, hold, and swap
- Full-screen incoming-call experience with one-tap answer and decline
- Decline with a message using personalized quick responses
- Post-call summary with call back, message, add contact, block, and spam actions
- Voicemail entries and a one-tap shortcut to call your voicemail

**Contacts and recents**

- Searchable contacts and call history
- Recents filters for all, missed, voicemail, and saved contacts
- Favorites strip with a collapsible speed dial row
- Home-screen speed dial widget for favorite contacts, built with Jetpack Glance
- Contact avatars with six expressive clip shapes: circle, squircle, scalloped, clover, pill, and gem
- Contact details with call, message, history, copy, edit-before-call, and blocking actions

**Spam and privacy**

- Call screening against on-device blocked and spam lists
- Block unknown callers that are not saved in your contacts
- Report numbers as spam locally and review or undo both lists at any time
- No account required, and screening lists stay on the device

**Personalization**

- Material 3 Expressive theming with an expressive typography scale and 8–36 dp shape system
- Material You dynamic color, custom seed colors, and light, dark, or system themes
- Contact-photo or custom image backgrounds for call screens, with adjustable blur and dim
- Searchable, categorized settings for Interface, Call management, Personalization, and System & Support
- Guided onboarding for permissions, the default-dialer role, call screening, and avatar shape
- Community translations in 11 languages: Arabic, Chinese, Danish, Dutch, French, German, Italian, Norwegian, Portuguese, Romanian, and Spanish

## Screenshots

|                 Incoming call                  |                   Recents                    |
| :--------------------------------------------: | :------------------------------------------: |
| ![Incoming call](docs/screenshots/recents.png) | ![Recents](docs/screenshots/contacts.png)    |
|                   **Keypad**                   |                  **In-call**                 |
|   ![Keypad](docs/screenshots/dialpad.png)      | ![In-call](docs/screenshots/call.png)        |

The screenshots use the default theme. Colors adapt to light and dark mode, and Material You dynamic color can follow your wallpaper.

## Build and Run

**Exphone** uses the Gradle build system and can be imported directly into Android Studio (make sure you are using the latest stable version available [here](https://developer.android.com/studio)). The project requires JDK 21.

Change the run configuration to `app`.

![Android Studio build configuration](docs/images/android_studio_build.png)

The app contains the usual `debug` and `release` build variants which can be built and run.

![Android Studio build variants](docs/images/android_studio_build_variant.png)

From the command line, build and install the debug variant with:

```bash
./gradlew :app:installDebug
```

Firebase telemetry is optional for local builds: the Google Services plugin is applied only when `app/google-services.json` is present. Signed release builds read `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` from the environment.

Once you're up and running, you can refer to the learning journeys below to get a better understanding of which libraries and tools are being used, the reasoning behind the approaches to UI, testing, architecture and more, and how all of these different pieces of the project fit together to create a complete app.

## Performance

Release builds are optimized end to end:

- R8 code shrinking and obfuscation
- Resource shrinking with optimized resource shrinking
- Baseline Profiles and startup profiles wired through the `:baselineprofile` module
- `androidx.profileinstaller` installs profiles with the APK

Profiles are generated on demand so regular builds stay device-free and fast. With a device or emulator connected, run:

```bash
./gradlew :app:generateReleaseBaselineProfile
```

Commit `app/src/release/generated/baselineProfiles/baseline-prof.txt` after generation so future release builds can embed it. Every push to `test` builds a signed release APK in CI, and pull requests to `main` run unit tests, lint, and the debug build.

## Tech Stack

- Kotlin 2.2
- Jetpack Compose with Material 3 Expressive theming
- Dagger Hilt
- Kotlin Coroutines and Flow
- Navigation Compose
- Jetpack Glance widgets
- Coil image loading
- libphonenumber-android
- Firebase Crashlytics and Analytics (optional locally)
- R8, resource shrinking, and Baseline Profiles
- minSdk 24, targetSdk 37

## Modularization

The **Exphone** app has been fully modularized based on
the [official recommendations](https://developer.android.com/topic/modularization/patterns). It is
split into 17 Gradle modules across `core`, `data`, `feature`, and `app` layers, plus a dedicated
`:baselineprofile` module.

![Exphone module graph](docs/images/app_modularization.png)

You can find the description of the modularization strategy used in the
[modularization learning journey](./docs/ModularizationLearningJourney.md).

## Roadmap

Development progress is tracked on the [upstream roadmap](https://github.com/users/oxcened/projects/3).

## Releases

Maintainers should follow the [release guide](./docs/releases.md) to publish a
signed APK and its checksum. GitHub-generated notes on each release page are
the project's changelog.

## Contributing

If you're interested in contributing, please read the [contributing docs](./CONTRIBUTING.md). You can
also help [translate Exphone on Crowdin](https://crowdin.com/project/opendialer).

## Credits

Exphone is a fork of [OpenDialer](https://github.com/oxcened/opendialer), the original project by
Alen Ajam.

## License

Exphone is available under the [Apache 2.0 License](./LICENSE).
