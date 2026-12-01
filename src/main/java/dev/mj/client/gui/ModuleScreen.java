package dev.mj.client.gui;

import dev.mj.client.module.Module;
import dev.mj.client.module.ModuleManager;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class ModuleScreen extends Screen {
    private final Screen parent;

    public ModuleScreen(Screen parent) {
        super(Text.literal("Mr Client by Mr Boouss"));
        this.parent = parent;
    }

    private static Text label(Module m) {
        return Text.literal(m.getName() + ": " + (m.isEnabled() ? "ON" : "OFF"));
    }

    @Override
    protected void init() {
        int w = 160, h = 24, gap = 4;
        int x = this.width / 2 - w / 2;
        int y = 30;
        for (Module m : ModuleManager.all()) {
            ButtonWidget b = ButtonWidget.builder(label(m), btn -> {
                m.toggle();
                btn.setMessage(label(m));
            }).dimensions(x, y, w, h).build();
            this.addDrawableChild(b);
            y += h + gap;
        }
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Done"),
            btn -> this.client.setScreen(parent)).dimensions(x, y + 8, w, h).build());
    }
}
