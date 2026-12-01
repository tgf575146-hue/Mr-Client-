package dev.mj.client.mixin;

import dev.mj.client.module.ModuleManager;
import dev.mj.client.module.More;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {
    @Inject(method = "getEntityInteractionRange", at = @At("RETURN"), cancellable = true)
    private void mj$reach(CallbackInfoReturnable<Double> cir) {
        More.MaceReach r = ModuleManager.get(More.MaceReach.class);
        if (r == null || !r.isEnabled()) return;
        PlayerEntity self = (PlayerEntity) (Object) this;
        if (self == MinecraftClient.getInstance().player && self.getMainHandStack().isOf(Items.MACE)) {
            cir.setReturnValue(cir.getReturnValue() + r.bonus());
        }
    }
}
