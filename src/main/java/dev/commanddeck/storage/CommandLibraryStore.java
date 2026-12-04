package dev.commanddeck.storage;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.commanddeck.model.CommandEntry;
import net.minecraft.client.Minecraft;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class CommandLibraryStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST_TYPE = new TypeToken<List<CommandEntry>>() {}.getType();
    private static final Path FILE = Minecraft.getInstance().gameDirectory.toPath()
            .resolve("config").resolve("commanddeck").resolve("commands.json");

    private CommandLibraryStore() {}

    public static List<CommandEntry> load() {
        if (!Files.exists(FILE)) return new ArrayList<>();
        try (Reader reader = Files.newBufferedReader(FILE)) {
            List<CommandEntry> entries = GSON.fromJson(reader, LIST_TYPE);
            return entries == null ? new ArrayList<>() : entries;
        } catch (Exception exception) {
            System.err.println("[CommandDeck] Could not load command library: " + exception.getMessage());
            return new ArrayList<>();
        }
    }

    public static void save(List<CommandEntry> entries) {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) {
                GSON.toJson(entries, LIST_TYPE, writer);
            }
        } catch (Exception exception) {
            System.err.println("[CommandDeck] Could not save command library: " + exception.getMessage());
        }
    }
}
