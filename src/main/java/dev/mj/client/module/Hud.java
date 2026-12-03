package dev.mj.client.module;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;

public final class Hud {
    private Hud() {}

    // ---------- সব HUD মডিউলের বেস ----------
    public abstract static class HudModule extends Module {
        protected HudModule(String name) {
            super(name);
            HudRenderCallback.EVENT.register(this::onRender);
        }

        private void onRender(DrawContext ctx, Object tickCounter) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (!isEnabled() || mc.player == null || mc.world == null || mc.options.hudHidden) return;
            Clicks.update(mc);
            draw(ctx, mc);
        }

        protected abstract void draw(DrawContext ctx, MinecraftClient mc);

        @Override
        public void onTick(MinecraftClient mc) {}
    }

    // ---------- ক্লিক গোনার হেল্পার (CPS আর Keystrokes দুটোই ব্যবহার করে) ----------
    static final class Clicks {
        static final Deque<Long> left = new ArrayDeque<>();
        static final Deque<Long> right = new ArrayDeque<>();
        static boolean ld, rd;

        static void update(MinecraftClient mc) {
            long now = System.currentTimeMillis();
            if (mc.currentScreen == null) {
                long w = mc.getWindow().getHandle();
                boolean l = GLFW.glfwGetMouseButton(w, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
                boolean r = GLFW.glfwGetMouseButton(w, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
                if (l && !ld) left.addLast(now);
                if (r && !rd) right.addLast(now);
                ld = l;
                rd = r;
            }
            while (!left.isEmpty() && now - left.peekFirst() > 1000) left.pollFirst();
            while (!right.isEmpty() && now - right.peekFirst() > 1000) right.pollFirst();
        }
    }

    // ---------- FPS + Ping ----------
    public static class FpsPing extends HudModule {
        public FpsPing() { super("FpsPing"); }

        @Override
        protected void draw(DrawContext ctx, MinecraftClient mc) {
            int ping = 0;
            var nh = mc.getNetworkHandler();
            if (nh != null) {
                var e = nh.getPlayerListEntry(mc.player.getUuid());
                if (e != null) ping = e.getLatency();
            }
            int fps = mc.getCurrentFps();
            int fc = fps >= 100 ? 0xFF55FF55 : fps >= 50 ? 0xFFFFFF55 : 0xFFFF5555;
            ctx.drawTextWithShadow(mc.textRenderer, "FPS " + fps, 6, 6, fc);
            int pc = ping <= 80 ? 0xFF55FF55 : ping <= 150 ? 0xFFFFFF55 : 0xFFFF5555;
            ctx.drawTextWithShadow(mc.textRenderer, "Ping " + ping + "ms",
                    6 + mc.textRenderer.getWidth("FPS " + fps) + 10, 6, pc);
        }
    }

    // ---------- Coordinates + দিক ----------
    public static class Coords extends HudModule {
        public Coords() { super("Coords"); }

        @Override
        protected void draw(DrawContext ctx, MinecraftClient mc) {
            var p = mc.player;
            String dir = p.getHorizontalFacing().name();
            dir = dir.charAt(0) + dir.substring(1).toLowerCase();
            String t = "XYZ: " + (int) Math.floor(p.getX()) + " " + (int) Math.floor(p.getY())
                    + " " + (int) Math.floor(p.getZ()) + "  [" + dir + "]";
            ctx.drawTextWithShadow(mc.textRenderer, t, 6, 18, 0xFFFFFFFF);
        }
    }

    // ---------- CPS ----------
    public static class Cps extends HudModule {
        public Cps() { super("CPS"); }

        @Override
        protected void draw(DrawContext ctx, MinecraftClient mc) {
            String t = "CPS: " + Clicks.left.size() + " | " + Clicks.right.size();
            ctx.drawTextWithShadow(mc.textRenderer, t, 6, 30, 0xFF55FFFF);
        }
    }

    // ---------- Keystrokes (WASD + Space + মাউস) ----------
    public static class Keystrokes extends HudModule {
        public Keystrokes() { super("Keystrokes"); }

        private void box(DrawContext ctx, MinecraftClient mc, int x, int y, int w, int h, String label, boolean down) {
            ctx.fill(x, y, x + w, y + h, down ? 0xAAFFFFFF : 0x88000000);
            int tc = down ? 0xFF000000 : 0xFFFFFFFF;
            ctx.drawText(mc.textRenderer, label,
                    x + w / 2 - mc.textRenderer.getWidth(label) / 2, y + h / 2 - 4, tc, false);
        }

        @Override
        protected void draw(DrawContext ctx, MinecraftClient mc) {
            var o = mc.options;
            int s = 22, g = 2;
            int x0 = ctx.getScaledWindowWidth() - 3 * s - 2 * g - 8;
            int y0 = ctx.getScaledWindowHeight() - 4 * s - 3 * g - 40;

            box(ctx, mc, x0 + s + g, y0, s, s, "W", o.forwardKey.isPressed());
            box(ctx, mc, x0, y0 + s + g, s, s, "A", o.leftKey.isPressed());
            box(ctx, mc, x0 + s + g, y0 + s + g, s, s, "S", o.backKey.isPressed());
            box(ctx, mc, x0 + 2 * (s + g), y0 + s + g, s, s, "D", o.rightKey.isPressed());

            int w2 = (3 * s + 2 * g - g) / 2;
            box(ctx, mc, x0, y0 + 2 * (s + g), w2, s, "LMB " + Clicks.left.size(), Clicks.ld);
            box(ctx, mc, x0 + w2 + g, y0 + 2 * (s + g), w2, s, "RMB " + Clicks.right.size(), Clicks.rd);
            box(ctx, mc, x0, y0 + 3 * (s + g), 3 * s + 2 * g, 12, "SPACE", o.jumpKey.isPressed());
        }
    }

    // ---------- Armor HUD ----------
    public static class ArmorHud extends HudModule {
        public ArmorHud() { super("ArmorHUD"); }

        @Override
        protected void draw(DrawContext ctx, MinecraftClient mc) {
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            int x = 6;
            int y = ctx.getScaledWindowHeight() - 100;
            for (EquipmentSlot slot : slots) {
                ItemStack st = mc.player.getEquippedStack(slot);
                if (st.isEmpty()) { y += 18; continue; }
                ctx.drawItem(st, x, y);
                if (st.getMaxDamage() > 0) {
                    int left = st.getMaxDamage() - st.getDamage();
                    int pct = Math.round(left * 100f / st.getMaxDamage());
                    int c = pct > 50 ? 0xFF55FF55 : pct > 20 ? 0xFFFFFF55 : 0xFFFF5555;
                    ctx.drawTextWithShadow(mc.textRenderer, pct + "%", x + 20, y + 4, c);
                }
                y += 18;
            }
        }
    }

    // ---------- Combo Counter ----------
    public static class Combo extends HudModule {
        private int combo, lastHurt, idle;
        private boolean down;

        public Combo() { super("Combo"); }

        @Override
        public void onTick(MinecraftClient mc) {
            var p = mc.player;
            if (p == null) return;

            boolean atk = mc.options.attackKey.isPressed();
            if (atk && !down && mc.currentScreen == null
                    && mc.crosshairTarget instanceof EntityHitResult r
                    && r.getEntity() instanceof net.minecraft.entity.LivingEntity le && le.isAlive()) {
                combo++;
                idle = 0;
            }
            down = atk;

            // নিজে মার খেলে কম্বো শেষ
            if (p.hurtTime > 0 && lastHurt == 0) combo = 0;
            lastHurt = p.hurtTime;

            // ৩ সেকেন্ড কিছু না মারলে কম্বো শেষ
            if (combo > 0 && ++idle > 60) combo = 0;
        }

        @Override
        protected void draw(DrawContext ctx, MinecraftClient mc) {
            if (combo <= 0) return;
            String t = "Combo: " + combo;
            ctx.drawTextWithShadow(mc.textRenderer, t,
                    ctx.getScaledWindowWidth() / 2 - mc.textRenderer.getWidth(t) / 2,
                    ctx.getScaledWindowHeight() / 2 + 20, 0xFFFFAA00);
        }
    }

    // ---------- Potion Effects HUD ----------
    public static class PotionHud extends HudModule {
        public PotionHud() { super("PotionHUD"); }

        @Override
        protected void draw(DrawContext ctx, MinecraftClient mc) {
            int x = 6, y = 44;
            for (StatusEffectInstance e : mc.player.getStatusEffects()) {
                var type = e.getEffectType().value();
                String name = type.getName().getString();
                int lvl = e.getAmplifier() + 1;
                String time = e.isInfinite() ? "∞" : fmt(e.getDuration());
                String text = name + (lvl > 1 ? " " + lvl : "") + "  " + time;
                int color = 0xFF000000 | type.getColor();
                if (!e.isInfinite() && e.getDuration() < 200) color = 0xFFFF5555;
                ctx.drawTextWithShadow(mc.textRenderer, text, x, y, color);
                y += 11;
            }
        }

        private static String fmt(int ticks) {
            int s = ticks / 20;
            return (s / 60) + ":" + String.format("%02d", s % 60);
        }
    }

    // ---------- Waypoints ----------
    public static class Waypoints extends HudModule {
        private static final int KEY_ADD = GLFW.GLFW_KEY_B;
        private static final int KEY_REMOVE = GLFW.GLFW_KEY_V;
        private static final int MAX_SHOWN = 6;

        private static class Point {
            String name, dim; double x, y, z;
            Point(String n, String d, double x, double y, double z) {
                this.name = n; this.dim = d; this.x = x; this.y = y; this.z = z;
            }
        }

        private final List<Point> points = new ArrayList<>();
        private boolean addDown, removeDown, deathLogged;
        private int counter = 1;

        public Waypoints() { super("Waypoints"); }

        private static String dimOf(MinecraftClient mc) {
            return mc.world.getRegistryKey().getValue().toString();
        }

        @Override
        public void onTick(MinecraftClient mc) {
            var p = mc.player;
            if (p == null || mc.world == null) return;

            if (p.getHealth() <= 0f) {
                if (!deathLogged) {
                    points.add(new Point("Death", dimOf(mc), p.getX(), p.getY(), p.getZ()));
                    deathLogged = true;
                }
            } else deathLogged = false;

            if (mc.currentScreen != null) return;
            long window = mc.getWindow().getHandle();

            boolean add = GLFW.glfwGetKey(window, KEY_ADD) == GLFW.GLFW_PRESS;
            if (add && !addDown) {
                points.add(new Point("WP" + counter++, dimOf(mc), p.getX(), p.getY(), p.getZ()));
            }
            addDown = add;

            boolean rem = GLFW.glfwGetKey(window, KEY_REMOVE) == GLFW.GLFW_PRESS;
            if (rem && !removeDown) {
                String dim = dimOf(mc);
                points.stream().filter(w -> w.dim.equals(dim))
                        .min(Comparator.comparingDouble(w -> dist(p.getPos(), w)))
                        .ifPresent(points::remove);
            }
            removeDown = rem;
        }

        private static double dist(Vec3d a, Point w) {
            double dx = w.x - a.x, dy = w.y - a.y, dz = w.z - a.z;
            return Math.sqrt(dx * dx + dy * dy + dz * dz);
        }

        private static String arrow(MinecraftClient mc, Point w) {
            var p = mc.player;
            double yaw = Math.toDegrees(Math.atan2(w.z - p.getZ(), w.x - p.getX())) - 90.0;
            double rel = MathHelper.wrapDegrees(yaw - p.getYaw());
            if (rel > -22.5 && rel <= 22.5) return "↑";
            if (rel > 22.5 && rel <= 67.5) return "↗";
            if (rel > 67.5 && rel <= 112.5) return "→";
            if (rel > 112.5 && rel <= 157.5) return "↘";
            if (rel > -67.5 && rel <= -22.5) return "↖";
            if (rel > -112.5 && rel <= -67.5) return "←";
            if (rel > -157.5 && rel <= -112.5) return "↙";
            return "↓";
        }

        @Override
        protected void draw(DrawContext ctx, MinecraftClient mc) {
            String dim = dimOf(mc);
            Vec3d pos = mc.player.getPos();
            List<Point> shown = points.stream()
                    .filter(w -> w.dim.equals(dim))
                    .sorted(Comparator.comparingDouble(w -> dist(pos, w)))
                    .limit(MAX_SHOWN).toList();

            int right = ctx.getScaledWindowWidth() - 6;
            int y = 6;
            for (Point w : shown) {
                String text = w.name + "  " + arrow(mc, w) + "  " + (int) dist(pos, w) + "m  ("
                        + (int) w.x + ", " + (int) w.y + ", " + (int) w.z + ")";
                int width = mc.textRenderer.getWidth(text);
                int color = w.name.equals("Death") ? 0xFFFF5555 : 0xFF55FFFF;
                ctx.drawTextWithShadow(mc.textRenderer, text, right - width, y, color);
                y += 11;
            }
        }
    }
                         }
