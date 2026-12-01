package dev.mj.client.mixin;

import dev.mj.client.module.ModuleManager;
import dev.mj.client.module.More;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.hit.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void mj$antiMiss(CallbackInfoReturnable<Boolean> cir) {
        More.AntiMiss m = ModuleManager.get(More.AntiMiss.class);
        if (m == null || !m.isEnabled()) return;
        MinecraftClient mc = (MinecraftClient) (Object) this;
        if (mc.crosshairTarget != null && mc.crosshairTarget.getType() == HitResult.Type.MISS) {
            cir.setReturnValue(false);
        }
    }
}
