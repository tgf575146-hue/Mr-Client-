package dev.mj.client.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;

import java.util.ArrayList;
import java.util.List;

public final class Combat {
    private Combat() {}

    public static class Hitbox extends Module {
        public Hitbox() { super("Hitbox"); }
        public float getSize() { return 0.3f; }
    }

    public static class AntiKnockback extends Module {
        public AntiKnockback() { super("AntiKnockback"); }
    }

    public static class Criticals extends Module {
        public Criticals() { super("Criticals"); }

        public void doCrit(MinecraftClient mc) {
            var p = mc.player;
            ClientPlayNetworkHandler nh = mc.getNetworkHandler();
            if (p == null || nh == null) return;
            if (!p.isOnGround() || p.isTouchingWater() || p.isClimbing()) return;
            double x = p.getX(), y = p.getY(), z = p.getZ();
            nh.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(x, y + 0.0625, z, false, false));
            nh.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(x, y, z, false, false));
        }
    }

    public static class Blink extends Module {
        private final List<Packet<?>> queue = new ArrayList<>();
        private boolean flushing;

        public Blink() { super("Blink"); }

        public boolean capture(Packet<?> packet) {
            if (flushing || !isEnabled() || !(packet instanceof PlayerMoveC2SPacket)) return false;
            queue.add(packet);
            return true;
        }

        @Override
        public void onTick(MinecraftClient mc) {
            if (queue.size() > 400) flush(mc);
        }

        @Override
        protected void onDisable() {
            flush(MinecraftClient.getInstance());
        }

        private void flush(MinecraftClient mc) {
            List<Packet<?>> copy = new ArrayList<>(queue);
            queue.clear();
            ClientPlayNetworkHandler nh = mc.getNetworkHandler();
            if (nh == null) return;
            flushing = true;
            for (Packet<?> p : copy) nh.sendPacket(p);
            flushing = false;
        }
    }
}
