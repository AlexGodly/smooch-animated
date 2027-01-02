package com.alexgodly.smoochanim.client;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

/** Poses worked out while the frame is being prepared, then used when the player is drawn. */
public final class KissRender {
    private static final Map<Integer, KissAnim.Pose> POSES = new HashMap<>();

    private KissRender() {}

    public static void extract(Entity entity, int id, float partialTick) {
        KissAnim.Pose p = null;
        if (entity instanceof Player player && !player.isSleeping() && !player.isFallFlying() && !player.isVisuallySwimming()) {
            p = KissAnim.pose(entity, partialTick);
        }
        if (p == null) POSES.remove(id);
        else POSES.put(id, p);
    }

    public static KissAnim.Pose get(int id) {
        return POSES.isEmpty() ? null : POSES.get(id);
    }

    /** Poses the limbs on top of the normal animation. Returns true if it changed anything. */
    public static boolean apply(KissAnim.Pose p, ModelPart head, ModelPart rightArm, ModelPart leftArm, ModelPart rightLeg, ModelPart leftLeg) {
        if (p == null) return false;
        KissPoses.Rig r = p.rig();
        float w = p.weight;
        // the head keeps looking at the partner, the rig adds to that
        float baseX = p.hasPartner ? p.lookPitch : head.xRot;
        set(head, w, add(baseX, r.headX), r.headY, r.headZ);
        set(rightArm, w, r.rArmX, r.rArmY, r.rArmZ);
        set(leftArm, w, r.lArmX, r.lArmY, r.lArmZ);
        if (!Float.isNaN(r.rLegX)) rightLeg.xRot = Mth.lerp(w, rightLeg.xRot, r.rLegX);
        if (!Float.isNaN(r.lLegX)) leftLeg.xRot = Mth.lerp(w, leftLeg.xRot, r.lLegX);
        return true;
    }

    private static float add(float base, float v) {
        return Float.isNaN(v) ? Float.NaN : base + v;
    }

    private static void set(ModelPart part, float w, float x, float y, float z) {
        if (!Float.isNaN(x)) part.xRot = Mth.lerp(w, part.xRot, x);
        if (!Float.isNaN(y)) part.yRot = Mth.lerp(w, part.yRot, y);
        if (!Float.isNaN(z)) part.zRot = Mth.lerp(w, part.zRot, z);
    }
}
