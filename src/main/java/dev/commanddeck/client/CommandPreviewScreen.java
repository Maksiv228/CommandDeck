package dev.commanddeck.client;

import dev.commanddeck.model.CommandEntry;
import dev.commanddeck.model.CommandParameter;
import dev.commanddeck.model.CommandTemplate;
import dev.commanddeck.storage.CommandLibraryStore;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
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

    public CommandPreviewScreen(Screen parent, CommandEntry entry) {
        super(Component.literal("Preview command"));
        this.parent = parent;
        this.entry = entry;
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 150;
        int y = 42;
        for (CommandParameter parameter : entry.parameters) {
            if (y > this.height - 100) break;
            EditBox field = new EditBox(this.font, left, y, 300, 20, Component.literal(parameter.label));
            field.setMaxLength(256);
            field.setHint(Component.literal(parameter.hint == null || parameter.hint.isBlank()
                    ? parameter.label : parameter.hint));
            String initial = parameter.lastValue == null || parameter.lastValue.isBlank()
                    ? parameter.defaultValue : parameter.lastValue;
            field.setValue(initial == null ? "" : initial);
            values.add(field);
            this.addRenderableWidget(field);
            y += 28;
        }

        this.addRenderableWidget(Button.builder(Component.literal("Refresh preview"), button -> refreshPreview())
                .bounds(left, this.height - 56, 145, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Send command"), button -> send())
                .bounds(left + 155, this.height - 56, 145, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Back"), button -> this.minecraft.gui.setScreen(parent))
                .bounds(left, this.height - 30, 300, 20).build());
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
    }

    private void send() {
        Map<String, String> current = collectValues();
        if (CommandTemplate.hasMissingRequired(entry, current)) {
            preview = "Fill in all required fields first.";
            return;
        }
        String command = CommandTemplate.render(entry, current);
        if (command.isBlank()) return;
        if (this.minecraft.player != null) {
            for (int i = 0; i < entry.parameters.size(); i++) {
                if (i < values.size()) entry.parameters.get(i).lastValue = values.get(i).getValue();
            }
            List<CommandEntry> all = CommandLibraryStore.load();
            all.removeIf(existing -> existing.id.equals(entry.id));
            all.add(entry);
            CommandLibraryStore.save(all);
            this.minecraft.player.connection.sendCommand(command.startsWith("/")
                    ? command.substring(1) : command);
            this.minecraft.gui.setScreen(null);
        }
    }

    @Override
    public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics,
                                   int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        graphics.text(this.font, "PREVIEW BEFORE SENDING", this.width / 2 - 150, 20, 0xFFFFFFFF, true);
        graphics.fill(this.width / 2 - 150, this.height - 88, this.width / 2 + 150,
                this.height - 64, 0xFF202830);
        graphics.text(this.font, preview, this.width / 2 - 144, this.height - 81, 0xFFFFFFFF, false);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }
}
