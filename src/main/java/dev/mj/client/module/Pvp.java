package dev.mj.client.module;

import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class Pvp {
    private Pvp() {}

    public static double STRAFE_RADIUS = 2.5;  // circle radius around the target
    public static double STRAFE_SPEED = 0.28;  // movement speed
    public static double STRAFE_RANGE = 8.0;   // only works if the target is this close
    public static double OBI_TARGET_RANGE = 8.0; // AutoObsidian: target search range
    public static double OBI_REACH = 4.5;        // AutoObsidian: how far you can place
    public static int OBI_DELAY = 2;             // AutoObsidian: ticks between placements
    public static double MACE_AURA_RANGE = 3.0;  // MaceAura: hit range
    public static double WEB_TARGET_RANGE = 8.0; // AutoWeb: target search range
    public static double WEB_REACH = 4.5;        // AutoWeb: how far you can place
    public static int WEB_DELAY = 2;             // AutoWeb: ticks between placements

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

    // =============== AutoObsidian ===============
    // Places obsidian next to the nearest player so CrystalAura has a base to use.
    // Needs obsidian in the hotbar. Does nothing if a good base already exists near them.
    public static class AutoObsidian extends Module {
        private int cd = 0;

        public AutoObsidian() { super("AutoObsidian"); }

        @Override
        public void onTick(MinecraftClient mc) {
            if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
            if (mc.currentScreen != null) return;
            if (cd > 0) { cd--; return; }
            ClientPlayerEntity pl = mc.player;

            PlayerEntity t = null;
            double best = OBI_TARGET_RANGE * OBI_TARGET_RANGE;
            for (PlayerEntity p : mc.world.getPlayers()) {
                if (p == pl || !p.isAlive()) continue;
                double d = pl.squaredDistanceTo(p);
                if (d < best) { best = d; t = p; }
            }
            if (t == null) return;

            BlockPos feet = t.getBlockPos();

            // already a usable crystal base near the target? then do nothing
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++)
                    for (int dy = -1; dy <= 0; dy++)
                        if (isBase(mc, feet.add(dx, dy, dz))) return;

            // find a spot next to the target: air block with a solid floor and 2 air above
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    BlockPos p = feet.add(dx, 0, dz);
                    BlockPos floor = p.down();
                    if (!mc.world.getBlockState(p).isAir()) continue;
                    if (!mc.world.getBlockState(floor).isSolidBlock(mc.world, floor)) continue;
                    if (!mc.world.getBlockState(p.up()).isAir() || !mc.world.getBlockState(p.up(2)).isAir()) continue;
                    if (pl.getEyePos().distanceTo(Vec3d.ofCenter(p)) > OBI_REACH) continue;
                    Box box = new Box(p);
                    if (!mc.world.getOtherEntities(null, box).isEmpty()) continue;

                    int prev = pl.getInventory().getSelectedSlot();
                    boolean found = false;
                    for (int i = 0; i < 9; i++) {
                        if (pl.getInventory().getStack(i).isOf(Items.OBSIDIAN)) {
                            pl.getInventory().setSelectedSlot(i);
                            found = true;
                            break;
                        }
                    }
                    if (!found) return;

                    BlockHitResult hit = new BlockHitResult(
                        Vec3d.ofCenter(floor).add(0, 0.5, 0), Direction.UP, floor, false);
                    mc.interactionManager.interactBlock(pl, Hand.MAIN_HAND, hit);
                    pl.swingHand(Hand.MAIN_HAND);
                    pl.getInventory().setSelectedSlot(prev); // give the old item back
                    cd = OBI_DELAY;
                    return;
                }
        }

        private boolean isBase(MinecraftClient mc, BlockPos p) {
            var s = mc.world.getBlockState(p);
            if (!s.isOf(Blocks.OBSIDIAN) && !s.isOf(Blocks.BEDROCK)) return false;
            return mc.world.getBlockState(p.up()).isAir() && mc.world.getBlockState(p.up(2)).isAir();
        }
    }

    private static boolean selectItem(ClientPlayerEntity pl, net.minecraft.item.Item item) {
        for (int i = 0; i < 9; i++) {
            if (pl.getInventory().getStack(i).isOf(item)) {
                pl.getInventory().setSelectedSlot(i);
                return true;
            }
        }
        return false;
    }

    private static PlayerEntity nearest(MinecraftClient mc, double range) {
        PlayerEntity t = null;
        double best = range * range;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player || !p.isAlive()) continue;
            double d = mc.player.squaredDistanceTo(p);
            if (d < best) { best = d; t = p; }
        }
        return t;
    }

    // =============== MaceAura ===============
    // KillAura-style: hits the nearest player in ALL directions (360 degrees) with the mace.
    // You do not need to look at them. Smash damage still needs a fall (> 1.5 blocks).
    // Needs a mace in the hotbar. Old item comes back when nobody is in range.
    public static class MaceAura extends Module {
        private int prev = -1;

        public MaceAura() { super("MaceAura"); }

        @Override
        protected void onDisable() { restore(MinecraftClient.getInstance()); }

        private void restore(MinecraftClient mc) {
            if (prev != -1 && mc != null && mc.player != null) {
                mc.player.getInventory().setSelectedSlot(prev);
            }
            prev = -1;
        }

        @Override
        public void onTick(MinecraftClient mc) {
            if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
            if (mc.currentScreen != null) return;
            ClientPlayerEntity pl = mc.player;

            PlayerEntity t = nearest(mc, MACE_AURA_RANGE);
            if (t == null) { restore(mc); return; }

            if (!pl.getMainHandStack().isOf(Items.MACE)) {
                int cur = pl.getInventory().getSelectedSlot();
                if (!selectItem(pl, Items.MACE)) return;
                if (prev == -1) prev = cur;
                return; // let the cooldown recover, hit next tick
            }

            if (pl.getAttackCooldownProgress(0.0f) >= 0.9f) {
                mc.interactionManager.attackEntity(pl, t);
                pl.swingHand(Hand.MAIN_HAND);
            }
        }
    }

    // =============== AutoWeb ===============
    // Places cobwebs on the nearest player's feet and head. Needs cobwebs in the hotbar.
    public static class AutoWeb extends Module {
        private int cd = 0;

        public AutoWeb() { super("AutoWeb"); }

        @Override
        public void onTick(MinecraftClient mc) {
            if (mc.player == null || mc.world == null || mc.interactionManager == null) return;
            if (mc.currentScreen != null) return;
            if (cd > 0) { cd--; return; }
            ClientPlayerEntity pl = mc.player;

            PlayerEntity t = nearest(mc, WEB_TARGET_RANGE);
            if (t == null) return;

            BlockPos feet = t.getBlockPos();
            BlockPos head = feet.up();

            if (!mc.world.getBlockState(feet).isOf(Blocks.COBWEB)) {
                place(mc, feet, feet.down());
            } else if (!mc.world.getBlockState(head).isOf(Blocks.COBWEB)) {
                place(mc, head, feet);
            }
        }

        // place a cobweb at 'target' by clicking the top face of 'support'
        private void place(MinecraftClient mc, BlockPos target, BlockPos support) {
            ClientPlayerEntity pl = mc.player;
            if (!mc.world.getBlockState(target).isAir()) return;
            if (pl.getEyePos().distanceTo(Vec3d.ofCenter(target)) > WEB_REACH) return;

            int prev = pl.getInventory().getSelectedSlot();
            if (!selectItem(pl, Items.COBWEB)) return;

            BlockHitResult hit = new BlockHitResult(
                Vec3d.ofCenter(support).add(0, 0.5, 0), Direction.UP, support, false);
            mc.interactionManager.interactBlock(pl, Hand.MAIN_HAND, hit);
            pl.swingHand(Hand.MAIN_HAND);
            pl.getInventory().setSelectedSlot(prev); // give the old item back
            cd = WEB_DELAY;
        }
    }
}
