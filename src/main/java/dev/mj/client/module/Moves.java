package dev.mj.client.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

/** Lightweight movement modules. Everything is plain tick logic, no per-tick heavy work. */
public final class Moves {
    private Moves() {}

    public static double SPEED = 0.30;      // Speed / Bhop horizontal speed
    public static double FLY_SPEED = 0.60;  // Fly speed
    public static double FLY_VERT = 0.50;   // Fly up/down speed
    public static double STEP_HEIGHT = 2.0; // Step height in blocks

    private static boolean ready(MinecraftClient mc) {
        return mc.player != null && mc.world != null;
    }

    private static boolean moving(MinecraftClient mc) {
        var o = mc.options;
        return o.forwardKey.isPressed() || o.backKey.isPressed()
            || o.leftKey.isPressed() || o.rightKey.isPressed();
    }

    /** Horizontal direction from WASD + yaw, scaled by speed. Returns {x, z}. */
    private static double[] dir(MinecraftClient mc, double speed) {
        var o = mc.options;
        double f = (o.forwardKey.isPressed() ? 1 : 0) - (o.backKey.isPressed() ? 1 : 0);
        double s = (o.leftKey.isPressed() ? 1 : 0) - (o.rightKey.isPressed() ? 1 : 0);
        if (f == 0 && s == 0) return new double[]{0, 0};
        double len = Math.sqrt(f * f + s * s);
        f /= len; s /= len;
        double yaw = Math.toRadians(mc.player.getYaw());
        double sin = Math.sin(yaw), cos = Math.cos(yaw);
        return new double[]{(-sin * f + cos * s) * speed, (cos * f + sin * s) * speed};
    }

    // ---------------- Sprint ----------------
    public static class Sprint extends Module {
        public Sprint() { super("Sprint"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            ClientPlayerEntity pl = mc.player;
            if (mc.options.forwardKey.isPressed() && !pl.isSneaking()
                    && pl.getHungerManager().getFoodLevel() > 6) {
                pl.setSprinting(true);
            }
        }
    }

    // ---------------- Speed ----------------
    public static class Speed extends Module {
        public Speed() { super("Speed"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc) || !moving(mc)) return;
            double[] d = dir(mc, SPEED);
            Vec3d v = mc.player.getVelocity();
            mc.player.setVelocity(d[0], v.y, d[1]);
        }
    }

    // ---------------- Bhop ----------------
    public static class Bhop extends Module {
        public Bhop() { super("Bhop"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc) || !moving(mc)) return;
            ClientPlayerEntity pl = mc.player;
            if (pl.isOnGround()) pl.jump();
            double[] d = dir(mc, SPEED);
            Vec3d v = pl.getVelocity();
            pl.setVelocity(d[0], v.y, d[1]);
        }
    }

    // ---------------- Fly ----------------
    public static class Fly extends Module {
        public Fly() { super("Fly"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            double vy = mc.options.jumpKey.isPressed() ? FLY_VERT
                      : mc.options.sneakKey.isPressed() ? -FLY_VERT : 0;
            double[] d = dir(mc, FLY_SPEED);
            mc.player.setVelocity(d[0], vy, d[1]);
        }
    }

    // ---------------- Jetpack ----------------
    public static class Jetpack extends Module {
        public Jetpack() { super("Jetpack"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc) || !mc.options.jumpKey.isPressed()) return;
            Vec3d v = mc.player.getVelocity();
            mc.player.setVelocity(v.x, 0.42, v.z);
        }
    }

    // ---------------- HighJump ----------------
    public static class HighJump extends Module {
        public HighJump() { super("HighJump"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            if (mc.player.isOnGround() && mc.options.jumpKey.isPressed()) {
                Vec3d v = mc.player.getVelocity();
                mc.player.setVelocity(v.x, 0.9, v.z);
            }
        }
    }

    // ---------------- Step ----------------
    public static class Step extends Module {
        public Step() { super("Step"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            var a = mc.player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
            if (a != null && a.getBaseValue() != STEP_HEIGHT) a.setBaseValue(STEP_HEIGHT);
        }
        @Override
        protected void onDisable() {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null) return;
            var a = mc.player.getAttributeInstance(EntityAttributes.STEP_HEIGHT);
            if (a != null) a.setBaseValue(0.6);
        }
    }

    // ---------------- Spider ----------------
    public static class Spider extends Module {
        public Spider() { super("Spider"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            if (mc.player.horizontalCollision) {
                Vec3d v = mc.player.getVelocity();
                mc.player.setVelocity(v.x, 0.2, v.z);
            }
        }
    }

    // ---------------- Jesus ----------------
    public static class Jesus extends Module {
        public Jesus() { super("Jesus"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            ClientPlayerEntity pl = mc.player;
            if (pl.isTouchingWater() && !pl.isSneaking()) {
                Vec3d v = pl.getVelocity();
                pl.setVelocity(v.x, 0.1, v.z);
            }
        }
    }

    // ---------------- NoFall ----------------
    public static class NoFall extends Module {
        private double startY = Double.NaN;
        public NoFall() { super("NoFall"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            ClientPlayerEntity pl = mc.player;
            if (pl.isOnGround() || pl.isTouchingWater() || pl.isClimbing()) { startY = Double.NaN; return; }
            if (Double.isNaN(startY) || pl.getY() > startY) startY = pl.getY();
            if (startY - pl.getY() > 2.5 && pl.networkHandler != null) {
                pl.networkHandler.sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(true, pl.horizontalCollision));
            }
        }
    }

    // ---------------- AutoWalk ----------------
    public static class AutoWalk extends Module {
        public AutoWalk() { super("AutoWalk"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (ready(mc) && mc.currentScreen == null) mc.options.forwardKey.setPressed(true);
        }
        @Override
        protected void onDisable() {
            MinecraftClient.getInstance().options.forwardKey.setPressed(false);
        }
    }

    // ---------------- Glide ----------------
    public static class Glide extends Module {
        public Glide() { super("Glide"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            Vec3d v = mc.player.getVelocity();
            if (!mc.player.isOnGround() && v.y < -0.1) mc.player.setVelocity(v.x, -0.1, v.z);
        }
    }

    // ---------------- AirJump ----------------
    public static class AirJump extends Module {
        private boolean prev;
        public AirJump() { super("AirJump"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            boolean down = mc.options.jumpKey.isPressed();
            if (down && !prev && !mc.player.isOnGround()) mc.player.jump();
            prev = down;
        }
    }

    // ---------------- SafeWalk ----------------
    public static class SafeWalk extends Module {
        public SafeWalk() { super("SafeWalk"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            ClientPlayerEntity pl = mc.player;
            if (!pl.isOnGround() || pl.isSneaking() || mc.options.jumpKey.isPressed()) return;
            Vec3d v = pl.getVelocity();
            Box b = pl.getBoundingBox().offset(v.x * 3, -0.6, v.z * 3);
            if (mc.world.isSpaceEmpty(pl, b)) pl.setVelocity(0, v.y, 0);
        }
    }

    // ---------------- Sneak ----------------
    public static class Sneak extends Module {
        public Sneak() { super("Sneak"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (ready(mc) && mc.currentScreen == null) mc.options.sneakKey.setPressed(true);
        }
        @Override
        protected void onDisable() {
            MinecraftClient.getInstance().options.sneakKey.setPressed(false);
        }
    }

    // ---------------- InventoryMove ----------------
    public static class InventoryMove extends Module {
        public InventoryMove() { super("InventoryMove"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            Screen s = mc.currentScreen;
            if (!(s instanceof HandledScreen)) return;
            long w = mc.getWindow().getHandle();
            var o = mc.options;
            sync(w, o.forwardKey); sync(w, o.backKey);
            sync(w, o.leftKey); sync(w, o.rightKey);
            sync(w, o.jumpKey); sync(w, o.sprintKey);
        }
        private static void sync(long w, KeyBinding k) {
            int code = InputUtil.fromTranslationKey(k.getBoundKeyTranslationKey()).getCode();
            k.setPressed(GLFW.glfwGetKey(w, code) == GLFW.GLFW_PRESS);
        }
    }
}
