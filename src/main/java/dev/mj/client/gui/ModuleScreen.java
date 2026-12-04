package dev.mj.client.gui;

import dev.mj.client.module.Module;
import dev.mj.client.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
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

public class ModuleScreen extends Screen {
    private final Screen parent;
    private Module listening;
    private int pendingScale;
    private int tab = 0;

    private final Map<Module, ButtonWidget> toggles = new HashMap<>();
    private final Map<Module, ButtonWidget> binds = new HashMap<>();

    private int panelX, panelY, panelW, panelH;

    private static final int COL_PANEL = 0xEE0B0F1A;
    private static final int COL_BORDER = 0xFF2D7BFF;
    private static final int COL_HEADER = 0xFF111A2E;
    private static final int COL_TITLE = 0xFF55AAFF;

    private static final String[] ORDER = {"Combat", "Movement", "Player", "Visuals", "HUD", "Misc"};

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
                 "crystalaura", "anchoraura", "automace", "targetstrafe", "autoobsidian", "maceaura", "autoweb" -> "Combat";
            case "timer", "scaffold", "nojumpdelay", "sprint", "speed", "bhop", "fly", "jetpack",
                 "highjump", "step", "spider", "jesus", "nofall", "autowalk", "glide",
                 "airjump", "safewalk", "sneak", "inventorymove" -> "Movement";
            case "fastplace", "airplace" -> "Player";
            case "targethud", "potionhud", "waypoints", "fpsping", "coords", "cps",
                 "keystrokes", "armorhud", "combo" -> "HUD";
            default -> "Misc";
        };
    }

    private Text toggleLabel(Module m) {
        boolean on = m.isEnabled();
        return Text.literal((on ? "\u25CF " : "\u25CB ") + m.getName())
            .formatted(on ? Formatting.GREEN : Formatting.GRAY);
    }

    private Text bindLabel(Module m) {
        return Text.literal(listening == m ? "..." : "[" + keyName(m.getKey()) + "]")
            .formatted(listening == m ? Formatting.YELLOW : Formatting.AQUA);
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

        Map<String, List<Module>> cats = new LinkedHashMap<>();
        for (String c : ORDER) cats.put(c, new ArrayList<>());
        for (Module m : ModuleManager.all()) {
            cats.computeIfAbsent(category(m), k -> new ArrayList<>()).add(m);
        }
        cats.values().removeIf(List::isEmpty);

        List<String> names = new ArrayList<>(cats.keySet());
        if (tab >= names.size()) tab = 0;

        int maxCount = 1;
        for (List<Module> l : cats.values()) maxCount = Math.max(maxCount, l.size());

        int rowH = 16, rowGap = 1, pad = 10, colGap = 6;
        int overhead = 22 + 20 + 6 + 8 + 18 + 8;

        int perCol = Math.max(1, (this.height - 8 - overhead) / (rowH + rowGap));
        int cols = Math.max(1, (maxCount + perCol - 1) / perCol);
        int rowsUsed = Math.min(maxCount, perCol);

        panelW = Math.min(this.width - 8, Math.max(320, cols * 150 + (cols - 1) * colGap + pad * 2));
        panelH = overhead + rowsUsed * (rowH + rowGap);
        panelX = this.width / 2 - panelW / 2;
        panelY = Math.max(4, (this.height - panelH) / 2);

        int tabY = panelY + 22;
        int tabW = (panelW - pad * 2 - (names.size() - 1) * 2) / names.size();
        for (int i = 0; i < names.size(); i++) {
            final int idx = i;
            boolean sel = i == tab;
            Text label = Text.literal(names.get(i))
                .formatted(sel ? Formatting.AQUA : Formatting.WHITE, sel ? Formatting.BOLD : Formatting.RESET);
            this.addDrawableChild(ButtonWidget.builder(label, btn -> {
                tab = idx;
                listening = null;
                this.clearAndInit();
            }).dimensions(panelX + pad + i * (tabW + 2), tabY, tabW, 18).build());
        }

        int colW = (panelW - pad * 2 - (cols - 1) * colGap) / cols;
        int bw = 44, inner = 3;
        int tw = colW - bw - inner;
        int top = tabY + 18 + 6;
        List<Module> list = cats.get(names.get(tab));
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int x = panelX + pad + (i / perCol) * (colW + colGap);
            int y = top + (i % perCol) * (rowH + rowGap);
            ButtonWidget t = ButtonWidget.builder(toggleLabel(m), btn -> {
                m.toggle();
                refresh();
            }).dimensions(x, y, tw, rowH).build();
            ButtonWidget b = ButtonWidget.builder(bindLabel(m), btn -> {
                listening = m;
                this.setFocused(null);
                refresh();
            }).dimensions(x + tw + inner, y, bw, rowH).build();
            toggles.put(m, t);
            binds.put(m, b);
            this.addDrawableChild(t);
            this.addDrawableChild(b);
        }

        int by = panelY + panelH - 18 - 8;
        this.addDrawableChild(new SizeSlider(panelX + pad, by, 140, 18,
            currentScale(this.client), maxScale(this.client)));
        this.addDrawableChild(ButtonWidget.builder(Text.literal("Done"),
            btn -> this.client.setScreen(parent))
            .dimensions(panelX + panelW - pad - 80, by, 80, 18).build());
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.renderBackground(ctx, mouseX, mouseY, delta);
        ctx.fill(panelX - 1, panelY - 1, panelX + panelW + 1, panelY + panelH + 1, COL_BORDER);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + panelH, COL_PANEL);
        ctx.fill(panelX, panelY, panelX + panelW, panelY + 18, COL_HEADER);
        ctx.fill(panelX, panelY + 18, panelX + panelW, panelY + 19, COL_BORDER);
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, panelY + 5, COL_TITLE);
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
