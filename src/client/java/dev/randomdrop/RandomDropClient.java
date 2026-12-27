package dev.randomdrop;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class RandomDropClient implements ClientModInitializer {
    @Override public void onInitialize() {
        KeyMapping toggle = KeyBindingHelper.registerKeyBinding(
            new KeyMapping("key.randomdrop.toggle", GLFW.GLFW_KEY_R,
                KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggle.consumeClick()) {
                if (client.player != null && client.getConnection() != null)
                    client.getConnection().sendCommand("randomdrop");
            }
        });
    }
}
