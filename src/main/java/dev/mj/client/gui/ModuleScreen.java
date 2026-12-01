package dev.mj.client.gui;

import dev.mj.client.module.Module;
import dev.mj.client.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ModuleScreen extends Screen {
    private final Screen parent;
    private Module listening;
    private int pendingScale;
    private final Map<Module, ButtonWidget> toggles = new HashMap<>();
    private final Map<Module, ButtonWidget> binds = new HashMap<>();

    public ModuleScreen(Screen parent) {
        super(Text.literal("Mr Client by Mr Boouss"));
        this.parent = parent;
    }

    private static String keyName(int k) {
        if (k < 0) return "-";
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
            default -> "K" + k;
        };
    }

    private static int maxScale(MinecraftClient mc) {
        return Math.max(1, mc.getWindow().calculateScaleFactor(0, false));
    }

    private static int currentScale(MinecraftClient mc) {
        int v = mc.options.getGuiScale().getValue();
        return v == 0 ? (int) mc.getWindow().getScaleFactor() : v;
    }

    private Text toggleLabel(Module m) {
        return Text.literal(m.getName())
            .formatted(m.isEnabled() ? Formatting.GREEN : Formatting.GRAY);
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

    private class SizeSlider extends SliderWidget {
        private final int max;

        SizeSlider(int x, int y, int w, int h, int cur, int max) {
            super(x, y, w, h, Text.empty(), max <= 1 ? 0 : (Math.min(cur, max) - 1) / (double) (max - 1));
            this.max = max;
            updateMessage();
        }

        private int scale() {
            return 1 + (int) Math.round(this.value * (max - 1));
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal("GUI Size: " + scale()));
        }

        @Override
        protected void applyValue() {
            pendingScale = scale();
        }
    }

    @Override
    protected void init() {
        toggles.clear();
        binds.clear();
        int h = 16, gap = 1, tw = 84, bw = 38, inner = 2, colGap = 6;
        int colW = tw + inner + bw;
        List<Module> all = ModuleManager.all();
        int perCol = Math.max(1, (this.height - 36) / (h + gap));
        int cols = (all.size() + perCol - 1) / perCol;
        int totalW = cols * colW + (cols - 1) * colGap;
        int startX = this.width / 2 - totalW / 2;

        for (int i = 0; i < all.size(); i++) {
            Module m = all.get(i);
            int x = startX + (i / perCol) * (colW + colGap);
            int y = 8 + (i % perCol) * (h + gap);
            ButtonWidget t = ButtonWidget.builder(toggleLabel(m), btn -> {
                m.toggle();
                refresh();
            }).dimensions(x, y, tw, h).build();
            ButtonWidget b = ButtonWidget.builder(bindLabel(m), btn -> {
                listening = m;
                this.setFocused(null);
                refresh();
            }).dimensions(x + tw + inner, y, bw, h).build();
            toggles.put(m, t);
            binds.put(m, b);
            this.addDrawableChild(t);
            this.addDrawableChild(b);
        }

        int by = this.height - 20;
        this.addDrawableChild(new SizeSlider(this.width / 2 - 130, by, 120, h,
            currentScale(this.client), maxScale(this.client)));
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Done"),
            btn -> this.client.setScreen(parent))
            .dimensions(this.width / 2 + 10, by, 80, h).build());
    }

    @Override
    public void tick() {
        long window = this.client.getWindow().getHandle();

        if (pendingScale > 0
                && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_RELEASE) {
            int s = pendingScale;
            pendingScale = 0;
            if (s != currentScale(this.client)) {
                this.client.options.getGuiScale().setValue(s);
                this.client.options.write();
                this.client.onResolutionChanged();
            }
            return;
        }

        if (listening == null) return;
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
