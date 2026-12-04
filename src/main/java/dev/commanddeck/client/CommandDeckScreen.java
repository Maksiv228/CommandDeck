package dev.commanddeck.client;

import dev.commanddeck.model.CommandEntry;
import dev.commanddeck.storage.CommandLibraryStore;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CommandDeckScreen extends Screen {
    private final Screen parent;
    private final List<CommandEntry> entries;
    private final List<Button> commandButtons = new ArrayList<>();
    private EditBox search;
    private int listTop;

    public CommandDeckScreen(Screen parent) {
        super(Component.translatable("screen.commanddeck.library.title"));
        this.parent = parent;
        this.entries = new ArrayList<>(CommandLibraryStore.load());
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 150;
        this.search = new EditBox(this.font, left, 42, 300, 20,
                Component.translatable("screen.commanddeck.library.search"));
        this.search.setHint(Component.translatable("screen.commanddeck.library.search_hint"));
        this.search.setResponder(value -> rebuildCommandButtons());
        this.addRenderableWidget(this.search);

        this.addRenderableWidget(Button.builder(Component.translatable("screen.commanddeck.library.new_command"), button ->
                this.minecraft.gui.setScreen(new CommandEditorScreen(this, new CommandEntry(), this::reload)))
                .bounds(left, this.height - 34, 145, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.commanddeck.close"), button -> this.onClose())
                .bounds(left + 155, this.height - 34, 145, 20).build());

        this.listTop = 76;
        rebuildCommandButtons();
    }

    private void rebuildCommandButtons() {
        for (Button button : commandButtons) {
            this.removeWidget(button);
        }
        commandButtons.clear();

        int left = this.width / 2 - 150;
        int y = listTop;
        String query = search == null ? "" : search.getValue().toLowerCase(Locale.ROOT);
        for (CommandEntry entry : entries) {
            if (!entry.name.toLowerCase(Locale.ROOT).contains(query)
                    && !entry.category.toLowerCase(Locale.ROOT).contains(query)) continue;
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
        CommandLibraryStore.save(entries);
        rebuildCommandButtons();
    }

    private void reload() {
        entries.clear();
        entries.addAll(CommandLibraryStore.load());
        clearWidgets();
        commandButtons.clear();
        init();
    }

    @Override
    public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics,
                                   int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.text(this.font, Component.translatable("screen.commanddeck.library.heading"),
                this.width / 2 - 150, 25, 0xFFFFFFFF, true);
        if (entries.isEmpty()) {
            graphics.text(this.font, Component.translatable("screen.commanddeck.library.empty"),
                    this.width / 2 - 145, 86, 0xFFAAAAAA, false);
        } else if (commandButtons.isEmpty()) {
            graphics.text(this.font, Component.translatable("screen.commanddeck.library.no_matches"),
                    this.width / 2 - 145, 86, 0xFFAAAAAA, false);
        }
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}