package de.tripletap;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class TripleTapClient implements ClientModInitializer {
    private static KeyBinding runKey;
    private final Combo combo = new Combo();

    @Override
    public void onInitializeClient() {
        Config.load();
        runKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.tripletap.run",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                "key.categories.tripletap"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (runKey.wasPressed()) {
                combo.toggle(client);
            }
            combo.tick(client);
        });
    }
}
