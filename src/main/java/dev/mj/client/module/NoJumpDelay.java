package dev.mj.client.module;

import dev.mj.client.mixin.LivingEntityAccessor;
import net.minecraft.client.MinecraftClient;

public class NoJumpDelay extends Module {
    public NoJumpDelay() { super("NoJumpDelay"); }

    @Override
    public void onTick(MinecraftClient mc) {
        ((LivingEntityAccessor) mc.player).mj$setJumpingCooldown(0);
    }
}
