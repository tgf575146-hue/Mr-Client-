package dev.mj.client;

import dev.mj.client.gui.ModuleScreen;
import dev.mj.client.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class MJClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(ModuleManager::tick);

        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof GameMenuScreen) {
                Screens.getButtons(screen).add(
                    ButtonWidget.builder(Text.literal("Mr Client by Mr Boouss"),
                        btn -> client.setScreen(new ModuleScreen(screen)))
                        .dimensions(w / 2 - 102, 8, 204, 20).build());
            }
        });
    }
}
