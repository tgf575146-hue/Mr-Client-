package dev.mj.client.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;

public final class Visuals {
    private Visuals() {}

    public static class Esp extends Module {
        public Esp() { super("ESP"); }
    }

    public static class PlayerEsp extends Module {
        public PlayerEsp() { super("PlayerESP"); }
    }

    public static class ItemEsp extends Module {
        public ItemEsp() { super("ItemESP"); }
    }

    public static boolean shouldGlow(Entity e) {
        if (e == MinecraftClient.getInstance().player) return false;
        Esp a = ModuleManager.get(Esp.class);
        if (a != null && a.isEnabled() && e instanceof LivingEntity) return true;
        PlayerEsp p = ModuleManager.get(PlayerEsp.class);
        if (p != null && p.isEnabled() && e instanceof PlayerEntity) return true;
        ItemEsp i = ModuleManager.get(ItemEsp.class);
        return i != null && i.isEnabled() && e instanceof ItemEntity;
    }
}
