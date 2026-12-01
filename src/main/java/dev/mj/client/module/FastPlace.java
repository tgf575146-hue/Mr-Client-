package dev.mj.client.module;

import dev.mj.client.mixin.MinecraftClientAccessor;
import net.minecraft.client.MinecraftClient;

public class FastPlace extends Module {
    public FastPlace() { super("FastPlace"); }

    @Override
    public void onTick(MinecraftClient mc) {
        ((MinecraftClientAccessor) mc).mj$setItemUseCooldown(0);
    }
}
