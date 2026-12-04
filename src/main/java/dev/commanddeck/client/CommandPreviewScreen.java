package dev.commanddeck.client;

import dev.commanddeck.model.CommandEntry;
import dev.commanddeck.model.CommandTemplate;
import dev.commanddeck.storage.CommandLibraryStore;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CommandPreviewScreen extends Screen {
    private final Screen parent;
    private final CommandEntry entry;
    private final List<EditBox> values = new ArrayList<>();
    private String preview = "";
    private String confirmedDangerCommand;

    public CommandPreviewScreen(Screen parent, CommandEntry entry) {
        super(Component.translatable("screen.commanddeck.preview.title"));
        this.parent = parent;
        this.entry = entry;
    }

    @Override
    protected void init() {
        values.clear();
        int left = this.width / 2 - 150;
        int y = 42;
        for (dev.commanddeck.model.CommandParameter parameter : entry.parameters) {
            if (y > this.height - 132) break;
            EditBox field = new EditBox(this.font, left, y, 300, 20, Component.literal(parameter.label));
            field.setMaxLength(256);
            field.setHint(Component.literal(parameter.hint == null || parameter.hint.isBlank()
                    ? parameter.label : parameter.hint));
            String initial = parameter.lastValue == null || parameter.lastValue.isBlank()
                    ? parameter.defaultValue : parameter.lastValue;
            field.setValue(initial == null ? "" : initial);
            values.add(field);
            this.addRenderableWidget(field);
            y += 27;
        }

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
        refreshPreview();
    }

    private Map<String, String> collectValues() {
        Map<String, String> result = new HashMap<>();
        for (int i = 0; i < Math.min(values.size(), entry.parameters.size()); i++) {
            result.put(entry.parameters.get(i).name, values.get(i).getValue());
        }
        return result;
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
        if (rendered.contains("{{")) {
            preview = Component.translatable("screen.commanddeck.preview.unknown_placeholder").getString();
            return false;
        }
        return true;
    }

    private void persistValues(Map<String, String> current) {
        for (int i = 0; i < entry.parameters.size(); i++) {
            if (i < values.size()) entry.parameters.get(i).lastValue = current.getOrDefault(entry.parameters.get(i).name, "");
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
        graphics.text(this.font, Component.translatable("screen.commanddeck.preview.heading"),
                this.width / 2 - 150, 20, 0xFFFFFFFF, true);
        graphics.fill(this.width / 2 - 150, this.height - 108, this.width / 2 + 150,
                this.height - 84, 0xFF202830);
        graphics.text(this.font, preview, this.width / 2 - 144, this.height - 101, 0xFFFFFFFF, false);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}