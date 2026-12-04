package dev.mj.client.module;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.gui.screen.ingame.GenericContainerScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Lightweight misc modules. Plain tick logic only. */
public final class Misc {
    private Misc() {}

    public static String SPAM_TEXT = "Mr Client";
    public static int SPAM_INTERVAL = 100;  // ticks
    public static int NUKER_RADIUS = 3;
    public static double ZOOM_FOV = 30;

    private static boolean ready(MinecraftClient mc) {
        return mc.player != null && mc.world != null;
    }

    // ---------------- FullBright ----------------
    public static class FullBright extends Module {
        public FullBright() { super("FullBright"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            var e = mc.player.getStatusEffect(StatusEffects.NIGHT_VISION);
            if (e == null || e.getDuration() < 400) {
                mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 1000, 0, false, false));
            }
        }
        @Override
        protected void onDisable() {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }

    // ---------------- Zoom ----------------
    public static class Zoom extends Module {
        private int old = -1;
        public Zoom() { super("Zoom"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (mc.options == null) return;
            if (old == -1) old = mc.options.getFov().getValue();
            mc.options.getFov().setValue((int) ZOOM_FOV);
        }
        @Override
        protected void onDisable() {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (old != -1 && mc.options != null) mc.options.getFov().setValue(old);
            old = -1;
        }
    }

    // ---------------- AutoRespawn ----------------
    public static class AutoRespawn extends Module {
        public AutoRespawn() { super("AutoRespawn"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (mc.player != null && mc.currentScreen instanceof DeathScreen) mc.player.requestRespawn();
        }
    }

    // ---------------- AutoEat ----------------
    public static class AutoEat extends Module {
        private boolean eating;
        private int prev = -1, ticks;
        public AutoEat() { super("AutoEat"); }

        private boolean isFood(ItemStack s) {
            if (s.isEmpty() || !s.contains(DataComponentTypes.FOOD)) return false;
            return !(s.isOf(Items.ROTTEN_FLESH) || s.isOf(Items.SPIDER_EYE) || s.isOf(Items.PUFFERFISH)
                || s.isOf(Items.POISONOUS_POTATO) || s.isOf(Items.CHORUS_FRUIT));
        }

        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc) || mc.currentScreen != null) return;
            ClientPlayerEntity pl = mc.player;
            if (!eating) {
                if (pl.getHungerManager().getFoodLevel() > 14 || pl.isUsingItem()) return;
                for (int i = 0; i < 9; i++) {
                    if (isFood(pl.getInventory().getStack(i))) {
                        prev = pl.getInventory().getSelectedSlot();
                        pl.getInventory().setSelectedSlot(i);
                        mc.options.useKey.setPressed(true);
                        eating = true; ticks = 0;
                        return;
                    }
                }
                return;
            }
            ticks++;
            if (ticks > 5 && !pl.isUsingItem()) stop(mc);
        }

        private void stop(MinecraftClient mc) {
            mc.options.useKey.setPressed(false);
            if (prev != -1 && mc.player != null) mc.player.getInventory().setSelectedSlot(prev);
            prev = -1; eating = false;
        }

        @Override
        protected void onDisable() { if (eating) stop(MinecraftClient.getInstance()); }
    }

    // ---------------- AutoTool ----------------
    public static class AutoTool extends Module {
        private int prev = -1;
        public AutoTool() { super("AutoTool"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            ClientPlayerEntity pl = mc.player;
            if (!mc.options.attackKey.isPressed()) {
                if (prev != -1) { pl.getInventory().setSelectedSlot(prev); prev = -1; }
                return;
            }
            HitResult ht = mc.crosshairTarget;
            if (ht == null || ht.getType() != HitResult.Type.BLOCK) return;
            BlockState st = mc.world.getBlockState(((BlockHitResult) ht).getBlockPos());
            int cur = pl.getInventory().getSelectedSlot(), best = cur;
            float bestSp = pl.getInventory().getStack(cur).getMiningSpeedMultiplier(st);
            for (int i = 0; i < 9; i++) {
                float sp = pl.getInventory().getStack(i).getMiningSpeedMultiplier(st);
                if (sp > bestSp) { bestSp = sp; best = i; }
            }
            if (best != cur) {
                if (prev == -1) prev = cur;
                pl.getInventory().setSelectedSlot(best);
            }
        }
    }

    // ---------------- AutoFish ----------------
    public static class AutoFish extends Module {
        private int cd;
        private boolean recast;
        public AutoFish() { super("AutoFish"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc) || mc.interactionManager == null) return;
            ClientPlayerEntity pl = mc.player;
            if (cd > 0) {
                cd--;
                if (cd == 0 && recast) { mc.interactionManager.interactItem(pl, Hand.MAIN_HAND); recast = false; }
                return;
            }
            if (!pl.getMainHandStack().isOf(Items.FISHING_ROD) || pl.fishHook == null) return;
            if (pl.fishHook.getVelocity().y < -0.04 && pl.fishHook.isTouchingWater()) {
                mc.interactionManager.interactItem(pl, Hand.MAIN_HAND); // reel in
                cd = 20; recast = true;
            }
        }
    }

    // ---------------- AutoArmor ----------------
    // Fills EMPTY armor slots from your inventory (does not swap better armor).
    public static class AutoArmor extends Module {
        private int cd;
        public AutoArmor() { super("AutoArmor"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc) || mc.interactionManager == null) return;
            if (++cd < 5) return;
            cd = 0;
            ClientPlayerEntity pl = mc.player;
            for (int i = 9; i < 45; i++) {
                ItemStack st = pl.playerScreenHandler.getSlot(i).getStack();
                if (st.isEmpty()) continue;
                EquippableComponent eq = st.get(DataComponentTypes.EQUIPPABLE);
                if (eq == null) continue;
                EquipmentSlot es = eq.slot();
                if (es.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) continue;
                if (!pl.getEquippedStack(es).isEmpty()) continue;
                mc.interactionManager.clickSlot(pl.playerScreenHandler.syncId, i, 0, SlotActionType.QUICK_MOVE, pl);
                return;
            }
        }
    }

    // ---------------- ChestStealer ----------------
    public static class ChestStealer extends Module {
        public ChestStealer() { super("ChestStealer"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc) || mc.interactionManager == null) return;
            if (!(mc.currentScreen instanceof GenericContainerScreen gs)) return;
            var h = gs.getScreenHandler();
            int size = h.getRows() * 9;
            for (int i = 0; i < size; i++) {
                if (!h.getSlot(i).getStack().isEmpty()) {
                    mc.interactionManager.clickSlot(h.syncId, i, 0, SlotActionType.QUICK_MOVE, mc.player);
                    return; // one item per tick
                }
            }
        }
    }

    // ---------------- Nuker ----------------
    public static class Nuker extends Module {
        public Nuker() { super("Nuker"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc) || mc.interactionManager == null || mc.currentScreen != null) return;
            ClientPlayerEntity pl = mc.player;
            BlockPos c = pl.getBlockPos();
            int r = NUKER_RADIUS;
            for (int dx = -r; dx <= r; dx++)
                for (int dy = -r; dy <= r; dy++)
                    for (int dz = -r; dz <= r; dz++) {
                        BlockPos p = c.add(dx, dy, dz);
                        BlockState s = mc.world.getBlockState(p);
                        if (s.isAir() || s.isOf(Blocks.BEDROCK) || !s.getFluidState().isEmpty()) continue;
                        mc.interactionManager.updateBlockBreakingProgress(p, Direction.UP);
                        pl.swingHand(Hand.MAIN_HAND);
                        return; // one block per tick
                    }
        }
    }

    // ---------------- Spammer ----------------
    public static class Spammer extends Module {
        private int t;
        public Spammer() { super("Spammer"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc) || mc.player.networkHandler == null) return;
            if (++t < SPAM_INTERVAL) return;
            t = 0;
            mc.player.networkHandler.sendChatMessage(SPAM_TEXT);
        }
    }

    // ---------------- AntiAFK ----------------
    public static class AntiAfk extends Module {
        private int t;
        private boolean flip;
        public AntiAfk() { super("AntiAFK"); }
        @Override
        public void onTick(MinecraftClient mc) {
            if (!ready(mc)) return;
            if (++t < 300) return;
            t = 0;
            mc.player.swingHand(Hand.MAIN_HAND);
            mc.player.setYaw(mc.player.getYaw() + (flip ? 1 : -1));
            flip = !flip;
        }
    }
}
