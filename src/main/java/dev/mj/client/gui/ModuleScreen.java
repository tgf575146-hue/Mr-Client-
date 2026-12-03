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

    // ট্যাবের ক্রম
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

    // প্রতিটা মডিউল কোন ট্যাবে যাবে
    private static String category(Module m) {
        String n = m.getName().toLowerCase().replace(" ", "");
        if (n.endsWith("esp")) return "Visuals";
        return switch (n) {
            // Combat
            case "killaura", "triggerbot", "autoclicker", "aimassist", "shieldbreaker",
                 "criticals", "macecriticals", "macereach", "hitb
