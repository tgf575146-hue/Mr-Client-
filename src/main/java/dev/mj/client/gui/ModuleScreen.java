package dev.mj.client.gui;

import dev.mj.client.module.Module;
import dev.mj.client.module.ModuleManager;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ClickGUI: dark panel, left category sidebar, search box, 4-column module cards.
 *  LMB card = toggle | RMB or MMB card = bind key | Ctrl+F = search | scroll wheel = scroll
 * Input is polled with GLFW inside render(), so no input-method overrides are needed.
 */
public class ModuleScreen extends Screen {
    private final Screen parent;

    private int tab = 0;
    private Module listening;
    private String search = "";
    private boolean searchFocus;
    private double scroll;
    private boolean firstFrame = true;
    private boolean prevL, prevR, prevM;
    private final boolean[] prevKey = new boolean[349];
    private final boolean[] curKey = new boolean[349];

    // ---- colors ----
    private static final int BG_DIM = 0xA0000000;
    private static final int PANEL = 0xF20A0B0E;
    private static final int PANEL_BORDER = 0xFF1A1D24;
    private static final int CARD = 0xFF0E1014;
    private static final int CARD_BORDER = 0xFF1A1D24;
    private static final int CARD_HOVER = 0xFF343946;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int TXT = 0xFFE5E7EB;
    private static final int GRAY = 0xFF6B7280;
    private static final int DESC = 0xFF7B8190;
    private static final int HINT = 0xFF4B5160;
    private static final int ACCENT = 0xFF3B82F6;
    private static final int TOGGLE_OFF = 0xFF2A2D35;
    private static final int TAB_SEL = 0xFFF2F2F2;
    private static final int TAB_TXT = 0xFF8A8F9C;
    private static final int DARK = 0xFF0A0B0E;

    private static final String[] ORDER = {"Combat", "Movement", "Player", "Visuals", "HUD", "Misc"};

    private static final Map<String, String> DESCS = Map.ofEntries(
        Map.entry("killaura", "Automatically attacks nearby targets."),
        Map.entry("triggerbot", "Attacks when your crosshair is on a target."),
        Map.entry("autoclicker", "Clicks automatically while you hold attack."),
        Map.entry("aimassist", "Helps you aim at nearby targets."),
        Map.entry("shieldbreaker", "Swaps to an axe to break shields."),
        Map.entry("criticals", "Forces or assists critical hits."),
        Map.entry("hitbox", "Expands target hitboxes."),
        Map.entry("antiknockback", "Reduces the knockback you take."),
        Map.entry("blink", "Holds your movement packets, then sends them."),
        Map.entry("autototem", "Keeps a totem in your offhand."),
        Map.entry("macereach", "Extends mace attack reach."),
        Map.entry("macecriticals", "Boosts mace smash attacks."),
        Map.entry("crystalaura", "Look at obsidian: places and detonates crystals."),
        Map.entry("anchoraura", "Look at an anchor: charges and explodes it."),
        Map.entry("airplace", "Places blocks in mid-air where you look."),
        Map.entry("automace", "Swaps to the mace while falling and smashes."),
        Map.entry("maceaura", "Hits nearby players in 360 degrees with a mace."),
        Map.entry("targetstrafe", "Circles around the nearest player."),
        Map.entry("autoobsidian", "Places obsidian bases next to targets."),
        Map.entry("autoweb", "Places cobwebs on targets' feet and head."),
        Map.entry("timer", "Changes the game speed."),
        Map.entry("scaffold", "Places blocks under you while you walk."),
        Map.entry("nojumpdelay", "Removes the delay between jumps."),
        Map.entry("sprint", "Always sprints while moving forward."),
        Map.entry("speed", "Moves faster on the ground."),
        Map.entry("bhop", "Auto-jumps for fast movement."),
        Map.entry("fly", "Lets you fly freely."),
        Map.entry("jetpack", "Hold jump to keep rising."),
        Map.entry("highjump", "Jump much higher."),
        Map.entry("step", "Step up blocks instantly."),
        Map.entry("spider", "Climb walls."),
        Map.entry("jesus", "Walk on water."),
        Map.entry("nofall", "Cancels fall damage."),
        Map.entry("autowalk", "Walks forward automatically."),
        Map.entry("glide", "Slows down your fall."),
        Map.entry("airjump", "Jump again in mid-air."),
        Map.entry("safewalk", "Stops you from walking off edges."),
        Map.entry("sneak", "Keeps you sneaking."),
        Map.entry("inventorymove", "Move while your inventory is open."),
        Map.entry("fastplace", "Removes the block placing delay."),
        Map.entry("fullbright", "See clearly in the dark."),
        Map.entry("zoom", "Zooms your view in."),
        Map.entry("autorespawn", "Respawns automatically after death."),
        Map.entry("autoeat", "Eats food when you get hungry."),
        Map.entry("autotool", "Picks the best tool for the block."),
        Map.entry("autofish", "Reels in and recasts fishing rods."),
        Map.entry("autoarmor", "Equips armor into empty slots."),
        Map.entry("cheststealer", "Quick-moves all items out of chests."),
        Map.entry("nuker", "Breaks blocks around you."),
        Map.entry("spammer", "Sends a chat message on a timer."),
        Map.entry("antiafk", "Moves a little so you are not kicked."),
        Map.entry("esp", "Highlights living entities."),
        Map.entry("playeresp", "Highlights players."),
        Map.entry("itemesp", "Highlights dropped items."),
        Map.entry("targethud", "Shows info about your target."),
        Map.entry("potionhud", "Shows active potion effects."),
        Map.entry("waypoints", "Saved locations."),
        Map.entry("fpsping", "Shows FPS and ping."),
        Map.entry("coords", "Shows your coordinates."),
        Map.entry("cps", "Shows clicks per second."),
        Map.entry("keystrokes", "Shows pressed keys."),
        Map.entry("armorhud", "Shows your armor durability."),
        Map.entry("combo", "Shows your hit combo.")
    );

    public ModuleScreen(Screen parent) {
        super(Text.literal("Mr Client by Mr Boouss"));
        this.parent = parent;
    }

    // ------------------------------------------------------------ helpers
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

    private static String category(Module m) {
        String n = m.getName().toLowerCase().replace(" ", "");
        if (n.endsWith("esp")) return "Visuals";
        return switch (n) {
            case "killaura", "triggerbot", "autoclicker", "aimassist", "shieldbreaker",
                 "criticals", "macecriticals", "macereach", "hitbox", "antiknockback",
                 "antimiss", "autototem", "blink", "antiaim",
                 "crystalaura", "anchoraura", "automace", "targetstrafe", "autoobsidian",
                 "maceaura", "autoweb" -> "Combat";
            case "timer", "scaffold", "nojumpdelay", "sprint", "speed", "bhop", "fly", "jetpack",
                 "highjump", "step", "spider", "jesus", "nofall", "autowalk", "glide",
                 "airjump", "safewalk", "sneak", "inventorymove" -> "Movement";
            case "fastplace", "airplace" -> "Player";
            case "targethud", "potionhud", "waypoints", "fpsping", "coords", "cps",
                 "keystrokes", "armorhud", "combo" -> "HUD";
            default -> "Misc";
        };
    }

    private static String desc(Module m) {
        String d = DESCS.get(m.getName().toLowerCase().replace(" ", ""));
        return d == null ? "" : d;
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** rectangle with 1px cut corners (looks rounded) */
    private static void round(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x + 1, y, x + w - 1, y + h, color);
        c.fill(x, y + 1, x + w, y + h - 1, color);
    }

    private static void roundBorder(DrawContext c, int x, int y, int w, int h, int border, int fill) {
        round(c, x, y, w, h, border);
        round(c, x + 1, y + 1, w - 2, h - 2, fill);
    }

    private boolean edge(int k) {
        return k >= 0 && k < curKey.length && curKey[k] && !prevKey[k];
    }

    // ------------------------------------------------------------ render
    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        long win = this.client.getWindow().getHandle();

        // poll mouse + keys
        boolean l = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        boolean mid = GLFW.glfwGetMouseButton(win, GLFW.GLFW_MOUSE_BUTTON_MIDDLE) == GLFW.GLFW_PRESS;
        for (int k = 32; k < curKey.length; k++) curKey[k] = GLFW.glfwGetKey(win, k) == GLFW.GLFW_PRESS;

        boolean acting = !firstFrame;
        boolean clickL = acting && l && !prevL;
        boolean clickM = acting && ((mid && !prevM) || (r && !prevR)); // MMB or RMB (RMB works on mobile)

        // modules grouped by category
        Map<String, List<Module>> cats = new LinkedHashMap<>();
        for (String c : ORDER) cats.put(c, new ArrayList<>());
        for (Module m : ModuleManager.all()) {
            cats.computeIfAbsent(category(m), k -> new ArrayList<>()).add(m);
        }
        cats.values().removeIf(List::isEmpty);
        List<String> names = new ArrayList<>(cats.keySet());
        if (tab >= names.size()) tab = 0;

        // keyboard: bind capture / search typing
        boolean ctrl = curKey[GLFW.GLFW_KEY_LEFT_CONTROL] || curKey[GLFW.GLFW_KEY_RIGHT_CONTROL];
        if (acting) {
            if (listening != null) {
                for (int k = 32; k < curKey.length; k++) {
                    if (k == GLFW.GLFW_KEY_ESCAPE || !edge(k)) continue;
                    listening.setKey(k == GLFW.GLFW_KEY_BACKSPACE ? -1 : k);
                    listening = null;
                    break;
                }
            } else {
                if (ctrl && edge(GLFW.GLFW_KEY_F)) searchFocus = true;
                else if (searchFocus && !ctrl) {
                    for (int k = GLFW.GLFW_KEY_A; k <= GLFW.GLFW_KEY_Z; k++)
                        if (edge(k) && search.length() < 24) search += (char) (k + 32);
                    for (int k = GLFW.GLFW_KEY_0; k <= GLFW.GLFW_KEY_9; k++)
                        if (edge(k) && search.length() < 24) search += (char) k;
                    if (edge(GLFW.GLFW_KEY_SPACE) && search.length() < 24) search += ' ';
                    if (edge(GLFW.GLFW_KEY_BACKSPACE) && !search.isEmpty())
                        search = search.substring(0, search.length() - 1);
                    if (edge(GLFW.GLFW_KEY_ENTER)) searchFocus = false;
                }
            }
        }

        // ---- layout ----
        int pw = Math.min(this.width - 16, 780), ph = Math.min(this.height - 16, 470);
        int px = (this.width - pw) / 2, py = (this.height - ph) / 2;
        int sbW = 34;
        int cx0 = px + sbW + 12, cx1 = px + pw - 12;
        int top = py + 38, bottom = py + ph - 18;

        ctx.fill(0, 0, this.width, this.height, BG_DIM);
        roundBorder(ctx, px, py, pw, ph, PANEL_BORDER, PANEL);
        ctx.fill(px + sbW, py + 1, px + sbW + 1, py + ph - 1, PANEL_BORDER);

        // ---- sidebar ----
        for (int i = 0; i < names.size(); i++) {
            int bx = px + 5, by = py + 10 + i * 28, bs = 24;
            boolean sel = i == tab && search.isEmpty();
            boolean hov = in(mx, my, bx, by, bs, bs);
            if (sel) round(ctx, bx, by, bs, bs, TAB_SEL);
            else if (hov) round(ctx, bx, by, bs, bs, 0xFF1A1D24);
            String ini = names.get(i).substring(0, Math.min(2, names.get(i).length()));
            int tw = this.textRenderer.getWidth(ini);
            ctx.drawText(this.textRenderer, ini, bx + (bs - tw) / 2, by + 8, sel ? DARK : TAB_TXT, false);
            if (clickL && hov) { tab = i; scroll = 0; search = ""; searchFocus = false; }
        }

        // ---- which modules to show ----
        List<Module> list = new ArrayList<>();
        String title;
        if (!search.isEmpty()) {
            for (Module m : ModuleManager.all())
                if (m.getName().toLowerCase().contains(search.toLowerCase())) list.add(m);
            title = "Search";
        } else {
            list = cats.get(names.get(tab));
            title = names.get(tab);
        }
        int enabled = 0;
        for (Module m : list) if (m.isEnabled()) enabled++;

        // ---- header ----
        ctx.drawText(this.textRenderer, title, cx0, py + 12, WHITE, false);
        int tw = this.textRenderer.getWidth(title);
        ctx.drawText(this.textRenderer, list.size() + " modules \u00B7 " + enabled + " enabled",
            cx0 + tw + 6, py + 13, GRAY, false);

        int sw = 120, sx = cx1 - sw, sy = py + 8, sh = 16;
        boolean sHov = in(mx, my, sx, sy, sw, sh);
        roundBorder(ctx, sx, sy, sw, sh, searchFocus ? ACCENT : CARD_BORDER, CARD);
        String stxt = search.isEmpty() && !searchFocus ? "Search modules" : search + (searchFocus ? "_" : "");
        ctx.drawText(this.textRenderer, stxt, sx + 6, sy + 4, search.isEmpty() ? GRAY : TXT, false);
        if (clickL) searchFocus = sHov;

        // ---- cards ----
        int gap = 5, cardH = 42;
        int cw = cx1 - cx0;
        int cols = Math.max(1, Math.min(4, (cw + gap) / (130 + gap)));
        int cardW = (cw - (cols - 1) * gap) / cols;
        int rows = (list.size() + cols - 1) / cols;
        int contentH = rows * (cardH + gap);
        double maxScroll = Math.max(0, contentH - (bottom - top));
        if (scroll > maxScroll) scroll = maxScroll;
        if (scroll < 0) scroll = 0;

        ctx.enableScissor(cx0, top, cx1, bottom);
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int x = cx0 + (i % cols) * (cardW + gap);
            int y = top + (i / cols) * (cardH + gap) - (int) scroll;
            if (y + cardH < top || y > bottom) continue;

            boolean hov = in(mx, my, x, y, cardW, cardH) && my >= top && my < bottom;
            roundBorder(ctx, x, y, cardW, cardH, hov ? CARD_HOVER : CARD_BORDER, CARD);

            ctx.drawText(this.textRenderer, m.getName(), x + 8, y + 7, TXT, false);

            // toggle pill
            int tx = x + cardW - 8 - 20, ty = y + 7;
            boolean on = m.isEnabled();
            round(ctx, tx, ty, 20, 10, on ? ACCENT : TOGGLE_OFF);
            round(ctx, on ? tx + 11 : tx + 2, ty + 2, 7, 6, on ? WHITE : TAB_TXT);

            // bind label
            String bind = listening == m ? "..." : (m.getKey() >= 0 ? "[" + keyName(m.getKey()) + "]" : "");
            if (!bind.isEmpty()) {
                int bw = this.textRenderer.getWidth(bind);
                ctx.drawText(this.textRenderer, bind, tx - bw - 5, y + 8, listening == m ? WHITE : GRAY, false);
            }

            // description (max 2 lines)
            String d = desc(m);
            if (!d.isEmpty()) {
                List<OrderedText> lines = this.textRenderer.wrapLines(Text.literal(d), cardW - 16);
                for (int ln = 0; ln < Math.min(2, lines.size()); ln++) {
                    ctx.drawText(this.textRenderer, lines.get(ln), x + 8, y + 21 + ln * 10, DESC, false);
                }
            }

            if (hov && clickL) { m.toggle(); }
            if (hov && clickM) { listening = m; searchFocus = false; }
        }
        ctx.disableScissor();

        // ---- footer ----
        ctx.drawText(this.textRenderer,
            "LMB - toggle  \u00B7  RMB/MMB - bind key (Backspace clears)  \u00B7  Ctrl+F - search  \u00B7  Esc - close",
            cx0, py + ph - 13, HINT, false);

        // end of frame
        prevL = l; prevR = r; prevM = mid;
        System.arraycopy(curKey, 0, prevKey, 0, curKey.length);
        firstFrame = false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scroll -= verticalAmount * 20;
        return true;
    }

    @Override
    public void close() {
        this.client.setScreen(parent);
    }

    @Override
    public void removed() {
        ModuleManager.save();
    }
        }
        
