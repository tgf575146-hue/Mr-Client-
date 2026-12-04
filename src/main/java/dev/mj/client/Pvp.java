package dev.mj.client.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

public final class Pvp {
    private Pvp() {}

    public static double STRAFE_RADIUS = 2.5;  // circle radius around the target
    public static double STRAFE_SPEED = 0.28;  // movement speed
    public static double STRAFE_RANGE = 8.0;   // only works if the target is this close

    // =============== TargetStrafe ===============
    // Hold W (or any move key) near a player -> you circle around them and keep facing them.
    // Hitting a wall flips the circling direction.
    public static class TargetStrafe extends Module {
        private int dir = 1;
        private int flipCd = 0;

        public TargetStrafe() { super("TargetStrafe"); }

        @Override
        public void onTick(MinecraftClient mc) {
            if (mc.player == null || mc.world == null || mc.currentScreen != null) return;
            var o = mc.options;
            if (!(o.forwardKey.isPressed() || o.backKey.isPressed()
                    || o.leftKey.isPressed() || o.rightKey.isPressed())) return;

            ClientPlayerEntity pl = mc.player;

            // nearest player in range
            PlayerEntity t = null;
            double best = STRAFE_RANGE * STRAFE_RANGE;
            for (PlayerEntity p : mc.world.getPlayers()) {
                if (p == pl || !p.isAlive()) continue;
                double d = pl.squaredDistanceTo(p);
                if (d < best) { best = d; t = p; }
            }
            if (t == null) return;

            // flip direction when blocked by a wall
            if (flipCd > 0) flipCd--;
            if (pl.horizontalCollision && flipCd == 0) { dir = -dir; flipCd = 10; }

            Vec3d me = new Vec3d(pl.getX(), pl.getY(), pl.getZ());
            Vec3d tp = new Vec3d(t.getX(), t.getY(), t.getZ());
            double rx = me.x - tp.x, rz = me.z - tp.z;

            // current angle around the target, step along the circle
            double angle = Math.atan2(rz, rx) + dir * (STRAFE_SPEED / STRAFE_RADIUS);
            double wantX = tp.x + Math.cos(angle) * STRAFE_RADIUS;
            double wantZ = tp.z + Math.sin(angle) * STRAFE_RADIUS;

            double mx = wantX - me.x, mz = wantZ - me.z;
            double len = Math.sqrt(mx * mx + mz * mz);
            if (len > 1.0E-4) {
                mx = mx / len * STRAFE_SPEED;
                mz = mz / len * STRAFE_SPEED;
                Vec3d v = pl.getVelocity();
                pl.setVelocity(mx, v.y, mz);
            }

            // always face the target
            double dx = tp.x - me.x, dz = tp.z - me.z;
            pl.setYaw((float) Math.toDegrees(Math.atan2(-dx, dz)));
        }
    }
}
