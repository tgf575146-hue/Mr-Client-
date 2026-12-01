package dev.mj.client.mixin;

import dev.mj.client.module.Combat;
import dev.mj.client.module.ModuleManager;
import dev.mj.client.module.More;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class ClientPlayerInteractionManagerMixin {
    @Inject(method = "attackEntity", at = @At("HEAD"))
    private void mj$crit(PlayerEntity player, Entity target, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Combat.Criticals c = ModuleManager.get(Combat.Criticals.class);
        if (c != null && c.isEnabled()) c.doCrit(mc);
        More.MaceCriticals m = ModuleManager.get(More.MaceCriticals.class);
        if (m != null && m.isEnabled()) m.doSmash(mc);
    }
}
