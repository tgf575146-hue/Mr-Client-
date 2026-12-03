package dev.mj.client.module;

import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class Aura {
    private Aura() {}

    // ---- settings (change here) ----
    public static double RANGE = 4.5;
    public static double TARGET_RANGE = 8.0;
    public static int CRYSTAL_DELAY = 0;
    public static int ANCHOR_DELAY = 0;
    public static int AIR_DELAY = 3;

    private static MinecraftClient mc() { return MinecraftClient.getInstance(); }

    private static boolean ready(MinecraftClient mc) {
        return mc.player != null && mc.world != null && mc.interactionManager != null;
    }

    private static PlayerEntity findTarget(MinecraftClient mc) {
        PlayerEntity best = null;
        double bestDist = TARGET_RANGE * TARGET_RANGE;
        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player || !p.isAlive()) continue;
            double d = mc.player.squaredDistanceTo(p);
            if (d < bestDist) { bestDist = d; best = p; }
        }
        return best;
    }

    private static boolean selectItem(ClientPlayerEntity pl, Item item) {
        for (int i = 0; i < 9; i++) {
            if (pl.getInventory().getStack(i).isOf(item)) {
                pl.getInventory().setSelectedSlot(i);
                return true;
            }
        }
        return false;
    }

    private static void use(MinecraftClient mc, BlockPos pos, Vec3d hitVec) {
        BlockHitResult hit = new BlockHitResult(hitVec, Direction.UP, pos, false);
        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, hit);
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    // =============== Crystal Aura ===============
    public static class CrystalAura extends Module {
        private int cd = 0;

        public CrystalAura() { super("CrystalAura"); }

        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            if (cd > 0) { cd--; return; }

            ClientPlayerEntity pl = mc.player;
            PlayerEntity target = findTarget(mc);
            if (target == null) return;

            // break
            EndCrystalEntity nearest = null;
            double best = Double.MAX_VALUE;
            for (EndCrystalEntity e : mc.world.getEntitiesByClass(
                    EndCrystalEntity.class, target.getBoundingBox().expand(6), x -> true)) {
                if (pl.distanceTo(e) > RANGE) continue;
                double d = e.squaredDistanceTo(target);
                if (d < best) { best = d; nearest = e; }
            }
            if (nearest != null) {
                for (EndCrystalEntity e : mc.world.getEntitiesByClass(
                        EndCrystalEntity.class, target.getBoundingBox().expand(6), x -> true)) {
                    if (pl.distanceTo(e) > RANGE) continue;
                    mc.interactionManager.attackEntity(pl, e);
                }
                pl.swingHand(Hand.MAIN_HAND);
                cd = CRYSTAL_DELAY;
                // fall through: place the next crystal in the same tick
            }

            // place
            if (!selectItem(pl, Items.END_CRYSTAL)) return;
            BlockPos base = BlockPos.ofFloored(target.getPos());
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++)
                    for (int dy = -1; dy <= 0; dy++) {
                        BlockPos p = base.add(dx, dy, dz);
                        if (!canPlace(mc, p)) continue;
                        if (pl.getEyePos().distanceTo(Vec3d.ofCenter(p)) > RANGE) continue;
                        use(mc, p, Vec3d.ofCenter(p).add(0, 0.5, 0));
                        cd = CRYSTAL_DELAY;
                        return;
                    }
        }

        private boolean canPlace(MinecraftClient mc, BlockPos p) {
            var s = mc.world.getBlockState(p);
            if (!s.isOf(Blocks.OBSIDIAN) && !s.isOf(Blocks.BEDROCK)) return false;
            BlockPos a = p.up(), b = p.up(2);
            if (!mc.world.getBlockState(a).isAir() || !mc.world.getBlockState(b).isAir()) return false;
            Box box = new Box(a.getX(), a.getY(), a.getZ(), a.getX() + 1, a.getY() + 2, a.getZ() + 1);
            return mc.world.getOtherEntities(null, box).isEmpty();
        }
    }

    // =============== Anchor Aura ===============
    // Overworld / End only. Needs respawn anchor + glowstone in hotbar.
    public static class AnchorAura extends Module {
        private int cd = 0;

        public AnchorAura() { super("AnchorAura"); }

        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            if (cd > 0) { cd--; return; }

            ClientPlayerEntity pl = mc.player;
            PlayerEntity target = findTarget(mc);
            if (target == null) return;

            BlockPos base = BlockPos.ofFloored(target.getPos());
            BlockPos anchor = null;
            for (int dx = -2; dx <= 2 && anchor == null; dx++)
                for (int dz = -2; dz <= 2 && anchor == null; dz++)
                    for (int dy = -1; dy <= 2; dy++) {
                        BlockPos p = base.add(dx, dy, dz);
                        if (mc.world.getBlockState(p).isOf(Blocks.RESPAWN_ANCHOR)
                                && pl.getEyePos().distanceTo(Vec3d.ofCenter(p)) <= RANGE) {
                            anchor = p;
                            break;
                        }
                    }

            if (anchor == null) {
                if (!selectItem(pl, Items.RESPAWN_ANCHOR)) return;
                for (int dx = -2; dx <= 2; dx++)
                    for (int dz = -2; dz <= 2; dz++) {
                        BlockPos floor = base.add(dx, -1, dz);
                        BlockPos p = floor.up();
                        if (mc.world.getBlockState(floor).isSolidBlock(mc.world, floor)
                                && mc.world.getBlockState(p).isAir()
                                && pl.getEyePos().distanceTo(Vec3d.ofCenter(p)) <= RANGE) {
                            use(mc, floor, Vec3d.ofCenter(floor).add(0, 0.5, 0));
                            chargeAndExplode(mc, p, 0);
                            cd = ANCHOR_DELAY;
                            return;
                        }
                    }
                return;
            }

            int charges = mc.world.getBlockState(anchor).get(RespawnAnchorBlock.CHARGES);
            chargeAndExplode(mc, anchor, charges);
            cd = ANCHOR_DELAY;
        }

        // charge (if empty) and explode, all in one tick
        private void chargeAndExplode(MinecraftClient mc, BlockPos pos, int charges) {
            ClientPlayerEntity pl = mc.player;
            if (charges == 0 && selectItem(pl, Items.GLOWSTONE)) {
                use(mc, pos, Vec3d.ofCenter(pos));
            }
            // switch to any non-glowstone slot, then interact to detonate
            for (int i = 0; i < 9; i++) {
                if (!pl.getInventory().getStack(i).isOf(Items.GLOWSTONE)) {
                    pl.getInventory().setSelectedSlot(i);
                    break;
                }
            }
            use(mc, pos, Vec3d.ofCenter(pos));
        }
    }

    // =============== Air Place ===============
    // Hold use with a block in hand, looking at air.
    public static class AirPlace extends Module {
        private int cd = 0;

        public AirPlace() { super("AirPlace"); }

        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            if (cd > 0) { cd--; return; }
            if (!mc.options.useKey.isPressed()) return;

            ClientPlayerEntity pl = mc.player;
            if (!(pl.getMainHandStack().getItem() instanceof BlockItem)) return;
            if (mc.crosshairTarget != null
                    && mc.crosshairTarget.getType() != HitResult.Type.MISS) return;

            Vec3d pos = pl.getEyePos().add(pl.getRotationVec(1.0f).multiply(RANGE));
            BlockPos bp = BlockPos.ofFloored(pos);
            if (!mc.world.getBlockState(bp).isAir()) return;

            use(mc, bp, Vec3d.ofCenter(bp));
            cd = AIR_DELAY;
        }
    }
}
