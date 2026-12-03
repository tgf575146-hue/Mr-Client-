package dev.mj.client.module;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Hud {
    private Hud() {}

    // ---------------- Potion Effects HUD ----------------
    public static class PotionHud extends Module {
        public PotionHud() {
            super("PotionHUD");
            HudRenderCallback.EVENT.register(this::render);
        }

        @Override
        public void onTick(MinecraftClient mc) {}

        private void render(DrawContext ctx, Object tickCounter) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (!isEnabled() || mc.player == null || mc.options.hudHidden) return;

            int x = 6, y = 40;
            for (StatusEffectInstance e : mc.player.getStatusEffects()) {
                var type = e.getEffectType().value();
                String name = type.getName().getString();
                int lvl = e.getAmplifier() + 1;
                String time = e.isInfinite() ? "∞" : fmt(e.getDuration());
                String text = name + (lvl > 1 ? " " + lvl : "") + "  " + time;

                int color = 0xFF000000 | type.getColor();
                // সময় কমে গেলে (১০ সেকেন্ডের নিচে) লালচে সতর্কতা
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

    // ---------------- Waypoints ----------------
    public static class Waypoints extends Module {
        private static final int KEY_ADD = GLFW.GLFW_KEY_B;     // B = বর্তমান জায়গায় waypoint
        private static final int KEY_REMOVE = GLFW.GLFW_KEY_V;  // V = সবচেয়ে কাছেরটা মুছবে
        private static final int MAX_SHOWN = 6;

        private static class Point {
            String name; String dim; double x, y, z;
            Point(String n, String d, double x, double y, double z) {
                this.name = n; this.dim = d; this.x = x; this.y = y; this.z = z;
            }
        }

        private final List<Point> points = new ArrayList<>();
        private boolean addDown, removeDown, deathLogged;
        private int counter = 1;

        public Waypoints() {
            super("Waypoints");
            HudRenderCallback.EVENT.register(this::render);
        }

        private static String dimOf(MinecraftClient mc) {
            return mc.world.getRegistryKey().getValue().toString();
        }

        @Override
        public void onTick(MinecraftClient mc) {
            var p = mc.player;
            if (p == null || mc.world == null) return;

            // মরলে মৃত্যুর জায়গা অটো সেভ
            if (p.getHealth() <= 0f) {
                if (!deathLogged) {
                    points.add(new Point("Death", dimOf(mc), p.getX(), p.getY(), p.getZ()));
                    deathLogged = true;
                }
            } else {
                deathLogged = false;
            }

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

        // তীর: waypoint তোমার সামনে/পিছনে/ডানে/বামে কোথায়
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

        private void render(DrawContext ctx, Object tickCounter) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (!isEnabled() || mc.player == null || mc.world == null || mc.options.hudHidden) return;

            String dim = dimOf(mc);
            Vec3d pos = mc.player.getPos();
            List<Point> shown = points.stream()
                    .filter(w -> w.dim.equals(dim))
                    .sorted(Comparator.comparingDouble(w -> dist(pos, w)))
                    .limit(MAX_SHOWN).toList();

            int right = ctx.getScaledWindowWidth() - 6;
            int y = 40;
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
