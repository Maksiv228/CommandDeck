# CommandDeck

Client-side reusable command library for Minecraft Java Edition 26.3 (Fabric).

## Current status

The repository contains a Java 25 / Fabric 26.3 build skeleton and a GitHub Actions build workflow. The initial client keybind is registered; the command library UI and persistence are next.

## Build

Requires JDK 25 and Gradle 9.8.2:

```sh
gradle build
```

The distributable JAR is created in `build/libs/`.

## Design

- Client-only; no server-side mod installation required.
- Commands use the normal player chat/command path.
- Reusable templates with named parameters.
- Preview before execution; never auto-send by default.
- Local JSON storage and import/export.
