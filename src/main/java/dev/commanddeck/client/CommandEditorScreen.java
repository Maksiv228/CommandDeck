package dev.commanddeck.client;

import dev.commanddeck.model.CommandEntry;
import dev.commanddeck.model.CommandParameter;
import dev.commanddeck.model.CommandTemplate;
import dev.commanddeck.storage.CommandLibraryStore;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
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
    private EditBox keyCodeField;
    private boolean bindingConflict;
    private final Map<String, EditBox> defaultFields = new LinkedHashMap<>();
    private final java.util.List<Button> suggestionButtons = new java.util.ArrayList<>();
    private int parameterTop;
    private int parameterPage;
    private Button previousParameters;
    private Button nextParameters;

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
        parameterTop = 224;
        template.setResponder(value -> {
            collectDefaults();
            CommandTemplate.synchronizeParameters(entry);
            if (!new java.util.ArrayList<>(defaultFields.keySet()).equals(CommandTemplate.parameterNames(value))) {
                parameterPage = 0;
                rebuildParameterFields();
            }
            requestSuggestions(value);
        });
        requestSuggestions(template.getValue());

        dangerousButton = Button.builder(dangerLabel(), button -> {
            entry.dangerous = !entry.dangerous;
            dangerousButton.setMessage(dangerLabel());
        }).bounds(left, this.height - 60, 145, 20).build();
        this.addRenderableWidget(dangerousButton);
        keyCodeField = new EditBox(this.font, left + 155, this.height - 60, 145, 20,
                Component.translatable("screen.commanddeck.editor.keybind"));
        keyCodeField.setMaxLength(8);
        keyCodeField.setHint(Component.translatable("screen.commanddeck.editor.keybind_hint"));
        keyCodeField.setValue(entry.keyCode < 0 ? "" : Integer.toString(entry.keyCode));
        this.addRenderableWidget(keyCodeField);
        this.addRenderableWidget(Button.builder(Component.translatable("screen.commanddeck.editor.save"), button -> save())
                .bounds(left, this.height - 32, 145, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.commanddeck.editor.preview"), button -> preview())
                .bounds(left + 155, this.height - 32, 145, 20).build());
        previousParameters = Button.builder(Component.literal("‹"), button -> changeParameterPage(-1))
                .bounds(left + 248, 202, 24, 18).build();
        nextParameters = Button.builder(Component.literal("›"), button -> changeParameterPage(1))
                .bounds(left + 276, 202, 24, 18).build();
        this.addRenderableWidget(previousParameters);
        this.addRenderableWidget(nextParameters);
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

    private void requestSuggestions(String raw) {
        for (Button button : suggestionButtons) this.removeWidget(button);
        suggestionButtons.clear();
        if (this.minecraft == null || this.minecraft.player == null || raw == null || raw.isBlank()) return;
        String command = raw.startsWith("/") ? raw.substring(1) : raw;
        if (command.isBlank()) return;
        try {
            var connection = this.minecraft.player.connection;
            var dispatcher = connection.getCommands();
            ClientSuggestionProvider provider = connection.getSuggestionsProvider();
            ParseResults<ClientSuggestionProvider> parsed = dispatcher.parse(command, provider);
            dispatcher.getCompletionSuggestions(parsed).thenAccept(result ->
                    this.minecraft.execute(() -> showSuggestions(raw, result)));
        } catch (Exception exception) {
            // Suggestions are optional; manual command entry always remains available.
        }
    }

    private void showSuggestions(String query, Suggestions suggestions) {
        if (template == null || !template.getValue().equals(query)) return;
        int left = this.width / 2 - 150;
        int index = 0;
        for (Suggestion suggestion : suggestions.getList()) {
            if (index >= 3) break;
            final Suggestion selected = suggestion;
            Button button = Button.builder(Component.literal(selected.getText()), widget -> {
                String current = template.getValue();
                int offset = current.startsWith("/") ? 1 : 0;
                int start = Math.min(current.length(), selected.getRange().getStart() + offset);
                int end = Math.min(current.length(), selected.getRange().getEnd() + offset);
                String updated = current.substring(0, start) + selected.getText() + current.substring(end);
                template.setValue(updated);
                template.setCursorPosition(Math.min(updated.length(), start + selected.getText().length()));
            }).bounds(left + index * 102, 178, 98, 20).build();
            suggestionButtons.add(button);
            this.addRenderableWidget(button);
            index++;
        }
    }

    private int parameterRowsPerPage() {
        return Math.max(1, (this.height - parameterTop - 78) / 25);
    }

    private int parameterPageCount() {
        return Math.max(1, (entry.parameters.size() + parameterRowsPerPage() - 1) / parameterRowsPerPage());
    }

    private void changeParameterPage(int direction) {
        collectDefaults();
        parameterPage = Math.max(0, Math.min(parameterPageCount() - 1, parameterPage + direction));
        rebuildParameterFields();
    }

    private void rebuildParameterFields() {
        for (EditBox field : defaultFields.values()) this.removeWidget(field);
        defaultFields.clear();
        int left = this.width / 2 - 150;
        int y = parameterTop;
        int availableRows = parameterRowsPerPage();
        int start = parameterPage * availableRows;
        int end = Math.min(entry.parameters.size(), start + availableRows);
        for (int i = start; i < end; i++) {
            CommandParameter parameter = entry.parameters.get(i);
            EditBox value = new EditBox(this.font, left + 82, y, 218, 20,
                    Component.translatable("screen.commanddeck.editor.parameter_default"));
            value.setMaxLength(256);
            value.setHint(Component.translatable("screen.commanddeck.editor.parameter_default"));
            value.setValue(parameter.defaultValue == null ? "" : parameter.defaultValue);
            defaultFields.put(parameter.name, value);
            this.addRenderableWidget(value);
            y += 25;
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
        bindingConflict = false;
        int requestedKey = -1;
        try {
            if (!keyCodeField.getValue().isBlank()) requestedKey = Integer.parseInt(keyCodeField.getValue().trim());
        } catch (NumberFormatException ignored) {
            bindingConflict = true;
            return;
        }
        if (requestedKey < -1 || requestedKey > 512) {
            bindingConflict = true;
            return;
        }
        List<CommandEntry> entries = CommandLibraryStore.load();
        final int keyForCheck = requestedKey;
        if (keyForCheck >= 0 && entries.stream().anyMatch(existing ->
                !existing.id.equals(entry.id) && existing.keyCode == keyForCheck)) {
            bindingConflict = true;
            return;
        }
        entry.keyCode = requestedKey;
        entry.name = name.getValue().isBlank()
                ? Component.translatable("screen.commanddeck.editor.untitled").getString()
                : name.getValue().trim();
        entry.category = category.getValue().isBlank()
                ? Component.translatable("screen.commanddeck.editor.general").getString()
                : category.getValue().trim();
        entry.template = template.getValue().trim();
        CommandTemplate.synchronizeParameters(entry);
        entries.removeIf(existing -> existing.id.equals(entry.id));
        entries.add(entry);
        CommandLibraryStore.save(entries);
        CommandDeckClient.refreshBindings();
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
        graphics.text(this.font, Component.translatable("screen.commanddeck.editor.suggestions"),
                left, 164, 0xFFAAAAAA, false);
        graphics.text(this.font, Component.translatable("screen.commanddeck.editor.parameters_auto"),
                left, 207, 0xFFAAAAAA, false);
        graphics.text(this.font, Component.translatable("screen.commanddeck.editor.keybind_label"),
                left + 155, this.height - 76, 0xFFAAAAAA, false);
        if (bindingConflict) {
            graphics.text(this.font, Component.translatable("screen.commanddeck.editor.keybind_conflict"),
                    left, this.height - 76, 0xFFFF5555, false);
        }
        int y = parameterTop + 6;
        int start = parameterPage * parameterRowsPerPage();
        int end = Math.min(entry.parameters.size(), start + parameterRowsPerPage());
        for (int i = start; i < end; i++) {
            graphics.text(this.font, Component.literal(entry.parameters.get(i).name), left, y, 0xFFFFFFFF, false);
            y += 25;
        }
        if (parameterPageCount() > 1) {
            graphics.text(this.font, Component.literal((parameterPage + 1) + "/" + parameterPageCount()),
                    left + 224, 207, 0xFFAAAAAA, false);
        }
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}
