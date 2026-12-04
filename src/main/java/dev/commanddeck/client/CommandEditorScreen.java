package dev.commanddeck.client;

import dev.commanddeck.model.CommandEntry;
import dev.commanddeck.model.CommandParameter;
import dev.commanddeck.storage.CommandLibraryStore;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

public final class CommandEditorScreen extends Screen {
    private final Screen parent;
    private final CommandEntry entry;
    private final Runnable onSaved;
    private EditBox name;
    private EditBox category;
    private EditBox template;
    private EditBox parameterName;
    private EditBox parameterDefault;
    private EditBox parameterHint;

    public CommandEditorScreen(Screen parent, CommandEntry entry, Runnable onSaved) {
        super(Component.literal("Edit command"));
        this.parent = parent;
        this.entry = entry;
        this.onSaved = onSaved;
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 150;
        int y = 38;
        name = field(left, y, "Command name", entry.name); y += 42;
        category = field(left, y, "Category", entry.category); y += 42;
        template = field(left, y, "Command template (use {{name}})", entry.template); y += 42;
        parameterName = field(left, y, "New parameter name (optional)", ""); y += 42;
        parameterDefault = field(left, y, "Parameter default value", ""); y += 42;
        parameterHint = field(left, y, "Parameter hint", ""); y += 42;

        this.addRenderableWidget(Button.builder(Component.literal("Add parameter"), button -> addParameter())
                .bounds(left, y, 145, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Save"), button -> save())
                .bounds(left + 155, y, 145, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Back"), button -> this.minecraft.gui.setScreen(parent))
                .bounds(left, this.height - 32, 145, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Preview"), button -> preview())
                .bounds(left + 155, this.height - 32, 145, 20).build());
    }

    private EditBox field(int x, int y, String hint, String value) {
        EditBox box = new EditBox(this.font, x, y, 300, 20, Component.literal(hint));
        box.setMaxLength(512);
        box.setHint(Component.literal(hint));
        box.setValue(value == null ? "" : value);
        this.addRenderableWidget(box);
        return box;
    }

    private void addParameter() {
        String key = parameterName.getValue().trim();
        if (key.isEmpty()) return;
        boolean exists = entry.parameters.stream().anyMatch(p -> p.name.equals(key));
        if (exists) return;
        entry.parameters.add(new CommandParameter(key, key, parameterDefault.getValue(),
                parameterHint.getValue(), true));
        parameterName.setValue("");
        parameterDefault.setValue("");
        parameterHint.setValue("");
    }

    private void save() {
        entry.name = name.getValue().isBlank() ? "Untitled command" : name.getValue().trim();
        entry.category = category.getValue().isBlank() ? "General" : category.getValue().trim();
        entry.template = template.getValue().trim();
        List<CommandEntry> entries = CommandLibraryStore.load();
        entries.removeIf(existing -> existing.id.equals(entry.id));
        entries.add(entry);
        CommandLibraryStore.save(entries);
        onSaved.run();
        this.minecraft.gui.setScreen(parent);
    }

    private void preview() {
        entry.name = name.getValue();
        entry.category = category.getValue();
        entry.template = template.getValue();
        this.minecraft.gui.setScreen(new CommandPreviewScreen(this, entry));
    }

    @Override
    public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics,
                                   int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.text(this.font, "COMMAND DETAILS", this.width / 2 - 150, 20, 0xFFFFFFFF, true);
        graphics.text(this.font, "Parameters are inserted as {{name}} in the template.", this.width / 2 - 150,
                this.height - 55, 0xFFAAAAAA, false);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}
