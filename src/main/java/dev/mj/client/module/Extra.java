package dev.mj.client.module;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class Extra {
    private Extra() {}

    public static class Timer extends Module {
        private static final float SPEED = 1.5f;

        public Timer() { super("Timer"); }

        @Override
        public void onTick(MinecraftClient mc) {
            mc.world.getTickManager().setTickRate(20f * SPEED);
        }

        @Override
        protected void onDisable() {
            var world = MinecraftClient.getInstance().world;
            if (world != null) world.getTickManager().setTickRate(20f);
        }
    }

    public static class Scaffold extends Module {
        public Scaffold() { super("Scaffold"); }

        @Override
        public void onTick(MinecraftClient mc) {
            var p = mc.player;
            if (mc.currentScreen != null) return;
            BlockPos below = p.getBlockPos().down();
            if (!mc.world.getBlockState(below).isReplaceable()) return;

            int slot = -1;
            for (int i = 0; i < 9; i++) {
                ItemStack s = p.getInventory().getStack(i);
                if (s.getItem() instanceof BlockItem) {
                    slot = i;
                    break;
                }
            }
            if (slot < 0) return;

            for (Direction dir : Direction.values()) {
                BlockPos neighbor = below.offset(dir);
                BlockState st = mc.world.getBlockState(neighbor);
                if (st.isReplaceable()) continue;

                Direction face = dir.getOpposite();
                Vec3d hitPos = Vec3d.ofCenter(neighbor).add(
                    face.getOffsetX() * 0.5, face.getOffsetY() * 0.5, face.getOffsetZ() * 0.5);
                BlockHitResult hit = new BlockHitResult(hitPos, face, neighbor, false);

                int prev = p.getInventory().getSelectedSlot();
                p.getInventory().setSelectedSlot(slot);
                mc.interactionManager.interactBlock(p, Hand.MAIN_HAND, hit);
                p.swingHand(Hand.MAIN_HAND);
                p.getInventory().setSelectedSlot(prev);
                return;
            }
        }
    }

    public static class AntiAim extends Module {
        private float yaw;

        public AntiAim() { super("AntiAim"); }

        @Override
        public void onTick(MinecraftClient mc) {
            var nh = mc.getNetworkHandler();
            if (nh == null) return;
            yaw = (yaw + 37f) % 360f;
            nh.sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(
                yaw, 90f, mc.player.isOnGround(), mc.player.horizontalCollision));
        }
    }
}
