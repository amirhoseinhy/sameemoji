# SameEmoji

**The same emoji, on every Android device.** Offline, Compose-first, subset-sized.

The same emoji renders differently on Samsung, Xiaomi and Pixel phones because
each OEM ships its own emoji font. SameEmoji renders emoji from a bundled
image pack instead, so your UI looks identical everywhere — no downloads,
no Play Services dependency, no tofu.

## Why not EmojiCompat?

EmojiCompat solves a different problem: showing *new* emoji on *old* Android
versions. It does not make emoji look the same across manufacturers.
SameEmoji is about visual consistency, offline packs, and shipping only the
emoji your app actually uses (subset packs).

## Installation

SameEmoji is not on Maven Central yet. Until 1.0, add it via
[JitPack](https://jitpack.io/#amirhoseinhy/sameemoji):

1. Add the JitPack repository in `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven(url = "https://jitpack.io")
    }
}
```

2. Add the dependency in your app module:

```kotlin
dependencies {
    implementation("com.github.amirhoseinhy.sameemoji:emoji-compose:main-SNAPSHOT")
}
```

`emoji-core` (the pure-Kotlin parser, no Android dependency) comes in
transitively; depend on it directly if you only need parsing:

```kotlin
implementation("com.github.amirhoseinhy.sameemoji:emoji-core:main-SNAPSHOT")
```

Requirements: minSdk 24+, Jetpack Compose, JDK 17.

### Local / composite build

```kotlin
// settings.gradle.kts of your app
includeBuild("../sameemoji")
```

```kotlin
dependencies {
    implementation("com.github.amirhoseinhy.sameemoji:emoji-compose")
}
```

## Usage

```kotlin
EmojiText(
    text = "سلام 😀 خوبی؟ 👍🏽",
    provider = rememberNotoEmojiProvider(),
)
```

Emoji the pack cannot render fall back to the system font — never to tofu.

## Modules

| Module | What it does |
|---|---|
| `emoji-core` | Pure-Kotlin emoji sequence parser (ZWJ, skin tones, flags, keycaps, tags). Fully unit-tested on the JVM. |
| `emoji-compose` | `EmojiText` composable with inline, baseline-aligned emoji images. RTL-friendly. |
| `emoji-pack-noto` | Bundled Noto emoji pack (WEBP). *(planned)* |
| `pack-generator` | Builds a subset pack with only the emoji your app uses. *(planned)* |

## Status

Early development (0.1 in progress): parser and Compose API are in place;
the bundled pack and subset generator are next.

## License

Apache 2.0. Emoji artwork: Noto Emoji by Google (images mostly Apache 2.0,
font OFL 1.1); see NOTICE.
