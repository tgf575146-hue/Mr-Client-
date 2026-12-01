package dev.mj.client.mixin;

import dev.mj.client.module.Combat;
import dev.mj.client.module.ModuleManager;
import dev.mj.client.module.Visuals;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "getTargetingMargin", at = @At("HEAD"), cancellable = true)
    private void mj$margin(CallbackInfoReturnable<Float> cir) {
        Combat.Hitbox h = ModuleManager.get(Combat.Hitbox.class);
        if (h == null || !h.isEnabled()) return;
        Entity self = (Entity) (Object) this;
        if (self instanceof LivingEntity && self != MinecraftClient.getInstance().player) {
            cir.setReturnValue(h.getSize());
        }
    }

    @Inject(method = "isGlowing", at = @At("HEAD"), cancellable = true)
    private void mj$glow(CallbackInfoReturnable<Boolean> cir) {
        if (Visuals.shouldGlow((Entity) (Object) this)) cir.setReturnValue(true);
    }
}
