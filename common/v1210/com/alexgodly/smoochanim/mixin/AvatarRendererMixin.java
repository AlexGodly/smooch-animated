package com.alexgodly.smoochanim.mixin;

import com.alexgodly.smoochanim.client.KissAnim;
import com.alexgodly.smoochanim.client.KissPoses;
import com.alexgodly.smoochanim.client.KissRender;
import com.alexgodly.smoochanim.client.ClientCompat;
import com.alexgodly.smoochanim.client.M;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Turns kissing players toward each other and leans them in. */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void smoochanim$extract(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo ci) {
        KissRender.extract(entity, state.id, partialTick);
    }

    @Inject(method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V", at = @At("TAIL"))
    private void smoochanim$lean(AvatarRenderState state, PoseStack ps, float bodyRot, float scale, CallbackInfo ci) {
        KissAnim.Pose p = KissRender.get(state.id);
        if (p == null) return;
        KissPoses.Rig r = p.rig();
        if (p.hasPartner) {
            float turn = M.wrapDegrees(p.faceYaw - bodyRot) * p.weight;
            ClientCompat.rotate(ps, Axis.YP.rotationDegrees(-turn));
            ps.translate(0, 0, -p.closer() * p.weight);   // step in toward each other
        }
        ps.translate(0, r.bob * p.weight, 0);
        ClientCompat.rotate(ps, Axis.ZP.rotationDegrees(r.roll * p.weight));
        ClientCompat.rotate(ps, Axis.XP.rotationDegrees(-r.lean * p.weight));
    }
}
