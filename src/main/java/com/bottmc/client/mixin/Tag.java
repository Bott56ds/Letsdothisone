package com.bottmc.client.mixin;
import com.bottmc.client.Bott;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(AvatarRenderer.class)
public class Tag {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"), require = 0)
    private void bott$icon(Avatar e, AvatarRenderState state, float t, CallbackInfo ci) {
        if (state.nameTag != null && (e == net.minecraft.client.Minecraft.getInstance().player || Bott.isFriend(e.getName().getString())))
            state.nameTag = Component.empty().append(state.nameTag).append(" 🤖");
    }
}
