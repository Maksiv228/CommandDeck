package dev.commanddeck.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.commanddeck.model.CommandEntry;
import dev.commanddeck.model.CommandProfile;
import dev.commanddeck.storage.CommandLibraryStore;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class CommandDeckClient implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("commanddeck", "main"));
    private static final Set<Integer> HELD_KEYS = new HashSet<>();
    private static List<CommandEntry> activeCommands = new ArrayList<>();
    private static KeyMapping openLibrary;

    @Override
    public void onInitializeClient() {
        openLibrary = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.commanddeck.open_library",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_GRAVE,
                CATEGORY
        ));
        refreshBindings();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openLibrary.consumeClick()) {
                if (client.player != null) client.gui.setScreen(new CommandDeckScreen(null));
            }

            if (client.player == null) {
                HELD_KEYS.clear();
                return;
            }

            long window = client.getWindow().getWindow();
            Set<Integer> downNow = new HashSet<>();
            for (CommandEntry command : activeCommands) {
                int keyCode = command.keyCode;
                if (keyCode < 0 || !InputConstants.isKeyDown(window, keyCode)) continue;
                downNow.add(keyCode);
                if (!HELD_KEYS.contains(keyCode) && client.screen == null) {
                    client.gui.setScreen(new CommandPreviewScreen(null, command));
                    break;
                }
            }
            HELD_KEYS.retainAll(downNow);
            HELD_KEYS.addAll(downNow);
        });
    }

    public static void refreshBindings() {
        List<CommandProfile> profiles = CommandLibraryStore.loadProfiles();
        String activeId = CommandLibraryStore.loadActiveProfileId(profiles);
        activeCommands = profiles.stream()
                .filter(profile -> profile.id.equals(activeId))
                .findFirst()
                .map(profile -> new ArrayList<>(profile.commands))
                .orElseGet(ArrayList::new);
    }
}
