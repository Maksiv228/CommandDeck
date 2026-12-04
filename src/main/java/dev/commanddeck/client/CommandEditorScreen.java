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
    private Button parameterAction;
    private Button dangerousButton;
    private int selectedParameter = -1;

    public CommandEditorScreen(Screen parent, CommandEntry entry, Runnable onSaved) {
        super(Component.translatable("screen.commanddeck.editor.title"));
        this.parent = parent;
        this.entry = entry;
        this.onSaved = onSaved;
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 150;
        int y = 38;
        name = field(left, y, "screen.commanddeck.editor.name", entry.name); y += 42;
        category = field(left, y, "screen.commanddeck.editor.category", entry.category); y += 42;
        template = field(left, y, "screen.commanddeck.editor.template", entry.template); y += 42;
        parameterName = field(left, y, "screen.commanddeck.editor.parameter_name", ""); y += 42;
        parameterDefault = field(left, y, "screen.commanddeck.editor.parameter_default", ""); y += 42;
        parameterHint = field(left, y, "screen.commanddeck.editor.parameter_hint", ""); y += 42;

        parameterAction = Button.builder(Component.translatable("screen.commanddeck.editor.add_parameter"),
                button -> addOrUpdateParameter())
                .bounds(left, y, 145, 20).build();
        this.addRenderableWidget(parameterAction);
        this.addRenderableWidget(Button.builder(Component.translatable("screen.commanddeck.editor.next_parameter"),
                button -> selectNextParameter())
                .bounds(left + 155, y, 145, 20).build());
        y += 25;
        this.addRenderableWidget(Button.builder(Component.translatable("screen.commanddeck.editor.remove_parameter"),
                button -> removeSelectedParameter())
                .bounds(left, y, 145, 20).build());
        dangerousButton = Button.builder(dangerLabel(), button -> {
            entry.dangerous = !entry.dangerous;
            dangerousButton.setMessage(dangerLabel());
        }).bounds(left + 155, y, 145, 20).build();
        this.addRenderableWidget(dangerousButton);

        this.addRenderableWidget(Button.builder(Component.translatable("screen.commanddeck.editor.save"), button -> save())
                .bounds(left, this.height - 32, 145, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.commanddeck.editor.preview"), button -> preview())
                .bounds(left + 155, this.height - 32, 145, 20).build());
        updateParameterStatus();
    }

    private Component dangerLabel() {
        return Component.translatable(entry.dangerous
                ? "screen.commanddeck.editor.dangerous_on"
                : "screen.commanddeck.editor.dangerous_off");
    }

    private void updateParameterStatus() {
        if (parameterAction != null) {
            parameterAction.setMessage(Component.translatable(selectedParameter >= 0
                    ? "screen.commanddeck.editor.update_parameter"
                    : "screen.commanddeck.editor.add_parameter"));
        }
    }

    private EditBox field(int x, int y, String translationKey, String value) {
        Component hint = Component.translatable(translationKey);
        EditBox box = new EditBox(this.font, x, y, 300, 20, hint);
        box.setMaxLength(512);
        box.setHint(hint);
        box.setValue(value == null ? "" : value);
        this.addRenderableWidget(box);
        return box;
    }

    private void selectNextParameter() {
        if (entry.parameters.isEmpty()) return;
        selectedParameter = (selectedParameter + 1) % entry.parameters.size();
        CommandParameter parameter = entry.parameters.get(selectedParameter);
        parameterName.setValue(parameter.name);
        parameterDefault.setValue(parameter.defaultValue == null ? "" : parameter.defaultValue);
        parameterHint.setValue(parameter.hint == null ? "" : parameter.hint);
        updateParameterStatus();
    }

    private void addOrUpdateParameter() {
        String key = parameterName.getValue().trim();
        if (key.isEmpty() || !key.matches("[A-Za-z0-9_]+")) return;
        boolean duplicate = entry.parameters.stream().anyMatch(p -> p.name.equals(key)
                && (selectedParameter < 0 || entry.parameters.indexOf(p) != selectedParameter));
        if (duplicate) return;
        if (selectedParameter >= 0 && selectedParameter < entry.parameters.size()) {
            CommandParameter old = entry.parameters.get(selectedParameter);
            old.name = key;
            old.label = key;
            old.defaultValue = parameterDefault.getValue();
            old.hint = parameterHint.getValue();
        } else {
            entry.parameters.add(new CommandParameter(key, key, parameterDefault.getValue(),
                    parameterHint.getValue(), true));
            selectedParameter = entry.parameters.size() - 1;
        }
        updateParameterStatus();
    }

    private void removeSelectedParameter() {
        if (selectedParameter < 0 || selectedParameter >= entry.parameters.size()) return;
        entry.parameters.remove(selectedParameter);
        selectedParameter = -1;
        parameterName.setValue("");
        parameterDefault.setValue("");
        parameterHint.setValue("");
        updateParameterStatus();
    }

    private void save() {
        entry.name = name.getValue().isBlank()
                ? Component.translatable("screen.commanddeck.editor.untitled").getString()
                : name.getValue().trim();
        entry.category = category.getValue().isBlank()
                ? Component.translatable("screen.commanddeck.editor.general").getString()
                : category.getValue().trim();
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
        graphics.text(this.font, Component.translatable("screen.commanddeck.editor.heading"),
                this.width / 2 - 150, 20, 0xFFFFFFFF, true);
        Component selected = selectedParameter >= 0 && selectedParameter < entry.parameters.size()
                ? Component.translatable("screen.commanddeck.editor.editing_parameter",
                    entry.parameters.get(selectedParameter).name)
                : Component.translatable("screen.commanddeck.editor.parameter_count", entry.parameters.size());
        graphics.text(this.font, selected, this.width / 2 - 150, this.height - 55, 0xFFAAAAAA, false);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}