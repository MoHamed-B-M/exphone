Exphone 1.1.0

A clean, modern Android phone app with Material 3 Expressive theming for managing calls and contacts.

## Calling
. Incoming, outgoing, and conference calls with merge, split, hold, and swap [`#7edf91c`](https://github.com/MoHamed-B-M/exphone/commit/7edf91c)
. Full-screen incoming-call experience with slide-to-answer track and haptic threshold actions [`#ee3c5fb`](https://github.com/MoHamed-B-M/exphone/commit/ee3c5fb)
. Decline with a message using personalized quick responses [`#a506751`](https://github.com/MoHamed-B-M/exphone/commit/a506751)
. Post-call summary with call back, message, add contact, block, and spam actions [`#a506751`](https://github.com/MoHamed-B-M/exphone/commit/a506751)
. Voicemail entries with a one-tap shortcut to call your voicemail [`#a506751`](https://github.com/MoHamed-B-M/exphone/commit/a506751)
. Call controls that morph shape on press/hold [`#089ebbc`](https://github.com/MoHamed-B-M/exphone/commit/089ebbc)
. Dialpad keys with expressive press animation and round sheet corners [`#25955a3`](https://github.com/MoHamed-B-M/exphone/commit/25955a3)
. Dialpad delete action and safe header compaction [`#daf98b7`](https://github.com/MoHamed-B-M/exphone/commit/daf98b7)
. SIM remembered per number with swipe actions on calls [`#1d488e7`](https://github.com/MoHamed-B-M/exphone/commit/1d488e7)
. Call log paging [`#5bf15b1`](https://github.com/MoHamed-B-M/exphone/commit/5bf15b1)

## Contacts and recents
. Searchable contacts and call history [`#ac8ef32`](https://github.com/MoHamed-B-M/exphone/commit/ac8ef32)
. Recents filters for all, missed, voicemail, and saved contacts [`#345517d`](https://github.com/MoHamed-B-M/exphone/commit/345517d)
. Favorites strip with a collapsible speed dial row [`#bbd5cb2`](https://github.com/MoHamed-B-M/exphone/commit/bbd5cb2)
. Home-screen speed dial widget for favorite contacts, built with Jetpack Glance [`#4c29560`](https://github.com/MoHamed-B-M/exphone/commit/4c29560)
. Contact avatars with expressive clip shapes [`#86af239`](https://github.com/MoHamed-B-M/exphone/commit/86af239)
. Contact details with call, message, history, copy, edit-before-call, and blocking actions [`#e924325`](https://github.com/MoHamed-B-M/exphone/commit/e924325)

## Spam and privacy
. Call screening against on-device blocked and spam lists [`#3760277`](https://github.com/MoHamed-B-M/exphone/commit/3760277)
. Block unknown callers that are not saved in your contacts [`#e41f901`](https://github.com/MoHamed-B-M/exphone/commit/e41f901)
. Report numbers as spam locally and review or undo both lists at any time [`#e41f901`](https://github.com/MoHamed-B-M/exphone/commit/e41f901)
. No account required, and screening lists stay on the device [`#3760277`](https://github.com/MoHamed-B-M/exphone/commit/3760277)

## Personalization
. Material 3 Expressive theming with an expressive typography scale and 8-36 dp shape system [`#223e8c4`](https://github.com/MoHamed-B-M/exphone/commit/223e8c4)
. Material You dynamic color, custom seed colors, and light, dark, or system themes [`#83d293b`](https://github.com/MoHamed-B-M/exphone/commit/83d293b)
. Searchable, categorized settings for Interface, Call management, Personalization, and System & Support [`#d038aa3`](https://github.com/MoHamed-B-M/exphone/commit/d038aa3)
. Guided onboarding for permissions, the default-dialer role, call screening, and avatar shape [`#d25510e`](https://github.com/MoHamed-B-M/exphone/commit/d25510e)
. Community translations in 11 languages: Arabic, Chinese, Danish, Dutch, French, German, Italian, Norwegian, Portuguese, Romanian, and Spanish [`#5bf15b1`](https://github.com/MoHamed-B-M/exphone/commit/5bf15b1)

## Fixes and polish
. Simplified call-screen contact avatar to a single shape-clipped image with a clean letter fallback [`#ee6315e`](https://github.com/MoHamed-B-M/exphone/commit/ee6315e)
. Fixed incoming and active call text/icon contrast on default light and dark surfaces [`#797c90d`](https://github.com/MoHamed-B-M/exphone/commit/797c90d)
. App lock with passcode and system biometric support [`#9c8b318`](https://github.com/MoHamed-B-M/exphone/commit/9c8b318)
. In-call haptics, including button presses and keypad tones [`#9210033`](https://github.com/MoHamed-B-M/exphone/commit/9210033)
. Launcher icon and widget shape aligned to the platform [`#9e41cb4`](https://github.com/MoHamed-B-M/exphone/commit/9e41cb4)
. Compose and Hilt upgrades with an R8 rules fix [`#4b2ddc8`](https://github.com/MoHamed-B-M/exphone/commit/4b2ddc8)
. Navigation and search previews and Material motion migration [`#9313803`](https://github.com/MoHamed-B-M/exphone/commit/9313803)
. Default dialer prompt on launch [`#9a38d00`](https://github.com/MoHamed-B-M/exphone/commit/9a38d00)

## Build and reliability
. Firebase telemetry is optional for local builds and CI now catches deprecated-API warnings [`#fd69940`](https://github.com/MoHamed-B-M/exphone/commit/fd69940)
. Release builds are minified and resource-shrunk with Baseline Profiles [`#ee3c5fb`](https://github.com/MoHamed-B-M/exphone/commit/ee3c5fb)
. Signed release workflow and checksum packaging for tagged releases [`#c110ed8`](https://github.com/MoHamed-B-M/exphone/commit/c110ed8)