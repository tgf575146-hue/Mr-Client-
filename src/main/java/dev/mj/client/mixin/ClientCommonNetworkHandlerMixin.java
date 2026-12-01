package dev.mj.client.mixin;

import dev.mj.client.module.Combat;
import dev.mj.client.module.ModuleManager;
import net.minecraft.client.network.ClientCommonNetworkHandler;
import net.minecraft.network.packet.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonNetworkHandler.class)
public abstract class ClientCommonNetworkHandlerMixin {
    @Inject(method = "sendPacket", at = @At("HEAD"), cancellable = true)
    private void mj$send(Packet<?> packet, CallbackInfo ci) {
        Combat.Blink b = ModuleManager.get(Combat.Blink.class);
        if (b != null && b.capture(packet)) ci.cancel();
    }
}
