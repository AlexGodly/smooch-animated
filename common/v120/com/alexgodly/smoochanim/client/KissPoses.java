package com.alexgodly.smoochanim.client;

import com.alexgodly.smoochanim.Kisses;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/** Head and arm angles for each kiss, blended over whatever the player was already doing. */
public final class KissPoses {
    private KissPoses() {}

    /** Returns true if it changed anything. Angles are radians, like ModelPart. */
    public static boolean apply(Entity entity, float partialTick, ModelPart head, ModelPart rightArm, ModelPart leftArm) {
        KissAnim.Pose p = KissAnim.pose(entity, partialTick);
        if (p == null) return false;
        float w = p.weight;

        if (p.style == Kisses.BLOW) {
            blow(p, rightArm);
            return true;
        }
        if (p.hasPartner) {
            head.yRot = Mth.lerp(w, head.yRot, p.headYaw());
            head.xRot = Mth.lerp(w, head.xRot, p.lookPitch - p.lean() * Mth.DEG_TO_RAD);
            head.zRot = Mth.lerp(w, head.zRot, p.headRoll());
        }
        switch (p.style) {
            case Kisses.HUG:
                // straight forward past the partner's sides, slightly inward at the hands
                arm(rightArm, w, -1.45f, -0.12f, 0.08f);
                arm(leftArm, w, -1.45f, 0.12f, -0.08f);
                break;
            case Kisses.FACE_HOLD:
                if (p.initiator) {
                    arm(rightArm, w, -1.8f, -0.28f, 0f);
                    arm(leftArm, w, -1.8f, 0.28f, 0f);
                } else {
                    arm(rightArm, w, -0.6f, -0.35f, 0.1f);
                    arm(leftArm, w, -0.6f, 0.35f, -0.1f);
                }
                break;
            case Kisses.DIP:
                if (p.initiator) {
                    arm(rightArm, w, -1.15f, -0.65f, 0f);   // around the waist
                    arm(leftArm, w, -0.95f, 0.5f, 0f);
                } else {
                    arm(rightArm, w, -2.45f, -0.5f, 0f);    // around the neck
                    arm(leftArm, w, -2.45f, 0.5f, 0f);
                }
                break;
            case Kisses.SWEET:
                if (p.initiator) arm(rightArm, w, -1.0f, -0.6f, 0f);  // hand on the shoulder
                break;
            case Kisses.CHEEK:
            default:
                break;
        }
        return true;
    }

    /** Hand to the lips, then thrown forward. */
    private static void blow(KissAnim.Pose p, ModelPart arm) {
        float t = p.time;
        float w = p.weight;
        if (t < Kisses.BLOW_RELEASE) {
            float k = Mth.clamp(t / 5f, 0f, 1f);
            arm(arm, w * k, -2.0f, -0.75f, 0.2f);
        } else {
            float k = Mth.clamp((t - Kisses.BLOW_RELEASE) / 4f, 0f, 1f);
            float x = Mth.lerp(k, -2.0f, -1.55f);
            float y = Mth.lerp(k, -0.75f, 0.15f);
            arm(arm, w, x, y, 0f);
        }
    }

    private static void arm(ModelPart arm, float w, float x, float y, float z) {
        arm.xRot = Mth.lerp(w, arm.xRot, x);
        arm.yRot = Mth.lerp(w, arm.yRot, y);
        arm.zRot = Mth.lerp(w, arm.zRot, z);
    }
}
