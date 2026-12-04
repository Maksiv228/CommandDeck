# CommandDeck

Client-side reusable command library for Minecraft Java Edition 26.3 (Fabric).

## Current status

CommandDeck is an early test build. Version **0.2.0** includes the Russian interface localization (with English fallback) for the current library, editor, and preview screens.

## Features

- Local JSON storage for reusable commands
- Search and delete saved entries
- Command editor with named template parameters
- Preview of the resulting command
- Send a command or insert it into chat without sending
- Confirmation before sending commands marked as dangerous
- Remember recently used parameter values
- Russian and English interface resources

## Build

Requires JDK 25 and Gradle 9.8.2:

```sh
gradle build
```

The distributable JAR is created in `build/libs/`.

## Installation

1. Install Fabric Loader for Minecraft 26.3 and Java 25.
2. Download the mod JAR from the GitHub Releases page.
3. Put the JAR into `.minecraft/mods`.
4. Launch the game with the Fabric profile.

## Notes

This is an early test release. CI compilation is checked with GitHub Actions; in-game testing is still needed. Back up your worlds before testing.
