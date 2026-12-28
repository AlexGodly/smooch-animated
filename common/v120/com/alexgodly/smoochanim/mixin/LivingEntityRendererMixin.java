package com.alexgodly.smoochanim.mixin;

import com.alexgodly.smoochanim.client.KissAnim;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Turns kissing players toward each other and leans them in. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "setupRotations", at = @At("TAIL"))
    private void smoochanim$lean(LivingEntity entity, PoseStack ps, float bob, float bodyRot, float partialTick, CallbackInfo ci) {
        if (!(entity instanceof Player) || entity.isSleeping() || entity.isFallFlying() || entity.isVisuallySwimming()) return;
        KissAnim.Pose p = KissAnim.pose(entity, partialTick);
        if (p == null) return;
        com.alexgodly.smoochanim.client.KissPoses.Rig r = p.rig();
        if (p.hasPartner) {
            float turn = Mth.wrapDegrees(p.faceYaw - bodyRot) * p.weight;
            ps.mulPose(Axis.YP.rotationDegrees(-turn));
            ps.translate(0, 0, -p.closer() * p.weight);   // step in toward each other
        }
        ps.translate(0, r.bob * p.weight, 0);
        ps.mulPose(Axis.ZP.rotationDegrees(r.roll * p.weight));
        ps.mulPose(Axis.XP.rotationDegrees(-r.lean * p.weight));
    }
}
