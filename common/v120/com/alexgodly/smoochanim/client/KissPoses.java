package com.alexgodly.smoochanim.client;

import com.alexgodly.smoochanim.Kisses;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

/**
 * Keyframed body animation for every kiss. Each kiss has a lead-in (step closer, reach, lean, tilt),
 * then a hold that keeps moving (breathing, swaying, a squeeze), and fades back out when it ends.
 * Angles are radians like ModelPart, except lean/roll which are degrees for the renderer.
 */
public final class KissPoses {
    private KissPoses() {}

    /** One frame of the whole body. NaN means "leave that part as vanilla has it". */
    public static final class Rig {
        public float headX = Float.NaN, headY = Float.NaN, headZ = Float.NaN;
        public float rArmX = Float.NaN, rArmY = Float.NaN, rArmZ = Float.NaN;
        public float lArmX = Float.NaN, lArmY = Float.NaN, lArmZ = Float.NaN;
        public float rLegX = Float.NaN, lLegX = Float.NaN;
        /** Degrees: forward lean of the whole body (negative = back), and sideways roll. */
        public float lean, roll;
        /** Blocks: up/down bob of the whole body. */
        public float bob;
        /** 0..1: how far into the step toward the partner. */
        public float step = 1f;

        void head(float x, float y, float z) { headX = x; headY = y; headZ = z; }
        void right(float x, float y, float z) { rArmX = x; rArmY = y; rArmZ = z; }
        void left(float x, float y, float z) { lArmX = x; lArmY = y; lArmZ = z; }
    }

    /** Returns true if it changed anything. */
    public static boolean apply(Entity entity, float partialTick, ModelPart head, ModelPart rightArm, ModelPart leftArm,
                                ModelPart rightLeg, ModelPart leftLeg) {
        KissAnim.Pose p = KissAnim.pose(entity, partialTick);
        if (p == null) return false;
        Rig r = p.rig();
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

    // ---- easing ----

    /** 0 before a, 1 after b, eased in between. */
    static float e(float t, float a, float b) {
        float x = Mth.clamp((t - a) / (b - a), 0f, 1f);
        return x < 0.5f ? 4f * x * x * x : 1f - (float) Math.pow(-2f * x + 2f, 3) / 2f;
    }

    /** Like e() but overshoots a little before settling: a springy reach. */
    static float spring(float t, float a, float b) {
        float x = Mth.clamp((t - a) / (b - a), 0f, 1f);
        float c1 = 1.4f, c3 = c1 + 1f;
        return 1f + c3 * (float) Math.pow(x - 1f, 3) + c1 * (float) Math.pow(x - 1f, 2);
    }

    static float mix(float k, float a, float b) {
        return a + (b - a) * k;
    }

    /** Slow loop for the hold: phase in ticks. */
    static float wave(float t, float period, float phase) {
        return Mth.sin((t + phase) / period * Mth.TWO_PI);
    }

    // ---- the kisses ----

    static Rig rig(int style, int variant, boolean initiator, float t, boolean firstPerson) {
        Rig r = new Rig();
        float in = e(t, 0f, 8f);        // step in
        float reach = spring(t, 3f, 11f); // arms
        float hold = e(t, 8f, 14f);     // settled into the kiss
        float breathe = wave(t, 40f, 0f) * hold;
        float sway = wave(t, 56f, initiator ? 0f : 28f) * hold;
        r.step = in;
        int v = Math.floorMod(variant, Kisses.VARIANTS);
        switch (style) {
            case Kisses.SWEET:
                if (v == 1) sweetHands(r, initiator, t, in, reach, hold, breathe, sway);
                else if (v == 2) sweetSwitch(r, initiator, t, in, reach, hold, breathe);
                else sweet(r, initiator, t, in, reach, hold, breathe, sway);
                break;
            case Kisses.HUG:
                if (v == 1) hugLift(r, initiator, t, in, reach, hold, breathe, sway);
                else if (v == 2) hugShoulder(r, initiator, t, in, reach, hold, breathe, sway);
                else hug(r, initiator, t, in, reach, hold, breathe, sway);
                break;
            case Kisses.CHEEK:
                if (v == 1) cheekBoth(r, initiator, t, in, reach, hold, breathe);
                else if (v == 2) cheekSurprised(r, initiator, t, in, reach, hold, breathe);
                else cheek(r, initiator, t, in, reach, hold, breathe);
                break;
            case Kisses.DIP:
                if (v == 1) dipDramatic(r, initiator, t, in, reach, hold, breathe);
                else if (v == 2) dipSide(r, initiator, t, in, reach, hold, breathe);
                else dip(r, initiator, t, in, reach, hold, breathe);
                break;
            case Kisses.FACE_HOLD:
                if (v == 1) faceHoldWrists(r, initiator, t, in, reach, hold, breathe, sway);
                else if (v == 2) faceHoldForeheads(r, initiator, t, in, reach, hold, breathe);
                else faceHold(r, initiator, t, in, reach, hold, breathe, sway);
                break;
            case Kisses.FOREHEAD:
                if (v == 1) foreheadCradle(r, initiator, t, in, reach, hold, breathe);
                else forehead(r, initiator, t, in, reach, hold, breathe);
                break;
            case Kisses.TOGETHER:
                if (v == 1) togetherTiptoes(r, initiator, t, in, reach, hold, breathe);
                else together(r, initiator, t, in, reach, hold, breathe, sway);
                break;
            case Kisses.BLOW:
                if (v == 1) blowBoth(r, t);
                else if (v == 2) blowWave(r, t);
                else blow(r, t);
                break;
            default: break;
        }
        if (firstPerson) closeUp(r);
        return r;
    }

    /**
     * Seen through the partner's own eyes from a few inches away: arms that would go around the viewer's neck
     * would float over this player's head, and leaning back looks like falling away. Keep it all in view.
     */
    private static void closeUp(Rig r) {
        r.rArmX = lowArm(r.rArmX);
        r.lArmX = lowArm(r.lArmX);
        if (!Float.isNaN(r.rArmY)) r.rArmY *= 0.7f;
        if (!Float.isNaN(r.lArmY)) r.lArmY *= 0.7f;
        r.lean = Mth.clamp(r.lean, -2f, 4f);
        r.roll *= 0.3f;
        if (!Float.isNaN(r.headZ)) r.headZ *= 0.5f;
        if (!Float.isNaN(r.headX)) r.headX = Mth.clamp(r.headX, -0.15f, 0.2f);
        r.bob = Mth.clamp(r.bob, -0.03f, 0.05f);
    }

    private static float lowArm(float x) {
        return Float.isNaN(x) ? x : Math.max(x, -1.65f);
    }

    /** Lips meet, one hand comes up to the partner's cheek, the other one goes up on tiptoe with a foot pop. */
    private static void sweet(Rig r, boolean init, float t, float in, float reach, float hold, float breathe, float sway) {
        r.lean = mix(in, 0f, 7f) + breathe * 0.8f;
        r.roll = sway * 1.5f;
        r.head(0.06f * hold, 0f, (init ? 0.32f : -0.3f) * in + sway * 0.04f);
        if (init) {
            r.right(mix(reach, 0f, -1.25f) + breathe * 0.04f, mix(reach, 0f, -0.55f), 0.05f);
            r.left(mix(in, 0f, -0.25f), 0f, mix(in, 0f, -0.05f));
        } else {
            r.right(mix(reach, 0f, -0.55f), mix(reach, 0f, -0.3f), 0.05f);
            r.left(mix(reach, 0f, -0.55f), mix(reach, 0f, 0.3f), -0.05f);
            // foot pop
            r.lLegX = 0.75f * e(t, 7f, 13f) + 0.06f * breathe;
            r.bob = 0.04f * e(t, 6f, 12f);
        }
    }

    /** Arms wrap around each other and squeeze, rocking gently side to side. */
    private static void hug(Rig r, boolean init, float t, float in, float reach, float hold, float breathe, float sway) {
        float squeeze = 0.08f * Math.max(0f, wave(t, 24f, 6f)) * hold;
        r.lean = mix(in, 0f, 4f) + breathe * 0.6f;
        r.roll = sway * 4f;
        r.head(0.05f * hold, 0f, (init ? 0.24f : -0.24f) * in + sway * 0.06f);
        float hi = init ? -1.55f : -1.35f;   // one pair of arms over the shoulders, the other around the waist
        r.right(mix(reach, 0f, hi), mix(reach, 0f, -0.12f - squeeze), 0.1f);
        r.left(mix(reach, 0f, hi), mix(reach, 0f, 0.12f + squeeze), -0.1f);
    }

    /** A peck on the cheek: one leans in turning the head, the other turns aside with a shy shrug. */
    private static void cheek(Rig r, boolean init, float t, float in, float reach, float hold, float breathe) {
        float peck = e(t, 6f, 10f) - 0.6f * e(t, 16f, 22f);   // in for the peck, then back a little
        if (init) {
            r.lean = mix(peck, 0f, 10f) + breathe * 0.5f;
            r.head(0.1f * peck, 0.5f * in, 0.1f * peck);
            r.right(mix(reach, 0f, -0.4f), 0f, 0.05f);
            r.left(mix(reach, 0f, -0.4f), 0f, -0.05f);
        } else {
            r.lean = 1f;
            r.head(0.12f * hold, -0.55f * in, -0.15f * hold);
            // shy: shoulders up, hands together in front
            r.right(mix(reach, 0f, -0.7f), mix(reach, 0f, 0.45f), 0f);
            r.left(mix(reach, 0f, -0.7f), mix(reach, 0f, -0.45f), 0f);
            r.bob = 0.03f * hold;
        }
    }

    /** One lowers the other back in a slow dip, an arm around the waist; the other hangs on around the neck. */
    private static void dip(Rig r, boolean init, float t, float in, float reach, float hold, float breathe) {
        float dip = e(t, 5f, 16f);
        if (init) {
            r.lean = mix(dip, 0f, 16f) + breathe * 0.6f;
            r.head(0.1f * dip, 0f, 0.3f * in);
            r.right(mix(reach, 0f, -1.2f), mix(reach, 0f, -0.7f), 0f);   // around the waist
            r.left(mix(reach, 0f, -1.0f), mix(reach, 0f, 0.55f), 0f);    // supporting the back
            r.rLegX = -0.25f * dip;   // step forward into it
            r.lLegX = 0.2f * dip;
        } else {
            r.lean = mix(dip, 0f, -26f) - breathe * 0.8f;
            r.bob = -0.12f * dip;
            r.head(-0.15f * dip, 0f, -0.3f * in);
            r.right(mix(reach, 0f, -2.5f), mix(reach, 0f, -0.45f), 0f);  // around the neck
            r.left(mix(reach, 0f, -2.5f), mix(reach, 0f, 0.45f), 0f);
            r.lLegX = -0.65f * e(t, 8f, 15f);   // leg kicks up
        }
    }

    /** Both hands cup the partner's face; the partner rests their hands on the chest. */
    private static void faceHold(Rig r, boolean init, float t, float in, float reach, float hold, float breathe, float sway) {
        r.lean = mix(in, 0f, 6f) + breathe * 0.7f;
        r.roll = sway * 1.2f;
        r.head(0.04f * hold, 0f, (init ? 0.3f : -0.3f) * in);
        if (init) {
            float thumb = 0.03f * wave(t, 30f, 0f) * hold;   // thumbs stroke the cheeks
            r.right(mix(reach, 0f, -1.85f) + thumb, mix(reach, 0f, -0.3f), 0f);
            r.left(mix(reach, 0f, -1.85f) - thumb, mix(reach, 0f, 0.3f), 0f);
        } else {
            r.right(mix(reach, 0f, -0.75f), mix(reach, 0f, -0.4f), 0.1f);
            r.left(mix(reach, 0f, -0.75f), mix(reach, 0f, 0.4f), -0.1f);
            r.rLegX = 0.45f * e(t, 8f, 14f);
        }
    }

    /** Hands on the shoulders, a kiss pressed on the forehead; the other bows their head into it. */
    private static void forehead(Rig r, boolean init, float t, float in, float reach, float hold, float breathe) {
        if (init) {
            r.lean = mix(in, 0f, 1f) + breathe * 0.5f;
            r.bob = 0.06f * hold;   // stands up a little taller
            r.head(0.55f * hold, 0f, 0f);   // looks down at the forehead
            r.right(mix(reach, 0f, -1.5f), mix(reach, 0f, -0.35f), 0.05f);
            r.left(mix(reach, 0f, -1.5f), mix(reach, 0f, 0.35f), -0.05f);
        } else {
            r.lean = mix(in, 0f, 5f) + breathe * 0.4f;
            r.bob = -0.08f * hold;  // dips a little so the forehead meets the lips
            r.head(0.45f * hold, 0f, 0f);   // bows the head, eyes closed
            r.right(mix(reach, 0f, -0.9f), mix(reach, 0f, -0.3f), 0.05f);   // hands at the waist
            r.left(mix(reach, 0f, -0.9f), mix(reach, 0f, 0.3f), -0.05f);
        }
    }

    /** Both went for it at once: arms around neck and waist, swaying together, both on tiptoe. */
    private static void together(Rig r, boolean init, float t, float in, float reach, float hold, float breathe, float sway) {
        float rock = wave(t, 44f, 0f) * hold;   // same phase for both, so they sway as one
        r.lean = mix(in, 0f, 7f) + breathe * 0.8f;
        r.roll = rock * 4f * (init ? 1f : -1f);
        r.head(0.05f * hold, 0f, (init ? 0.34f : -0.34f) * in + rock * 0.05f);
        if (init) {
            r.right(mix(reach, 0f, -2.4f), mix(reach, 0f, -0.5f), 0f);   // around the neck
            r.left(mix(reach, 0f, -2.4f), mix(reach, 0f, 0.5f), 0f);
            r.rLegX = 0.55f * e(t, 9f, 15f);
        } else {
            r.right(mix(reach, 0f, -1.35f), mix(reach, 0f, -0.15f), 0.1f);  // around the waist
            r.left(mix(reach, 0f, -1.35f), mix(reach, 0f, 0.15f), -0.1f);
            r.lLegX = 0.55f * e(t, 11f, 17f);
        }
        r.bob = 0.03f * hold;
    }

    // ---- second and third versions ----

    /** Holding hands low between them, a slow kiss with a little double peck. */
    private static void sweetHands(Rig r, boolean init, float t, float in, float reach, float hold, float breathe, float sway) {
        float peck = e(t, 8f, 10f) - e(t, 12f, 14f) + e(t, 16f, 19f);   // kiss, tiny pull back, kiss again
        r.lean = mix(in, 0f, 4f) + 3f * peck + breathe * 0.6f;
        r.roll = sway;
        r.head(0.05f * hold, 0f, (init ? 0.26f : -0.26f) * in);
        // both hands reach forward and a little in, meeting the partner's
        r.right(mix(reach, 0f, -0.75f), mix(reach, 0f, 0.35f), 0f);
        r.left(mix(reach, 0f, -0.75f), mix(reach, 0f, -0.35f), 0f);
        if (!init) r.rLegX = 0.5f * e(t, 10f, 15f);
    }

    /** Kiss tilted one way, a breath apart, then tilted the other way, a hand on the partner's waist. */
    private static void sweetSwitch(Rig r, boolean init, float t, float in, float reach, float hold, float breathe) {
        float side = mix(e(t, 18f, 26f), 1f, -1f);
        float apart = e(t, 16f, 19f) - e(t, 22f, 26f);
        r.lean = mix(in, 0f, 7f) - 3f * apart + breathe * 0.6f;
        r.head(0.05f * hold, 0f, (init ? 0.34f : -0.34f) * side * in);
        if (init) {
            r.right(mix(reach, 0f, -1.1f), mix(reach, 0f, -0.45f), 0.05f);  // waist
            r.left(mix(reach, 0f, -1.45f), mix(reach, 0f, 0.4f), -0.05f);  // shoulder
        } else {
            r.right(mix(reach, 0f, -1.35f), mix(reach, 0f, -0.35f), 0.05f);
            r.left(mix(reach, 0f, -1.35f), mix(reach, 0f, 0.35f), -0.05f);
            r.lLegX = 0.6f * e(t, 8f, 13f);
        }
    }

    /** One lifts the other up off their feet, the other's legs swing back, both swaying. */
    private static void hugLift(Rig r, boolean init, float t, float in, float reach, float hold, float breathe, float sway) {
        float lift = e(t, 7f, 14f);
        r.roll = sway * 6f;
        if (init) {
            r.lean = mix(in, 0f, -6f * lift + 4f) + breathe * 0.5f;   // leans back a little to lift
            r.head(0.1f * hold, 0f, 0.25f * in);
            r.right(mix(reach, 0f, -1.05f), mix(reach, 0f, -0.55f), 0.05f);
            r.left(mix(reach, 0f, -1.05f), mix(reach, 0f, 0.55f), -0.05f);
        } else {
            r.lean = mix(in, 0f, 10f) + breathe;
            r.bob = 0.28f * lift;
            r.head(0.15f * hold, 0f, -0.25f * in);
            r.right(mix(reach, 0f, -2.3f), mix(reach, 0f, -0.45f), 0f);
            r.left(mix(reach, 0f, -2.3f), mix(reach, 0f, 0.45f), 0f);
            r.rLegX = 0.55f * lift + 0.08f * wave(t, 20f, 0f) * hold;   // kicking happily
            r.lLegX = 0.35f * lift - 0.08f * wave(t, 20f, 0f) * hold;
        }
    }

    /** A long cosy hug, one resting their cheek on the other's shoulder, rocking slowly. */
    private static void hugShoulder(Rig r, boolean init, float t, float in, float reach, float hold, float breathe, float sway) {
        r.roll = wave(t, 70f, 0f) * hold * 5f * (init ? 1f : -1f);
        r.lean = mix(in, 0f, init ? 5f : 9f) + breathe * 0.8f;
        if (init) {
            r.head(0.1f * hold, 0f, 0.2f * in);
            r.right(mix(reach, 0f, -1.25f), mix(reach, 0f, -0.35f), 0.05f);
            r.left(mix(reach, 0f, -1.25f), mix(reach, 0f, 0.35f), -0.05f);
        } else {
            r.head(0.35f * hold, 0.55f * hold, 0.3f * hold);   // head turned, resting on the shoulder
            r.right(mix(reach, 0f, -1.6f), mix(reach, 0f, -0.25f), 0.05f);
            r.left(mix(reach, 0f, -1.6f), mix(reach, 0f, 0.25f), -0.05f);
        }
    }

    /** A peck on one cheek, then the other. */
    private static void cheekBoth(Rig r, boolean init, float t, float in, float reach, float hold, float breathe) {
        float second = e(t, 14f, 20f);
        float peck = e(t, 5f, 9f) - e(t, 11f, 14f) + e(t, 18f, 22f);
        float side = mix(second, 1f, -1f);
        if (init) {
            r.lean = 9f * peck + breathe * 0.4f;
            r.head(0.08f * peck, 0.5f * side * in, 0.1f * side * peck);
            r.right(mix(reach, 0f, -1.0f), mix(reach, 0f, -0.3f), 0.05f);   // hands on the shoulders
            r.left(mix(reach, 0f, -1.0f), mix(reach, 0f, 0.3f), -0.05f);
        } else {
            r.lean = 1f;
            r.head(0.1f * hold, -0.5f * side * in, -0.1f * side * hold);
            r.right(mix(reach, 0f, -0.5f), 0f, 0.05f);
            r.left(mix(reach, 0f, -0.5f), 0f, -0.05f);
            r.bob = 0.02f * hold;
        }
    }

    /** A quick peck, and the other one's hands fly up to their face with a happy little hop. */
    private static void cheekSurprised(Rig r, boolean init, float t, float in, float reach, float hold, float breathe) {
        float peck = e(t, 5f, 8f) - e(t, 11f, 16f);
        float react = e(t, 9f, 13f);
        if (init) {
            r.lean = 11f * peck;
            r.head(0.1f * peck, 0.5f * in * (1f - 0.6f * react), 0.1f * peck);
            r.right(-0.2f * in, 0f, 0.05f);
            r.left(-0.2f * in, 0f, -0.05f);
            r.rLegX = 0.3f * peck;
        } else {
            r.lean = -3f * react + 2f;
            r.head(-0.1f * react, -0.4f * in * (1f - react), 0f);
            r.right(mix(react, 0f, -2.2f), mix(react, 0f, 0.5f), 0f);   // hands to the cheeks
            r.left(mix(react, 0f, -2.2f), mix(react, 0f, -0.5f), 0f);
            float hop = e(t, 10f, 12f) - e(t, 12f, 15f);
            r.bob = 0.18f * hop;
            r.lLegX = 0.4f * hop;
            r.rLegX = 0.4f * hop;
        }
    }

    /** A deep dramatic dip, the dipped one flinging one arm out to the side. */
    private static void dipDramatic(Rig r, boolean init, float t, float in, float reach, float hold, float breathe) {
        float dip = e(t, 4f, 18f);
        if (init) {
            r.lean = mix(dip, 0f, 20f) + breathe * 0.5f;
            r.head(0.15f * dip, 0f, 0.25f * in);
            r.right(mix(reach, 0f, -1.1f), mix(reach, 0f, -0.75f), 0f);
            r.left(mix(reach, 0f, -0.9f), mix(reach, 0f, 0.65f), 0f);
            r.rLegX = -0.35f * dip;
            r.lLegX = 0.3f * dip;
        } else {
            r.lean = mix(dip, 0f, -34f) - breathe;
            r.bob = -0.18f * dip;
            r.head(-0.25f * dip, 0f, -0.2f * in);
            r.right(mix(reach, 0f, -2.5f), mix(reach, 0f, -0.45f), 0f);   // around the neck
            r.left(mix(dip, 0f, -0.4f), 0f, mix(dip, 0f, -1.3f));        // flung out
            r.lLegX = -0.8f * e(t, 10f, 17f);
        }
    }

    /** A slow sideways dip, tilting over to one side together. */
    private static void dipSide(Rig r, boolean init, float t, float in, float reach, float hold, float breathe) {
        float dip = e(t, 6f, 18f);
        r.roll = (init ? 8f : 14f) * dip;
        if (init) {
            r.lean = mix(dip, 0f, 9f) + breathe * 0.5f;
            r.head(0.08f * dip, 0f, 0.35f * in);
            r.right(mix(reach, 0f, -1.15f), mix(reach, 0f, -0.6f), 0f);
            r.left(mix(reach, 0f, -1.4f), mix(reach, 0f, 0.5f), 0f);
        } else {
            r.lean = mix(dip, 0f, -14f) - breathe * 0.6f;
            r.bob = -0.06f * dip;
            r.head(-0.1f * dip, 0f, -0.35f * in);
            r.right(mix(reach, 0f, -2.4f), mix(reach, 0f, -0.4f), 0f);
            r.left(mix(reach, 0f, -1.2f), mix(reach, 0f, 0.3f), 0f);
            r.rLegX = -0.45f * e(t, 9f, 16f);
        }
    }

    /** Hands on the face, the other holding the wrists. */
    private static void faceHoldWrists(Rig r, boolean init, float t, float in, float reach, float hold, float breathe, float sway) {
        faceHold(r, init, t, in, reach, hold, breathe, sway);
        if (!init) {
            r.right(mix(reach, 0f, -1.45f), mix(reach, 0f, -0.15f), 0.1f);
            r.left(mix(reach, 0f, -1.45f), mix(reach, 0f, 0.15f), -0.1f);
            r.rLegX = Float.NaN;
        }
    }

    /** Foreheads touch first, a long look, then the kiss. */
    private static void faceHoldForeheads(Rig r, boolean init, float t, float in, float reach, float hold, float breathe) {
        float touch = e(t, 4f, 9f) - e(t, 18f, 23f);
        float kiss = e(t, 20f, 25f);
        r.lean = mix(in, 0f, 5f) + breathe * 0.6f;
        r.head(0.4f * touch - 0.02f * kiss, 0f, (init ? 0.3f : -0.3f) * kiss);
        if (init) {
            r.right(mix(reach, 0f, -1.85f), mix(reach, 0f, -0.3f), 0f);
            r.left(mix(reach, 0f, -1.85f), mix(reach, 0f, 0.3f), 0f);
        } else {
            r.right(mix(reach, 0f, -0.8f), mix(reach, 0f, -0.35f), 0.1f);
            r.left(mix(reach, 0f, -0.8f), mix(reach, 0f, 0.35f), -0.1f);
            r.lLegX = 0.5f * e(t, 21f, 27f);
        }
    }

    /** Both hands cradle the head for the forehead kiss; the other hugs the waist, cheek to chest. */
    private static void foreheadCradle(Rig r, boolean init, float t, float in, float reach, float hold, float breathe) {
        if (init) {
            r.lean = mix(in, 0f, 1f) + breathe * 0.4f;
            r.bob = 0.06f * hold;
            r.head(0.6f * hold, 0f, 0f);
            r.right(mix(reach, 0f, -2.0f), mix(reach, 0f, -0.45f), 0f);
            r.left(mix(reach, 0f, -2.0f), mix(reach, 0f, 0.45f), 0f);
        } else {
            r.lean = mix(in, 0f, 6f) + breathe * 0.5f;
            r.bob = -0.08f * hold;
            r.head(0.4f * hold, 0.3f * hold, 0.1f * hold);
            r.right(mix(reach, 0f, -1.2f), mix(reach, 0f, -0.2f), 0.1f);
            r.left(mix(reach, 0f, -1.2f), mix(reach, 0f, 0.2f), -0.1f);
        }
    }

    /** Both up on tiptoe, arms around each other's necks, swaying as one. */
    private static void togetherTiptoes(Rig r, boolean init, float t, float in, float reach, float hold, float breathe) {
        float rock = wave(t, 36f, 0f) * hold;
        r.lean = mix(in, 0f, 6f) + breathe * 0.8f;
        r.roll = rock * 3f * (init ? 1f : -1f);
        r.bob = 0.05f * hold;
        r.head(0.05f * hold, 0f, (init ? 0.32f : -0.32f) * in);
        r.right(mix(reach, 0f, -2.2f), mix(reach, 0f, -0.45f), 0f);
        r.left(mix(reach, 0f, -2.2f), mix(reach, 0f, 0.45f), 0f);
        r.rLegX = (init ? 0.5f : 0.2f) * e(t, 9f, 15f);
        r.lLegX = (init ? 0.2f : 0.5f) * e(t, 11f, 17f);
    }

    /** Both hands to the lips, then thrown open wide. */
    private static void blowBoth(Rig r, float t) {
        blow(r, t);
        r.lArmX = r.rArmX;
        r.lArmY = -r.rArmY;
        r.lArmZ = -r.rArmZ;
    }

    /** The usual blow, then a happy wave goodbye. */
    private static void blowWave(Rig r, float t) {
        blow(r, t);
        float wave = e(t, Kisses.BLOW_RELEASE + 6f, Kisses.BLOW_RELEASE + 9f) * (1f - e(t, Kisses.BLOW_TICKS - 4f, Kisses.BLOW_TICKS));
        if (wave > 0f) {
            r.rArmX = mix(wave, r.rArmX, -2.7f);
            r.rArmY = mix(wave, r.rArmY, 0f);
            r.rArmZ = mix(wave, r.rArmZ, 0.35f + 0.3f * wave(t, 6f, 0f));
        }
    }

    /**
     * Blow a kiss: right hand comes up to the lips, a little "mwah" with the head, then the hand
     * throws the kiss forward and opens out, the body following through, and settles back down.
     * The other hand rests on the hip.
     */
    private static void blow(Rig r, float t) {
        float up = e(t, 0f, 6f);
        float mwah = e(t, 7f, 10f) - e(t, 10f, 12f);
        float rel = Kisses.BLOW_RELEASE;
        float thr = e(t, rel - 1f, rel + 3f);
        float open = e(t, rel + 2f, rel + 8f);
        float down = e(t, Kisses.BLOW_TICKS - 12f, Kisses.BLOW_TICKS);
        // right arm: lips -> forward -> out to the side -> down
        float x = mix(up, 0f, -2.15f);
        float y = mix(up, 0f, -0.6f);
        float z = mix(up, 0f, 0.15f);
        x = mix(thr, x, -1.65f);
        y = mix(thr, y, 0.15f);
        z = mix(thr, z, 0f);
        x = mix(open, x, -1.35f);
        y = mix(open, y, 0.95f);
        z = mix(open, z, 0.6f);
        x = mix(down, x, 0f);
        y = mix(down, y, 0f);
        z = mix(down, z, 0f);
        r.right(x, y, z);
        // left hand on the hip
        float hip = e(t, 0f, 5f) * (1f - down);
        r.left(0.25f * hip, 0f, -0.45f * hip);
        // head: tilts into the hand, pulls back for the "mwah", then lifts to watch it fly
        r.head(mix(up, 0f, 0.18f) - 0.22f * mwah - 0.25f * thr * (1f - down), 0f, 0.12f * up * (1f - thr));
        r.lean = -3f * mwah + 8f * thr * (1f - open * 0.5f) * (1f - down);
        r.bob = 0.04f * (thr - open) ;
        r.step = 0f;
    }
}
