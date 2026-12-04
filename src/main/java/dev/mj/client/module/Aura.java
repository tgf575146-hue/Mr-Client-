package dev.mj.client.module;

import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public final class Aura {
    private Aura() {}

    public static double RANGE = 4.5;
    public static int AIR_DELAY = 3;

    private static boolean ready(MinecraftClient mc) {
        return mc.player != null && mc.world != null && mc.interactionManager != null;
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

    private static void attack(MinecraftClient mc, EndCrystalEntity e) {
        mc.interactionManager.attackEntity(mc.player, e);
        mc.player.swingHand(Hand.MAIN_HAND);
    }

    // =============== Crystal Aura ===============
    // Look at obsidian/bedrock -> crystal is placed and exploded automatically.
    // Needs end crystals in the hotbar.
    public static class CrystalAura extends Module {
        private BlockPos pending = null; // obsidian we just placed a crystal on
        private int pendingTicks = 0;

        public CrystalAura() { super("CrystalAura"); }

        @Override
        protected void onDisable() { pending = null; }

        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            ClientPlayerEntity pl = mc.player;

            // 1) explode the crystal we just placed
            if (pending != null) {
                pendingTicks++;
                Box box = new Box(pending.up());
                boolean hit = false;
                for (EndCrystalEntity e : mc.world.getEntitiesByClass(EndCrystalEntity.class, box, x -> true)) {
                    if (pl.distanceTo(e) <= RANGE + 1) { attack(mc, e); hit = true; }
                }
                if (hit || pendingTicks > 10) pending = null;
                if (hit) return;
            }

            HitResult ht = mc.crosshairTarget;
            if (ht == null) return;

            // 2) looking straight at a crystal -> break it
            if (ht.getType() == HitResult.Type.ENTITY
                    && ((EntityHitResult) ht).getEntity() instanceof EndCrystalEntity c) {
                attack(mc, c);
                return;
            }

            // 3) looking at obsidian/bedrock -> place a crystal
            if (pending == null && ht.getType() == HitResult.Type.BLOCK) {
                BlockPos p = ((BlockHitResult) ht).getBlockPos();
                if (!canPlace(mc, p)) return;

                // hit a player standing near this block first, then place the crystal (same tick)
                net.minecraft.entity.player.PlayerEntity near = null;
                double best = 4.9 * 4.9; // within 4.9 blocks of the crystal spot
                for (net.minecraft.entity.player.PlayerEntity o : mc.world.getPlayers()) {
                    if (o == pl || !o.isAlive() || pl.distanceTo(o) > RANGE) continue;
                    double d = o.squaredDistanceTo(Vec3d.ofCenter(p.up()));
                    if (d < best) { best = d; near = o; }
                }
                if (near != null) {
                    mc.interactionManager.attackEntity(pl, near);
                    pl.swingHand(Hand.MAIN_HAND);
                }

                if (!selectItem(pl, Items.END_CRYSTAL)) return;
                use(mc, p, Vec3d.ofCenter(p).add(0, 0.5, 0));
                pending = p;
                pendingTicks = 0;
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
    // Right-click a respawn anchor -> glowstone charge + explode, same tick.
    // Needs glowstone in hotbar. Works in Overworld/End (anchors explode there).
    public static class AnchorAura extends Module {
        private boolean prevUse = false;

        public AnchorAura() { super("AnchorAura"); }

        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            boolean down = mc.options.useKey.isPressed();
            boolean click = down && !prevUse;
            prevUse = down;
            if (!click || mc.currentScreen != null) return;

            HitResult ht = mc.crosshairTarget;
            if (ht == null || ht.getType() != HitResult.Type.BLOCK) return;
            BlockPos pos = ((BlockHitResult) ht).getBlockPos();
            if (!mc.world.getBlockState(pos).isOf(Blocks.RESPAWN_ANCHOR)) return;

            ClientPlayerEntity pl = mc.player;
            int charges = mc.world.getBlockState(pos).get(RespawnAnchorBlock.CHARGES);

            if (charges == 0 && selectItem(pl, Items.GLOWSTONE)) {
                use(mc, pos, Vec3d.ofCenter(pos));
            }
            // switch to a non-glowstone slot, then interact to detonate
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

    // =============== Auto Mace ===============
    // Someone within 4.9 blocks while you are falling -> switches to mace and smashes them.
    // Needs a mace in the hotbar.
    public static class AutoMace extends Module {
        private double fallStartY = Double.NaN;

        public AutoMace() { super("AutoMace"); }

        @Override
        protected void onDisable() { fallStartY = Double.NaN; }

        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            ClientPlayerEntity pl = mc.player;

            // track how far we have fallen
            if (pl.isOnGround() || pl.isTouchingWater() || pl.isClimbing()) {
                fallStartY = Double.NaN;
                return;
            }
            if (Double.isNaN(fallStartY) || pl.getY() > fallStartY) fallStartY = pl.getY();
            double fallen = fallStartY - pl.getY();
            if (fallen < 1.6) return; // mace smash needs a real fall

            net.minecraft.entity.player.PlayerEntity target = null;
            double best = Double.MAX_VALUE;
            for (net.minecraft.entity.player.PlayerEntity o : mc.world.getPlayers()) {
                if (o == pl || !o.isAlive()) continue;
                double d = pl.distanceTo(o);
                if (d <= 4.9 && d < best) { best = d; target = o; }
            }
            if (target == null) return;
            if (!selectItem(pl, Items.MACE)) return;

            mc.interactionManager.attackEntity(pl, target);
            pl.swingHand(Hand.MAIN_HAND);
        }
    }
}
