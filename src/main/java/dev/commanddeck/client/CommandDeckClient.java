package dev.commanddeck.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class CommandDeckClient implements ClientModInitializer {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("commanddeck", "main"));
    private static KeyMapping openLibrary;

    @Override
    public void onInitializeClient() {
        openLibrary = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.commanddeck.open_library",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_GRAVE,
                CATEGORY
        ));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openLibrary.consumeClick()) {
                if (client.player != null) {
                    client.player.displayClientMessage(
                            Component.literal("CommandDeck: library UI is coming next."), false);
                }
            }
        });
    }
}
