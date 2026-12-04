package dev.commanddeck.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import dev.commanddeck.model.CommandEntry;
import dev.commanddeck.model.CommandProfile;
import dev.commanddeck.model.CommandTemplate;
import net.minecraft.client.Minecraft;

import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class CommandLibraryStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type PROFILE_LIST = new TypeToken<List<CommandProfile>>() {}.getType();
    private static final Type COMMAND_LIST = new TypeToken<List<CommandEntry>>() {}.getType();

    private static final class ProfileDocument {
        String format = "commanddeck-profile";
        int version = 1;
        CommandProfile profile;
        ProfileDocument(CommandProfile profile) { this.profile = profile; }
    }

    private CommandLibraryStore() {}

    private static Path directory() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("commanddeck");
    }

    private static Path profilesFile() { return directory().resolve("profiles.json"); }
    private static Path activeFile() { return directory().resolve("active-profile.txt"); }
    private static Path legacyFile() { return directory().resolve("commands.json"); }

    public static List<CommandProfile> loadProfiles() {
        Path file = profilesFile();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                List<CommandProfile> profiles = GSON.fromJson(reader, PROFILE_LIST);
                if (profiles != null && !profiles.isEmpty()) {
                    for (CommandProfile profile : profiles) {
                        if (profile.id == null || profile.id.isBlank()) profile.id = UUID.randomUUID().toString();
                        if (profile.name == null || profile.name.isBlank()) profile.name = "Без названия";
                        if (profile.commands == null) profile.commands = new ArrayList<>();
                        profile.commands.removeIf(java.util.Objects::isNull);
                        for (CommandEntry command : profile.commands) {
                            if (command.name == null) command.name = "Без названия";
                            if (command.category == null) command.category = "Общее";
                            if (command.parameters == null) command.parameters = new ArrayList<>();
                            if (command.template == null) command.template = "";
                        }
                    }
                    return profiles;
                }
            } catch (Exception exception) {
                System.err.println("[CommandDeck] Profile data is unreadable; preserving the original file: " + exception.getMessage());
            }
        }

        CommandProfile migrated = new CommandProfile("Основной");
        if (Files.exists(legacyFile())) {
            try (Reader reader = Files.newBufferedReader(legacyFile())) {
                List<CommandEntry> legacy = GSON.fromJson(reader, COMMAND_LIST);
                if (legacy != null) migrated.commands.addAll(legacy);
            } catch (Exception exception) {
                System.err.println("[CommandDeck] Legacy library migration failed: " + exception.getMessage());
            }
        }
        migrated.commands.removeIf(java.util.Objects::isNull);
        for (CommandEntry command : migrated.commands) {
            if (command.name == null) command.name = "Без названия";
            if (command.category == null) command.category = "Общее";
            if (command.template == null) command.template = "";
            if (command.parameters == null) command.parameters = new ArrayList<>();
        }
        List<CommandProfile> profiles = new ArrayList<>();
        profiles.add(migrated);
        saveProfiles(profiles);
        saveActiveProfileId(migrated.id);
        return profiles;
    }

    public static void saveProfiles(List<CommandProfile> profiles) {
        writeAtomically(profilesFile(), GSON.toJson(profiles, PROFILE_LIST));
    }

    public static String loadActiveProfileId(List<CommandProfile> profiles) {
        try {
            if (Files.exists(activeFile())) {
                String id = Files.readString(activeFile()).trim();
                if (profiles.stream().anyMatch(profile -> profile.id.equals(id))) return id;
            }
        } catch (Exception exception) {
            System.err.println("[CommandDeck] Could not read active profile: " + exception.getMessage());
        }
        return profiles.isEmpty() ? "" : profiles.get(0).id;
    }

    public static void saveActiveProfileId(String id) {
        writeAtomically(activeFile(), id == null ? "" : id);
    }

    public static List<CommandEntry> load() {
        List<CommandProfile> profiles = loadProfiles();
        String activeId = loadActiveProfileId(profiles);
        return profiles.stream().filter(profile -> profile.id.equals(activeId))
                .findFirst().map(profile -> new ArrayList<>(profile.commands)).orElseGet(ArrayList::new);
    }

    public static void save(List<CommandEntry> entries) {
        List<CommandProfile> profiles = loadProfiles();
        String activeId = loadActiveProfileId(profiles);
        for (CommandProfile profile : profiles) {
            if (profile.id.equals(activeId)) {
                profile.commands = new ArrayList<>(entries);
                break;
            }
        }
        saveProfiles(profiles);
    }

    public static boolean exportProfile(CommandProfile profile, Path target) {
        try {
            Path normalized = target.toAbsolutePath().normalize();
            if (normalized.equals(profilesFile().toAbsolutePath().normalize())
                    || normalized.equals(activeFile().toAbsolutePath().normalize())
                    || normalized.equals(legacyFile().toAbsolutePath().normalize())) return false;
            Files.createDirectories(normalized.getParent());
            return writeAtomically(normalized, GSON.toJson(new ProfileDocument(profile)));
        } catch (Exception exception) {
            System.err.println("[CommandDeck] Profile export failed: " + exception.getMessage());
            return false;
        }
    }

    public static CommandProfile importProfile(Path source) {
        try (Reader reader = Files.newBufferedReader(source)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            CommandProfile profile;
            if (root.has("format")) {
                if (!"commanddeck-profile".equals(root.get("format").getAsString())
                        || !root.has("version") || root.get("version").getAsInt() != 1
                        || !root.has("profile")) return null;
                profile = GSON.fromJson(root.getAsJsonObject("profile"), CommandProfile.class);
            } else {
                profile = GSON.fromJson(root, CommandProfile.class);
            }
            if (profile == null || profile.commands == null || profile.name == null
                    || profile.name.isBlank()) return null;
            profile.id = UUID.randomUUID().toString();
            for (CommandEntry command : profile.commands) {
                if (command == null) return null;
                if (command.id == null || command.id.isBlank()) command.id = UUID.randomUUID().toString();
                if (command.name == null || command.name.isBlank()) command.name = "Без названия";
                if (command.category == null || command.category.isBlank()) command.category = "Общее";
                if (command.parameters == null) command.parameters = new ArrayList<>();
                if (command.template == null) command.template = "";
                CommandTemplate.synchronizeParameters(command);
            }
            return profile;
        } catch (Exception exception) {
            System.err.println("[CommandDeck] Profile import failed: " + exception.getMessage());
            return null;
        }
    }

    private static boolean writeAtomically(Path target, String content) {
        try {
            Files.createDirectories(target.toAbsolutePath().getParent());
            Path temporary = target.resolveSibling(target.getFileName() + ".tmp");
            Files.writeString(temporary, content);
            if (Files.exists(target)) {
                Path backup = target.resolveSibling(target.getFileName() + ".bak");
                Files.copy(target, backup, StandardCopyOption.REPLACE_EXISTING);
            }
            try {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (Exception ignored) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (Exception exception) {
            System.err.println("[CommandDeck] Could not write " + target + ": " + exception.getMessage());
            return false;
        }
    }
}
