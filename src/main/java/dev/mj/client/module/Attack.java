package dev.mj.client.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;

import java.util.concurrent.ThreadLocalRandom;

public final class Attack {
    private Attack() {}

    private static void hit(MinecraftClient mc, Entity target) {
        mc.interactionManager.attackEntity(mc.player, target);
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    public static class KillAura extends Module {
        private static final double RANGE = 4.0;

        public KillAura() { super("KillAura"); }

        @Override
        public void onTick(MinecraftClient mc) {
            var p = mc.player;
            if (mc.currentScreen != null || p.getAttackCooldownProgress(0.5f) < 1.0f) return;
            Entity best = null;
            double bestDist = RANGE;
            for (Entity e : mc.world.getOtherEntities(p, p.getBoundingBox().expand(RANGE),
                    x -> x instanceof LivingEntity le && le.isAlive() && le.isAttackable()
                        && !(x instanceof ArmorStandEntity))) {
                double d = p.distanceTo(e);
                if (d < bestDist) {
                    bestDist = d;
                    best = e;
                }
            }
            if (best != null) hit(mc, best);
        }
    }

    public static class TriggerBot extends Module {
        public TriggerBot() { super("TriggerBot"); }

        @Override
        public void onTick(MinecraftClient mc) {
            if (mc.currentScreen != null) return;
            if (!(mc.crosshairTarget instanceof EntityHitResult res)) return;
            Entity t = res.getEntity();
            if (!(t instanceof LivingEntity le) || !le.isAlive()) return;
            if (mc.player.getAttackCooldownProgress(0.5f) < 1.0f) return;
            hit(mc, t);
        }
    }

    public static class AutoClicker extends Module {
        private int cooldown;

        public AutoClicker() { super("AutoClicker"); }

        @Override
        public void onTick(MinecraftClient mc) {
            if (cooldown > 0) cooldown--;
            if (mc.currentScreen != null || cooldown > 0) return;
            if (!mc.options.attackKey.isPressed()) return;
            if (mc.crosshairTarget instanceof EntityHitResult res
                    && res.getEntity() instanceof LivingEntity) {
                hit(mc, res.getEntity());
                cooldown = ThreadLocalRandom.current().nextInt(2, 5);
            }
        }
    }
}
