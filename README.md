# CommandDeck

Client-side reusable command library for Minecraft Java Edition 26.3 (Fabric).

## Version 0.3.0

CommandDeck 0.3.0 introduces profile-based command libraries and automatic command-template parameters.

### Features

- Create, rename, delete, and switch separate command profiles with a remembered active profile
- Create and switch profiles without restarting Minecraft
- Export and import profiles as versioned JSON documents
- Automatic parameter discovery from `<parameter>` tokens in command templates
- Default-value fields generated from the template, with pagination for long macros
- Legacy `{{parameter}}` placeholders remain supported
- Existing command libraries are migrated into the default profile
- Atomic JSON writes with backup copies
- Search commands by name, category, or template
- Preview, insert, and send commands; dangerous-command confirmation
- Profile-scoped hotkeys; a key can invoke different macros depending on the active profile\n- Optional live command suggestions from Minecraft's Brigadier command tree; manual input is never restricted\n- Russian and English interface resources

### Profile files

Profiles are stored in `.minecraft/config/commanddeck/profiles.json`; the active profile ID is stored separately in `active-profile.txt`.

The profile manager includes profile naming, rename and guarded deletion controls, plus a JSON path field. The command editor accepts SDL scancodes for hotkeys (for example, F6 = 63). Hotkeys open the parameter preview; they do not execute commands immediately. Chat completion suggestions are optional and do not restrict manual entry. Relative paths are resolved from the Minecraft game directory. Export writes a versioned `commanddeck-profile` JSON document; import validates the format and creates a new profile rather than overwriting an existing one.

### Build

Requires JDK 25 and Gradle 9.8.2:

```sh
gradle build
```

The distributable JAR is created in `build/libs/`.

### Installation

1. Install Fabric Loader for Minecraft 26.3 and Java 25.
2. Download the mod JAR from GitHub Releases.
3. Put the JAR into `.minecraft/mods`.
4. Launch the game with the Fabric profile.

### Testing status

The release pipeline compiles the mod with GitHub Actions. In-game testing still requires a Minecraft 26.3 client. Back up your worlds and the `config/commanddeck` folder before testing.
