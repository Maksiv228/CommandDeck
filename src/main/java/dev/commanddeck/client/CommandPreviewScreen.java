package dev.commanddeck.client;

import dev.commanddeck.model.CommandEntry;
import dev.commanddeck.model.CommandParameter;
import dev.commanddeck.model.CommandTemplate;
import dev.commanddeck.storage.CommandLibraryStore;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class CommandPreviewScreen extends Screen {
    private final Screen parent;
    private final CommandEntry entry;
    private final List<EditBox> values = new ArrayList<>();
    private final Map<String, String> workingValues = new LinkedHashMap<>();
    private String preview = "";
    private String confirmedDangerCommand;
    private int pageIndex;
    private int pageStart;
    private int rowsPerPage;
    private Button previousPage;
    private Button nextPage;

    public CommandPreviewScreen(Screen parent, CommandEntry entry) {
        super(Component.translatable("screen.commanddeck.preview.title"));
        this.parent = parent;
        this.entry = entry;
        workingValues.putAll(CommandTemplate.defaults(entry));
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 150;
        rowsPerPage = Math.max(1, (this.height - 180) / 27);
        previousPage = Button.builder(Component.literal("‹"), button -> changePage(-1))
                .bounds(left + 248, 16, 24, 18).build();
        nextPage = Button.builder(Component.literal("›"), button -> changePage(1))
                .bounds(left + 276, 16, 24, 18).build();
        this.addRenderableWidget(previousPage);
        this.addRenderableWidget(nextPage);

        this.addRenderableWidget(Button.builder(Component.translatable("screen.commanddeck.preview.refresh"),
                button -> refreshPreview())
                .bounds(left, this.height - 78, 145, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.commanddeck.preview.send"), button -> send())
                .bounds(left + 155, this.height - 78, 145, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.commanddeck.preview.insert"), button -> insertInChat())
                .bounds(left, this.height - 52, 145, 20).build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.commanddeck.preview.back"),
                button -> this.minecraft.gui.setScreen(parent))
                .bounds(left + 155, this.height - 52, 145, 20).build());
        rebuildValueFields();
        refreshPreview();
    }

    private int pageCount() {
        return Math.max(1, (entry.parameters.size() + rowsPerPage - 1) / rowsPerPage);
    }

    private void storeVisibleValues() {
        for (int i = 0; i < values.size(); i++) {
            int parameterIndex = pageStart + i;
            if (parameterIndex < entry.parameters.size()) {
                workingValues.put(entry.parameters.get(parameterIndex).name, values.get(i).getValue());
            }
        }
    }

    private void changePage(int direction) {
        storeVisibleValues();
        pageIndex = Math.max(0, Math.min(pageCount() - 1, pageIndex + direction));
        rebuildValueFields();
        refreshPreview();
    }

    private void rebuildValueFields() {
        for (EditBox field : values) this.removeWidget(field);
        values.clear();
        int left = this.width / 2 - 150;
        pageStart = pageIndex * rowsPerPage;
        int end = Math.min(entry.parameters.size(), pageStart + rowsPerPage);
        int y = 42;
        for (int i = pageStart; i < end; i++) {
            CommandParameter parameter = entry.parameters.get(i);
            EditBox field = new EditBox(this.font, left, y, 300, 20, Component.literal(parameter.label));
            field.setMaxLength(256);
            field.setHint(Component.literal(parameter.hint == null || parameter.hint.isBlank()
                    ? parameter.label : parameter.hint));
            String initial = workingValues.getOrDefault(parameter.name, "");
            field.setValue(initial == null ? "" : initial);
            values.add(field);
            this.addRenderableWidget(field);
            y += 27;
        }
    }

    private Map<String, String> collectValues() {
        storeVisibleValues();
        return new LinkedHashMap<>(workingValues);
    }

    private void refreshPreview() {
        preview = CommandTemplate.render(entry, collectValues());
        confirmedDangerCommand = null;
    }

    private boolean validate(Map<String, String> current) {
        if (CommandTemplate.hasMissingRequired(entry, current)) {
            preview = Component.translatable("screen.commanddeck.preview.missing_required").getString();
            return false;
        }
        String rendered = CommandTemplate.render(entry, current);
        if (rendered.contains("{{") || rendered.matches(".*<[^<>]+>.*")) {
            preview = Component.translatable("screen.commanddeck.preview.unknown_placeholder").getString();
            return false;
        }
        return true;
    }

    private void persistValues(Map<String, String> current) {
        for (CommandParameter parameter : entry.parameters) {
            parameter.lastValue = current.getOrDefault(parameter.name, "");
        }
        List<CommandEntry> all = CommandLibraryStore.load();
        all.removeIf(existing -> existing.id.equals(entry.id));
        all.add(entry);
        CommandLibraryStore.save(all);
    }

    private void send() {
        Map<String, String> current = collectValues();
        if (!validate(current)) return;
        String command = CommandTemplate.render(entry, current).trim();
        if (command.isBlank()) return;
        if (entry.dangerous && !command.equals(confirmedDangerCommand)) {
            confirmedDangerCommand = command;
            preview = Component.translatable("screen.commanddeck.preview.danger_warning").getString();
            return;
        }
        if (this.minecraft.player != null) {
            persistValues(current);
            this.minecraft.player.connection.sendCommand(command.startsWith("/")
                    ? command.substring(1) : command);
            this.minecraft.gui.setScreen(null);
        }
    }

    private void insertInChat() {
        Map<String, String> current = collectValues();
        if (!validate(current)) return;
        String command = CommandTemplate.render(entry, current).trim();
        if (command.isBlank()) return;
        persistValues(current);
        this.minecraft.gui.setScreen(new ChatScreen(command, false));
    }

    @Override
    public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics,
                                   int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        int left = this.width / 2 - 150;
        graphics.text(this.font, Component.translatable("screen.commanddeck.preview.heading"),
                left, 20, 0xFFFFFFFF, true);
        if (pageCount() > 1) {
            graphics.text(this.font, Component.literal((pageIndex + 1) + "/" + pageCount()),
                    left + 224, 20, 0xFFAAAAAA, false);
        }
        graphics.fill(left, this.height - 108, left + 300,
                this.height - 84, 0xFF202830);
        graphics.text(this.font, preview, left + 6, this.height - 101, 0xFFFFFFFF, false);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}
