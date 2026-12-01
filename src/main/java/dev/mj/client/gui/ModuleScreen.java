package dev.mj.client.gui;

import dev.mj.client.module.Module;
import dev.mj.client.module.ModuleManager;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ModuleScreen extends Screen {
    private final Screen parent;
    private Module listening;
    private final Map<Module, ButtonWidget> toggles = new HashMap<>();
    private final Map<Module, ButtonWidget> binds = new HashMap<>();

    public ModuleScreen(Screen parent) {
        super(Text.literal("Mr Client by Mr Boouss"));
        this.parent = parent;
    }

    private static String keyName(int k) {
        if (k < 0) return "None";
        String n = GLFW.glfwGetKeyName(k, 0);
        if (n != null) return n.toUpperCase();
        if (k >= 290 && k <= 301) return "F" + (k - 289);
        return switch (k) {
            case 32 -> "Space";
            case 257 -> "Enter";
            case 258 -> "Tab";
            case 340 -> "LShift";
            case 344 -> "RShift";
            case 341 -> "LCtrl";
            case 345 -> "RCtrl";
            case 342 -> "LAlt";
            case 346 -> "RAlt";
            default -> "Key " + k;
        };
    }

    private Text toggleLabel(Module m) {
        return Text.literal(m.getName() + ": " + (m.isEnabled() ? "ON" : "OFF"));
    }

    private Text bindLabel(Module m) {
        return Text.literal(listening == m ? "..." : keyName(m.getKey()));
    }

    private void refresh() {
        for (Module m : ModuleManager.all()) {
            toggles.get(m).setMessage(toggleLabel(m));
            binds.get(m).setMessage(bindLabel(m));
        }
    }

    @Override
    protected void init() {
        toggles.clear();
        binds.clear();
        int h = 20, gap = 2, tw = 110, bw = 50, colGap = 8;
        int colW = tw + bw + 4;
        List<Module> all = ModuleManager.all();
        int perCol = Math.max(1, (this.height - 60) / (h + gap));
        int cols = (all.size() + perCol - 1) / perCol;
        int totalW = cols * colW + (cols - 1) * colGap;
        int startX = this.width / 2 - totalW / 2;

        for (int i = 0; i < all.size(); i++) {
            Module m = all.get(i);
            int x = startX + (i / perCol) * (colW + colGap);
            int y = 20 + (i % perCol) * (h + gap);
            ButtonWidget t = ButtonWidget.builder(toggleLabel(m), btn -> {
                m.toggle();
                refresh();
            }).dimensions(x, y, tw, h).build();
            ButtonWidget b = ButtonWidget.builder(bindLabel(m), btn -> {
                listening = m;
                this.setFocused(null);
                refresh();
            }).dimensions(x + tw + 4, y, bw, h).build();
            toggles.put(m, t);
            binds.put(m, b);
            this.addDrawableChild(t);
            this.addDrawableChild(b);
        }
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Done"),
            btn -> this.client.setScreen(parent))
            .dimensions(this.width / 2 - 60, this.height - 28, 120, h).build());
    }

    @Override
    public void tick() {
        if (listening == null) return;
        long window = this.client.getWindow().getHandle();
        for (int k = 32; k <= 348; k++) {
            if (k == GLFW.GLFW_KEY_ESCAPE) continue;
            if (GLFW.glfwGetKey(window, k) == GLFW.GLFW_PRESS) {
                listening.setKey(k == GLFW.GLFW_KEY_BACKSPACE ? -1 : k);
                listening = null;
                refresh();
                return;
            }
        }
    }

    @Override
    public void removed() {
        ModuleManager.save();
    }
                }
