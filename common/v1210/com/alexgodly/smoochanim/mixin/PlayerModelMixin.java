package com.alexgodly.smoochanim.mixin;

import com.alexgodly.smoochanim.client.KissRender;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Head, arm and leg poses on top of the normal animation. Hat, sleeves and pants follow by themselves. */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void smoochanim$pose(AvatarRenderState state, CallbackInfo ci) {
        PlayerModel m = (PlayerModel) (Object) this;
        KissRender.apply(KissRender.get(state.id), m.head, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg);
    }
}
