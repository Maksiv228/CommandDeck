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
    private EditBox search;
    private int listTop;

    public CommandDeckScreen(Screen parent) {
        super(Component.literal("CommandDeck"));
        this.parent = parent;
        this.entries = new ArrayList<>(CommandLibraryStore.load());
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 150;
        this.search = new EditBox(this.font, left, 42, 300, 20, Component.literal("Search"));
        this.search.setHint(Component.literal("Search commands..."));
        this.addRenderableWidget(this.search);

        this.addRenderableWidget(Button.builder(Component.literal("+ New command"), button ->
                this.minecraft.gui.setScreen(new CommandEditorScreen(this, new CommandEntry(), this::reload)))
                .bounds(left, this.height - 34, 145, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Close"), button -> this.onClose())
                .bounds(left + 155, this.height - 34, 145, 20).build());

        this.listTop = 76;
        rebuildCommandButtons();
    }

    private void rebuildCommandButtons() {
        this.children().removeIf(child -> child instanceof Button);
        int left = this.width / 2 - 150;
        int y = listTop;
        String query = search == null ? "" : search.getValue().toLowerCase(Locale.ROOT);
        for (CommandEntry entry : entries) {
            if (!entry.name.toLowerCase(Locale.ROOT).contains(query)
                    && !entry.category.toLowerCase(Locale.ROOT).contains(query)) continue;
            if (y > this.height - 52) break;
            this.addRenderableWidget(Button.builder(
                    Component.literal(entry.name + "  ·  " + entry.category),
                    button -> this.minecraft.gui.setScreen(new CommandEditorScreen(this, entry, this::reload)))
                    .bounds(left, y, 300, 20).build());
            y += 24;
        }
    }

    private void reload() {
        entries.clear();
        entries.addAll(CommandLibraryStore.load());
        clearWidgets();
        init();
    }

    @Override
    public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics,
                                   int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.text(this.font, "Your reusable commands", this.width / 2 - 150, 25, 0xFFFFFFFF, true);
        if (entries.isEmpty()) {
            graphics.text(this.font, "No commands yet. Create your first command.", this.width / 2 - 145, 86, 0xFFAAAAAA, false);
        }
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}
