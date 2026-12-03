package dev.mj.client.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class Assist {
    private Assist() {}

    public static class AimAssist extends Module {
        private static final double RANGE = 3.0;
        private static final float FOV = 100f;
        private static final float SPEED_YAW = 0.45f;
        private static final float SPEED_PITCH = 0.35f;
        private static final float MAX_STEP = 14f;
        private static final boolean ONLY_WHEN_ATTACKING = false;

        private static final float MANUAL_THRESHOLD = 1.5f;
        private static final int PAUSE_TICKS = 12;

        private float lastYaw, lastPitch;
        private boolean hasLast = false;
        private int pause = 0;

        public AimAssist() { super("AimAssist"); }

        @Override
        protected void onDisable() { hasLast = false; pause = 0; }

        @Override
        public void onTick(MinecraftClient mc) {
            var p = mc.player;
            if (p == null || mc.world == null || mc.currentScreen != null) return;

            if (hasLast) {
                float manualYaw = Math.abs(MathHelper.wrapDegrees(p.getYaw() - lastYaw));
                float manualPitch = Math.abs(p.getPitch() - lastPitch);
                if (manualYaw > MANUAL_THRESHOLD || manualPitch > MANUAL_THRESHOLD) {
                    pause = PAUSE_TICKS;
                }
            }
            if (pause > 0) {
                pause--;
                lastYaw = p.getYaw();
                lastPitch = p.getPitch();
                hasLast = true;
                return;
            }

            if (ONLY_WHEN_ATTACKING && !mc.options.attackKey.isPressed()) {
                lastYaw = p.getYaw();
                lastPitch = p.getPitch();
                hasLast = true;
                return;
            }

            Vec3d eye = p.getEyePos();
            float bestYaw = 0, bestPitch = 0, bestAngle = FOV;
            boolean found = false;

            for (PlayerEntity e : mc.world.getPlayers()) {
                if (e == p || e.isSpectator() || !e.isAlive()) continue;
                if (p.distanceTo(e) > RANGE) continue;

                double tx = e.getX();
                double ty = e.getY() + e.getHeight() * 0.65;
                double tz = e.getZ();
                double dx = tx - eye.x, dy = ty - eye.y, dz = tz - eye.z;
                float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
                float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
                float dYaw = MathHelper.wrapDegrees(yaw - p.getYaw());
                float dPitch = pitch - p.getPitch();
                float angle = (float) Math.hypot(dYaw, dPitch);
                if (angle < bestAngle) {
                    bestAngle = angle;
                    bestYaw = dYaw;
                    bestPitch = dPitch;
                    found = true;
                }
            }

            if (found) {
                p.setYaw(p.getYaw() + MathHelper.clamp(bestYaw * SPEED_YAW, -MAX_STEP, MAX_STEP));
                float np = p.getPitch() + MathHelper.clamp(bestPitch * SPEED_PITCH, -MAX_STEP, MAX_STEP);
                p.setPitch(MathHelper.clamp(np, -90f, 90f));
            }

            lastYaw = p.getYaw();
            lastPitch = p.getPitch();
            hasLast = true;
        }
    }

    public static class ShieldBreaker extends Module {
        private int prevSlot = -1;

        public ShieldBreaker() { super("ShieldBreaker"); }

        @Override
        public void onTick(MinecraftClient mc) {
            var p = mc.player;
            var inv = p.getInventory();
            LivingEntity target = null;
            if (mc.currentScreen == null && mc.crosshairTarget instanceof EntityHitResult res
                    && res.getEntity() instanceof LivingEntity le && le.isAlive() && le.isBlocking()) {
                target = le;
            }
            if (target == null) {
                restore(mc);
                return;
            }

            if (!(p.getMainHandStack().getItem() instanceof AxeItem)) {
                int axe = -1;
                for (int i = 0; i < 9; i++) {
                    if (inv.getStack(i).getItem() instanceof AxeItem) {
                        axe = i;
                        break;
                    }
                }
                if (axe < 0) return;
                if (prevSlot < 0) prevSlot = inv.getSelectedSlot();
                inv.setSelectedSlot(axe);
                return;
            }

            if (p.getAttackCooldownProgress(0.5f) >= 1.0f) {
                mc.interactionManager.attackEntity(p, target);
                p.swingHand(Hand.MAIN_HAND);
            }
        }

        @Override
        protected void onDisable() {
            restore(MinecraftClient.getInstance());
        }

        private void restore(MinecraftClient mc) {
            if (prevSlot >= 0 && mc.player != null) {
                mc.player.getInventory().setSelectedSlot(prevSlot);
            }
            prevSlot = -1;
        }
    }
}
