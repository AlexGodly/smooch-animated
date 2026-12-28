package com.alexgodly.smoochanim.mixin;

import com.alexgodly.smoochanim.client.KissPoses;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Head, hug and blow-kiss arm poses on top of the normal animation. */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void smoochanim$pose(LivingEntity entity, float limbSwing, float limbAmount, float age, float headYaw, float headPitch, CallbackInfo ci) {
        if (!(entity instanceof Player)) return;
        PlayerModel<?> m = (PlayerModel<?>) (Object) this;
        if (KissPoses.apply(entity, age - entity.tickCount, m.head, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg)) {
            m.hat.copyFrom(m.head);
            m.rightSleeve.copyFrom(m.rightArm);
            m.leftSleeve.copyFrom(m.leftArm);
            m.rightPants.copyFrom(m.rightLeg);
            m.leftPants.copyFrom(m.leftLeg);
        }
    }
}
