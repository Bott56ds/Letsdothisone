package com.bottmc.client.mixin;
import com.bottmc.client.Bott;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(LivingEntityRenderer.class)
public class Own {
    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void bott$own(LivingEntity e, double distance, CallbackInfoReturnable<Boolean> cir) {
        if (Bott.show[7] && e == Minecraft.getInstance().player) cir.setReturnValue(true);
    }
}
