package dev.commanddeck.client;

import dev.commanddeck.model.CommandEntry;
import dev.commanddeck.model.CommandParameter;
import dev.commanddeck.model.CommandTemplate;
import dev.commanddeck.storage.CommandLibraryStore;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CommandEditorScreen extends Screen {
    private final Screen parent;
    private final CommandEntry entry;
    private final Runnable onSaved;
    private EditBox name;
    private EditBox category;
    private EditBox template;
    private Button dangerousButton;
    private final Map<String, EditBox> defaultFields = new LinkedHashMap<>();
    private int parameterTop;

    public CommandEditorScreen(Screen parent, CommandEntry entry, Runnable onSaved) {
        super(Component.translatable("screen.commanddeck.editor.title"));
        this.parent = parent;
        this.entry = entry;
        this.onSaved = onSaved;
        if (entry.parameters == null) entry.parameters = new java.util.ArrayList<>();
        CommandTemplate.synchronizeParameters(entry);
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 150;
        name = field(left, 42, "screen.commanddeck.editor.name", entry.name, 300);
        category = field(left, 88, "screen.commanddeck.editor.category", entry.category, 300);
        template = field(left, 134, "screen.commanddeck.editor.template", entry.template, 300);
        parameterTop = 184;
        template.setResponder(value -> {
            CommandTemplate.synchronizeParameters(entry);
            if (!new java.util.ArrayList<>(defaultFields.keySet()).equals(CommandTemplate.parameterNames(value))) {
                rebuildParameterFields();
            }
        });

        dangerousButton = Button.builder(dangerLabel(), button -> {
            entry.dangerous = !entry.dangerous;
            dangerousButton.setMessage(dangerLabel());
        }).bounds(left, this.height - 60, 145, 20).build();
        this.addRenderableWidget(dangerousButton);
        this.addRenderableWidget(Button.builder(Component.translatable("screen.commanddeck.editor.save"), button -> save())
                .bounds(left, this.height - 32, 145, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.commanddeck.editor.preview"), button -> preview())
                .bounds(left + 155, this.height - 32, 145, 20).build());
        rebuildParameterFields();
    }

    private Component dangerLabel() {
        return Component.translatable(entry.dangerous
                ? "screen.commanddeck.editor.dangerous_on"
                : "screen.commanddeck.editor.dangerous_off");
    }

    private EditBox field(int x, int y, String translationKey, String value, int width) {
        Component hint = Component.translatable(translationKey);
        EditBox box = new EditBox(this.font, x, y, width, 20, hint);
        box.setMaxLength(512);
        box.setHint(hint);
        box.setValue(value == null ? "" : value);
        this.addRenderableWidget(box);
        return box;
    }

    private void rebuildParameterFields() {
        for (EditBox field : defaultFields.values()) this.removeWidget(field);
        defaultFields.clear();
        int left = this.width / 2 - 150;
        int y = parameterTop;
        int availableRows = Math.max(1, (this.height - parameterTop - 78) / 25);
        int shown = 0;
        for (CommandParameter parameter : entry.parameters) {
            if (shown >= availableRows) break;
            EditBox value = new EditBox(this.font, left + 82, y, 218, 20,
                    Component.translatable("screen.commanddeck.editor.parameter_default"));
            value.setMaxLength(256);
            value.setHint(Component.translatable("screen.commanddeck.editor.parameter_default"));
            value.setValue(parameter.defaultValue == null ? "" : parameter.defaultValue);
            defaultFields.put(parameter.name, value);
            this.addRenderableWidget(value);
            y += 25;
            shown++;
        }
    }

    private void collectDefaults() {
        for (CommandParameter parameter : entry.parameters) {
            EditBox field = defaultFields.get(parameter.name);
            if (field != null) parameter.defaultValue = field.getValue();
        }
    }

    private void save() {
        collectDefaults();
        entry.name = name.getValue().isBlank()
                ? Component.translatable("screen.commanddeck.editor.untitled").getString()
                : name.getValue().trim();
        entry.category = category.getValue().isBlank()
                ? Component.translatable("screen.commanddeck.editor.general").getString()
                : category.getValue().trim();
        entry.template = template.getValue().trim();
        CommandTemplate.synchronizeParameters(entry);
        List<CommandEntry> entries = CommandLibraryStore.load();
        entries.removeIf(existing -> existing.id.equals(entry.id));
        entries.add(entry);
        CommandLibraryStore.save(entries);
        onSaved.run();
        this.minecraft.gui.setScreen(parent);
    }

    private void preview() {
        collectDefaults();
        entry.name = name.getValue();
        entry.category = category.getValue();
        entry.template = template.getValue();
        CommandTemplate.synchronizeParameters(entry);
        this.minecraft.gui.setScreen(new CommandPreviewScreen(this, entry));
    }

    @Override
    public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics,
                                   int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        int left = this.width / 2 - 150;
        graphics.text(this.font, Component.translatable("screen.commanddeck.editor.heading"),
                left, 20, 0xFFFFFFFF, true);
        graphics.text(this.font, Component.translatable("screen.commanddeck.editor.parameters_auto"),
                left, 164, 0xFFAAAAAA, false);
        int y = parameterTop + 6;
        int shown = 0;
        int availableRows = Math.max(1, (this.height - parameterTop - 78) / 25);
        for (CommandParameter parameter : entry.parameters) {
            if (shown++ >= availableRows) break;
            graphics.text(this.font, Component.literal(parameter.name), left, y, 0xFFFFFFFF, false);
            y += 25;
        }
        if (entry.parameters.size() > defaultFields.size()) {
            graphics.text(this.font, Component.translatable("screen.commanddeck.editor.parameters_hidden",
                    entry.parameters.size() - defaultFields.size()), left, this.height - 76, 0xFFFFCC66, false);
        }
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}
