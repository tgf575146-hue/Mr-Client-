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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Flat module list (no tabs): every module is a button + a small key-bind button,
 * laid out in columns, with a GUI Size slider and a Done button at the bottom.
 */
public class ModuleScreen extends Screen {
    private final Screen parent;
    private Module listening;
    private int pendingScale;
    private int tab = 0;

    private static final String[] ORDER = {"Combat", "Movement", "Player", "Visuals", "HUD", "Misc"};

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

    private static String category(Module m) {
        String n = m.getName().toLowerCase().replace(" ", "");
        if (n.endsWith("esp")) return "Visuals";
        return switch (n) {
            case "killaura", "triggerbot", "autoclicker", "aimassist", "shieldbreaker",
                 "criticals", "macecriticals", "macereach", "hitbox", "antiknockback",
                 "antimiss", "autototem", "blink", "antiaim",
                 "crystalaura", "anchoraura", "automace", "targetstrafe", "autoobsidian",
                 "maceaura", "autoweb", "lungeswap" -> "Combat";
            case "timer", "scaffold", "nojumpdelay", "sprint", "speed", "bhop", "fly", "jetpack",
                 "highjump", "step", "spider", "jesus", "nofall", "autowalk", "glide",
                 "airjump", "safewalk", "sneak", "inventorymove" -> "Movement";
            case "fastplace", "airplace" -> "Player";
            case "targethud", "potionhud", "waypoints", "fpsping", "coords", "cps",
                 "keystrokes", "armorhud", "combo" -> "HUD";
            default -> "Misc";
        };
    }

    // enabled modules are green so you can see what is on
    private Text toggleLabel(Module m) {
        return Text.literal(m.getName()).formatted(m.isEnabled() ? Formatting.GREEN : Formatting.WHITE);
    }

    private Text bindLabel(Module m) {
        return Text.literal(listening == m ? "..." : keyName(m.getKey()))
            .formatted(listening == m ? Formatting.YELLOW : Formatting.WHITE);
    }

    private void refresh() {
        for (Module m : toggles.keySet()) {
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

        // group modules by category, drop empty categories
        Map<String, List<Module>> cats = new LinkedHashMap<>();
        for (String c : ORDER) cats.put(c, new ArrayList<>());
        for (Module m : ModuleManager.all()) {
            cats.computeIfAbsent(category(m), k -> new ArrayList<>()).add(m);
        }
        cats.values().removeIf(List::isEmpty);
        List<String> names = new ArrayList<>(cats.keySet());
        if (tab >= names.size()) tab = 0;

        // category tabs across the top
        int tabH = 18, tabGap = 2;
        int tabsW = Math.min(this.width - 8, 90 * names.size());
        int tabW = (tabsW - (names.size() - 1) * tabGap) / names.size();
        int tabsX = (this.width - tabsW) / 2;
        for (int i = 0; i < names.size(); i++) {
            final int idx = i;
            boolean sel = i == tab;
            Text label = Text.literal(names.get(i))
                .formatted(sel ? Formatting.AQUA : Formatting.WHITE, sel ? Formatting.BOLD : Formatting.RESET);
            this.addDrawableChild(ButtonWidget.builder(label, btn -> {
                tab = idx;
                listening = null;
                this.clearAndInit();
            }).dimensions(tabsX + i * (tabW + tabGap), 6, tabW, tabH).build());
        }

        List<Module> all = cats.get(names.get(tab));
        int n = all.size();

        int rowH = 16, rowGap = 1, colGap = 8, bindGap = 3;
        int bottomH = 18 + 10;               // slider + Done row
        int topPad = 6 + tabH + 6;

        int perCol = Math.max(1, (this.height - topPad - bottomH - 4) / (rowH + rowGap));
        int cols = Math.max(1, (n + perCol - 1) / perCol);
        perCol = (n + cols - 1) / cols;      // balance the columns

        int colW = Math.min(185, (this.width - 8 - (cols - 1) * colGap) / cols);
        int bw = Math.max(30, colW * 3 / 10);
        int tw = colW - bw - bindGap;
        int totalW = cols * colW + (cols - 1) * colGap;
        int startX = (this.width - totalW) / 2;

        for (int i = 0; i < n; i++) {
            Module m = all.get(i);
            int x = startX + (i / perCol) * (colW + colGap);
            int y = topPad + (i % perCol) * (rowH + rowGap);

            ButtonWidget t = ButtonWidget.builder(toggleLabel(m), btn -> {
                m.toggle();
                refresh();
            }).dimensions(x, y, tw, rowH).build();

            ButtonWidget b = ButtonWidget.builder(bindLabel(m), btn -> {
                listening = m;
                this.setFocused(null);
                refresh();
            }).dimensions(x + tw + bindGap, y, bw, rowH).build();

            toggles.put(m, t);
            binds.put(m, b);
            this.addDrawableChild(t);
            this.addDrawableChild(b);
        }

        int by = this.height - 18 - 6;
        int sliderW = Math.min(160, this.width / 3);
        int doneW = Math.min(100, this.width / 4);
        int rowX = (this.width - (sliderW + 8 + doneW)) / 2;
        this.addDrawableChild(new SizeSlider(rowX, by, sliderW, 18,
            currentScale(this.client), maxScale(this.client)));
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Done"),
            btn -> this.client.setScreen(parent))
            .dimensions(rowX + sliderW + 8, by, doneW, 18).build());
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
