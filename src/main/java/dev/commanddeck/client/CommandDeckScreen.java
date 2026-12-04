package dev.commanddeck.client;

import dev.commanddeck.model.CommandEntry;
import dev.commanddeck.model.CommandProfile;
import dev.commanddeck.storage.CommandLibraryStore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CommandDeckScreen extends Screen {
    private final Screen parent;
    private List<CommandProfile> profiles;
    private List<CommandEntry> entries;
    private final List<Button> commandButtons = new ArrayList<>();
    private EditBox search;
    private EditBox jsonPath;
    private int listTop;
    private String activeProfileId;
    private String status = "";

    public CommandDeckScreen(Screen parent) {
        super(Component.translatable("screen.commanddeck.library.title"));
        this.parent = parent;
        reloadData();
    }

    private void reloadData() {
        profiles = CommandLibraryStore.loadProfiles();
        activeProfileId = CommandLibraryStore.loadActiveProfileId(profiles);
        entries = new ArrayList<>(activeProfile().commands);
    }

    private CommandProfile activeProfile() {
        return profiles.stream().filter(profile -> profile.id.equals(activeProfileId))
                .findFirst().orElse(profiles.get(0));
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 150;
        this.addRenderableWidget(Button.builder(Component.literal("‹"), button -> switchProfile(-1))
                .bounds(left, 38, 28, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("›"), button -> switchProfile(1))
                .bounds(left + 272, 38, 28, 20).build());

        this.addRenderableWidget(Button.builder(Component.translatable("screen.commanddeck.profile.new"),
                button -> createProfile()).bounds(left, 64, 96, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.commanddeck.profile.export"),
                button -> exportProfile()).bounds(left + 102, 64, 96, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.commanddeck.profile.import"),
                button -> importProfile()).bounds(left + 204, 64, 96, 20).build());

        jsonPath = new EditBox(this.font, left, 90, 300, 20,
                Component.translatable("screen.commanddeck.profile.json_path"));
        jsonPath.setMaxLength(512);
        jsonPath.setHint(Component.translatable("screen.commanddeck.profile.json_path_hint"));
        jsonPath.setValue("config/commanddeck/exports/profile.json");
        this.addRenderableWidget(jsonPath);

        search = new EditBox(this.font, left, 116, 300, 20,
                Component.translatable("screen.commanddeck.library.search"));
        search.setHint(Component.translatable("screen.commanddeck.library.search_hint"));
        search.setResponder(value -> rebuildCommandButtons());
        this.addRenderableWidget(search);

        this.addRenderableWidget(Button.builder(Component.translatable("screen.commanddeck.library.new_command"), button ->
                this.minecraft.gui.setScreen(new CommandEditorScreen(this, new CommandEntry(), this::reload)))
                .bounds(left, this.height - 34, 145, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.commanddeck.close"), button -> this.onClose())
                .bounds(left + 155, this.height - 34, 145, 20).build());

        this.listTop = 145;
        rebuildCommandButtons();
    }

    private void switchProfile(int direction) {
        int current = 0;
        for (int i = 0; i < profiles.size(); i++) {
            if (profiles.get(i).id.equals(activeProfileId)) { current = i; break; }
        }
        int next = Math.floorMod(current + direction, profiles.size());
        activeProfileId = profiles.get(next).id;
        CommandLibraryStore.saveActiveProfileId(activeProfileId);
        CommandDeckClient.refreshBindings();
        entries = new ArrayList<>(activeProfile().commands);
        status = "";
        rebuildCommandButtons();
    }

    private void createProfile() {
        CommandProfile profile = new CommandProfile("Профиль " + (profiles.size() + 1));
        profiles.add(profile);
        CommandLibraryStore.saveProfiles(profiles);
        activeProfileId = profile.id;
        CommandLibraryStore.saveActiveProfileId(activeProfileId);
        CommandDeckClient.refreshBindings();
        entries = new ArrayList<>();
        status = Component.translatable("screen.commanddeck.profile.created").getString();
        rebuildCommandButtons();
    }

    private Path jsonPath() {
        String raw = jsonPath.getValue().trim();
        if (raw.isBlank()) return null;
        try {
            Path path = Path.of(raw);
            return path.isAbsolute() ? path : Minecraft.getInstance().gameDirectory.toPath().resolve(path).normalize();
        } catch (java.nio.file.InvalidPathException exception) {
            return null;
        }
    }

    private void exportProfile() {
        Path target = jsonPath();
        if (target == null) {
            status = Component.translatable("screen.commanddeck.profile.export_failed").getString();
            return;
        }
        if (CommandLibraryStore.exportProfile(activeProfile(), target)) {
            status = Component.translatable("screen.commanddeck.profile.exported", target.toString()).getString();
        } else {
            status = Component.translatable("screen.commanddeck.profile.export_failed").getString();
        }
    }

    private void importProfile() {
        Path source = jsonPath();
        if (source == null) {
            status = Component.translatable("screen.commanddeck.profile.import_failed").getString();
            return;
        }
        CommandProfile imported = CommandLibraryStore.importProfile(source);
        if (imported == null) {
            status = Component.translatable("screen.commanddeck.profile.import_failed").getString();
            return;
        }
        String baseName = imported.name;
        String candidate = baseName;
        int suffix = 2;
        while (containsProfileName(candidate)) {
            candidate = baseName + " (" + suffix++ + ")";
        }
        imported.name = candidate;
        profiles.add(imported);
        CommandLibraryStore.saveProfiles(profiles);
        activeProfileId = imported.id;
        CommandLibraryStore.saveActiveProfileId(activeProfileId);
        CommandDeckClient.refreshBindings();
        entries = new ArrayList<>(imported.commands);
        status = Component.translatable("screen.commanddeck.profile.imported", imported.name).getString();
        rebuildCommandButtons();
    }

    private boolean containsProfileName(String name) {
        for (CommandProfile profile : profiles) {
            if (profile.name.equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    private void rebuildCommandButtons() {
        for (Button button : commandButtons) this.removeWidget(button);
        commandButtons.clear();

        int left = this.width / 2 - 150;
        int y = listTop;
        String query = search == null ? "" : search.getValue().toLowerCase(Locale.ROOT);
        for (CommandEntry entry : entries) {
            if (!entry.name.toLowerCase(Locale.ROOT).contains(query)
                    && !entry.category.toLowerCase(Locale.ROOT).contains(query)
                    && !entry.template.toLowerCase(Locale.ROOT).contains(query)) continue;
            if (y > this.height - 58) break;

            Button edit = Button.builder(
                    Component.literal(entry.name + "  ·  " + entry.category),
                    button -> this.minecraft.gui.setScreen(new CommandEditorScreen(this, entry, this::reload)))
                    .bounds(left, y, 225, 20).build();
            Button delete = Button.builder(Component.translatable("screen.commanddeck.delete"), button -> delete(entry))
                    .bounds(left + 231, y, 69, 20).build();
            commandButtons.add(edit);
            commandButtons.add(delete);
            this.addRenderableWidget(edit);
            this.addRenderableWidget(delete);
            y += 24;
        }
    }

    private void delete(CommandEntry entry) {
        entries.removeIf(existing -> existing.id.equals(entry.id));
        activeProfile().commands = new ArrayList<>(entries);
        CommandLibraryStore.saveProfiles(profiles);
        CommandDeckClient.refreshBindings();
        rebuildCommandButtons();
    }

    private void reload() {
        reloadData();
        clearWidgets();
        commandButtons.clear();
        init();
    }

    @Override
    public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics,
                                   int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        int left = this.width / 2 - 150;
        graphics.text(this.font, Component.translatable("screen.commanddeck.library.heading"),
                left, 20, 0xFFFFFFFF, true);
        graphics.text(this.font, Component.literal(activeProfile().name),
                left + 38, 43, 0xFFFFFFFF, true);
        if (!status.isBlank()) {
            graphics.text(this.font, Component.literal(status), left, this.height - 48, 0xFFAAAAAA, false);
        }
        if (entries.isEmpty()) {
            graphics.text(this.font, Component.translatable("screen.commanddeck.library.empty"),
                    left, listTop + 10, 0xFFAAAAAA, false);
        } else if (commandButtons.isEmpty()) {
            graphics.text(this.font, Component.translatable("screen.commanddeck.library.no_matches"),
                    left, listTop + 10, 0xFFAAAAAA, false);
        }
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}
