package dev.mj.client.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.text.Text;
import net.minecraft.util.hit.EntityHitResult;

public final class More {
    private More() {}

    public static class MaceReach extends Module {
        public MaceReach() { super("MaceReach"); }
        public double bonus() { return 0.9; }
    }

    public static class MaceCriticals extends Module {
        public MaceCriticals() { super("MaceCriticals"); }

        public void doSmash(MinecraftClient mc) {
            var p = mc.player;
            var nh = mc.getNetworkHandler();
            if (p == null || nh == null) return;
            if (!p.getMainHandStack().isOf(Items.MACE) || !p.isOnGround()) return;

            double height = 0;
            for (double t = 5; t >= 1; t -= 1) {
                if (mc.world.isSpaceEmpty(p, p.getBoundingBox().offset(0, t, 0))) {
                    height = t;
                    break;
                }
            }
            if (height <= 0) return;

            double x = p.getX(), y = p.getY(), z = p.getZ();
            nh.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(x, y + height, z, false, false));
            nh.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(x, y, z, false, false));
        }
    }

    public static class TargetHud extends Module {
        private LivingEntity last;
        private int ttl;

        public TargetHud() { super("TargetHUD"); }

        @Override
        public void onTick(MinecraftClient mc) {
            if (mc.crosshairTarget instanceof EntityHitResult res
                    && res.getEntity() instanceof LivingEntity le && le.isAlive()) {
                last = le;
                ttl = 40;
            } else if (ttl > 0) {
                ttl--;
            }
            if (last != null && ttl > 0 && last.isAlive()) {
                float hearts = last.getHealth() / 2f;
                float maxHearts = last.getMaxHealth() / 2f;
                String text = last.getName().getString()
                    + "  HP " + String.format("%.1f", hearts)
                    + "/" + String.format("%.0f", maxHearts);
                mc.inGameHud.setOverlayMessage(Text.literal(text), false);
            }
        }

        @Override
        protected void onDisable() {
            last = null;
            ttl = 0;
        }
    }

    public static class AntiMiss extends Module {
        public AntiMiss() { super("AntiMiss"); }
    }
}
