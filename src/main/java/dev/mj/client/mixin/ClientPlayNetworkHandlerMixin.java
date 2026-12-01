package dev.mj.client.mixin;

import dev.mj.client.module.Combat;
import dev.mj.client.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {
    @Inject(method = "onEntityVelocityUpdate", at = @At("HEAD"), cancellable = true)
    private void mj$velocity(EntityVelocityUpdateS2CPacket packet, CallbackInfo ci) {
        Combat.AntiKnockback ak = ModuleManager.get(Combat.AntiKnockback.class);
        MinecraftClient mc = MinecraftClient.getInstance();
        if (ak != null && ak.isEnabled() && mc.player != null
                && packet.getEntityId() == mc.player.getId()) {
            ci.cancel();
        }
    }

    @Inject(method = "sendPacket", at = @At("HEAD"), cancellable = true)
    private void mj$send(Packet<?> packet, CallbackInfo ci) {
        Combat.Blink b = ModuleManager.get(Combat.Blink.class);
        if (b != null && b.capture(packet)) ci.cancel();
    }
}
