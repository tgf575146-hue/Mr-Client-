package dev.mj.client.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.AxeItem;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.List;

public final class Assist {
    private Assist() {}

    public static class AimAssist extends Module {
        private static final double RANGE = 4.5;
        private static final float FOV = 60f;
        private static final float SPEED = 0.15f;
        private static final float MAX_STEP = 4f;

        public AimAssist() { super("AimAssist"); }

        @Override
        public void onTick(MinecraftClient mc) {
            if (mc.currentScreen != null || !mc.options.attackKey.isPressed()) return;
            var p = mc.player;
            List<Entity> near = mc.world.getOtherEntities(p, p.getBoundingBox().expand(RANGE),
                e -> e instanceof LivingEntity le && le.isAlive() && le.isAttackable());

            Vec3d eye = p.getEyePos();
            float bestYaw = 0, bestPitch = 0, bestAngle = FOV;
            boolean found = false;

            for (Entity e : near) {
                if (p.distanceTo(e) > RANGE) continue;
                Vec3d t = e.getBoundingBox().getCenter();
                double dx = t.x - eye.x, dy = t.y - eye.y, dz = t.z - eye.z;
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
            if (!found) return;

            p.setYaw(p.getYaw() + MathHelper.clamp(bestYaw * SPEED, -MAX_STEP, MAX_STEP));
            float np = p.getPitch() + MathHelper.clamp(bestPitch * SPEED, -MAX_STEP, MAX_STEP);
            p.setPitch(MathHelper.clamp(np, -90f, 90f));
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
