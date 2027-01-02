package com.alexgodly.smoochanim.client;

import com.alexgodly.smoochanim.Kisses;
import com.alexgodly.smoochanim.SmoochConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Who is kissing whom right now on this client, and how each body should be posed for it. */
public final class KissAnim {
    /** Ticks to ease into and out of a pose. */
    private static final float FADE = 8f;

    static final class Entry {
        int partner;
        int style;
        int variant;
        boolean initiator;
        long start;
        long end;
        boolean thrown;
    }

    private static final Map<Integer, Entry> ACTIVE = new HashMap<>();
    private static long ticks;

    private KissAnim() {}

    /** Called when the server says {@code player} kisses {@code partner} (partner -1: a blown kiss with nobody in front). */
    public static void start(int player, int partner, int packed, int duration) {
        int style = Kisses.style(packed), variant = Kisses.variant(packed);
        put(player, partner, style, variant, true, duration);
        if (partner >= 0 && style != Kisses.BLOW) put(partner, player, style, variant, false, duration);
    }

    private static void put(int id, int partner, int style, int variant, boolean initiator, int duration) {
        Entry e = ACTIVE.get(id);
        if (e != null && e.partner == partner && e.style == style && e.variant == variant && style != Kisses.BLOW && e.end + FADE > ticks) {
            e.end = Math.max(e.end, ticks + duration);   // still kissing: keep going
            return;
        }
        e = new Entry();
        e.partner = partner;
        e.style = style;
        e.variant = variant;
        e.initiator = initiator;
        e.start = ticks;
        e.end = ticks + duration;
        ACTIVE.put(id, e);
    }

    public static void clear() {
        ACTIVE.clear();
    }

    public static void tick(Minecraft mc) {
        ticks++;
        if (mc.level == null) {
            ACTIVE.clear();
            return;
        }
        for (Iterator<Map.Entry<Integer, Entry>> it = ACTIVE.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<Integer, Entry> me = it.next();
            Entry e = me.getValue();
            if (ticks > e.end + FADE) {
                it.remove();
                continue;
            }
            Entity self = mc.level.getEntity(me.getKey());
            if (self == null) continue;
            if (e.style != Kisses.BLOW && e.partner >= 0 && e.end > ticks) {
                // one of them walked away: stop the kiss
                Entity other = mc.level.getEntity(e.partner);
                if (other == null || other.distanceToSqr(self) > (SmoochConfig.get().reach + 1.5) * (SmoochConfig.get().reach + 1.5)) {
                    e.end = ticks;
                }
            }
            if (e.style == Kisses.BLOW) blowParticles(mc, self, e);
            else if (e.style == Kisses.TOGETHER && e.initiator && ticks - e.start == 9) heartRing(mc, self, e);
            else if (e.initiator && e.end > ticks && (ticks - e.start) % (e.style == Kisses.TOGETHER ? 4 : 9) == 4) floatingHeart(mc, self, e);
        }
        camera(mc);
    }

    /** Hearts that fly from the lips to the target after the kiss is thrown. */
    private static void blowParticles(Minecraft mc, Entity self, Entry e) {
        long t = ticks - e.start;
        if (t < Kisses.BLOW_RELEASE) return;
        Vec3 from = self.getEyePosition().add(self.getViewVector(1f).scale(0.4)).add(0, -0.15, 0);
        Entity target = e.partner >= 0 ? mc.level.getEntity(e.partner) : null;
        Vec3 to = target != null ? target.getEyePosition() : from.add(self.getViewVector(1f).scale(6));
        float travel = Kisses.BLOW_TICKS - Kisses.BLOW_RELEASE - 4;
        float p = Math.min(1f, (t - Kisses.BLOW_RELEASE) / travel);
        Vec3 at = from.lerp(to, p).add(0, Math.sin(p * Math.PI) * 0.5, 0);
        if (p < 1f) {
            mc.level.addParticle(ParticleTypes.HEART, at.x, at.y, at.z, 0, 0.0, 0);
            if ((t & 1) == 0) {
                mc.level.addParticle(ParticleTypes.HEART, at.x + (Math.random() - 0.5) * 0.4, at.y + (Math.random() - 0.5) * 0.3,
                        at.z + (Math.random() - 0.5) * 0.4, 0, 0.0, 0);
            }
        }
        if (p >= 1f && !e.thrown) {
            e.thrown = true;
            for (int i = 0; i < 4; i++) {
                mc.level.addParticle(ParticleTypes.HEART, to.x + (Math.random() - 0.5) * 0.6, to.y + Math.random() * 0.4,
                        to.z + (Math.random() - 0.5) * 0.6, 0, 0.05, 0);
            }
        }
    }

    /** Kissed at the same moment: a ring of hearts bursts out around both of them. */
    private static void heartRing(Minecraft mc, Entity self, Entry e) {
        Entity other = mc.level.getEntity(e.partner);
        if (other == null) return;
        Vec3 mid = self.position().add(other.position()).scale(0.5);
        for (int i = 0; i < 16; i++) {
            double a = i / 16.0 * Math.PI * 2;
            mc.level.addParticle(ParticleTypes.HEART, mid.x + Math.cos(a) * 1.1, mid.y + 1.0 + (i % 2) * 0.4, mid.z + Math.sin(a) * 1.1,
                    Math.cos(a) * 0.05, 0.03, Math.sin(a) * 0.05);
        }
        for (int i = 0; i < 6; i++) {
            mc.level.addParticle(ParticleTypes.HEART, mid.x + (Math.random() - 0.5) * 0.4, mid.y + 2.0 + i * 0.15, mid.z + (Math.random() - 0.5) * 0.4, 0, 0.06, 0);
        }
    }

    private static void floatingHeart(Minecraft mc, Entity self, Entry e) {
        Entity other = mc.level.getEntity(e.partner);
        if (other == null) return;
        Vec3 mid = self.getEyePosition().add(other.getEyePosition()).scale(0.5);
        mc.level.addParticle(ParticleTypes.HEART, mid.x + (Math.random() - 0.5) * 0.5, mid.y + 0.45 + Math.random() * 0.3,
                mid.z + (Math.random() - 0.5) * 0.5, 0, 0.02, 0);
    }

    /**
     * First person: turn your view gently toward your partner during the lead-in, then leave the mouse alone.
     * Skipped when you're standing almost inside each other, where the direction would jump around.
     */
    private static void camera(Minecraft mc) {
        Player me = mc.player;
        if (me == null || !SmoochConfig.get().smoothCamera) return;
        Entry e = ACTIVE.get(me.getId());
        if (e == null || e.style == Kisses.BLOW || e.partner < 0 || ticks > e.end) return;
        long age = ticks - e.start;
        if (age > 14) return;
        Entity other = mc.level.getEntity(e.partner);
        if (other == null) return;
        Vec3 d = other.getEyePosition().subtract(me.getEyePosition());
        double horiz = Math.sqrt(d.x * d.x + d.z * d.z);
        if (horiz < 0.45) return;
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90f;
        float pitch = (float) (-Mth.atan2(d.y, horiz) * Mth.RAD_TO_DEG);
        float k = 0.22f;
        float dy = Mth.wrapDegrees(yaw - me.getYRot());
        me.setYRot(me.getYRot() + Mth.clamp(dy * k, -12f, 12f));
        me.setXRot(Mth.clamp(me.getXRot() + Mth.clamp((pitch - me.getXRot()) * k, -8f, 8f), -60f, 60f));
        me.setYHeadRot(me.getYRot());
    }

    /** How a player's body is posed this frame, or null if they aren't kissing. */
    public static Pose pose(Entity self, float partialTick) {
        if (!SmoochConfig.get().showAnimations || ACTIVE.isEmpty()) return null;
        Entry e = ACTIVE.get(self.getId());
        if (e == null) return null;
        float now = ticks + partialTick;
        float in = (now - e.start) / FADE;
        float out = (e.end + FADE - now) / FADE;
        float w = smooth(Math.min(1f, Math.min(in, out)));
        if (w <= 0f) return null;

        Pose p = new Pose();
        p.weight = w;
        p.style = e.style;
        p.variant = e.variant;
        p.initiator = e.initiator;
        p.time = now - e.start;
        Entity other = e.partner >= 0 && self.level() != null ? self.level().getEntity(e.partner) : null;
        Minecraft mc = Minecraft.getInstance();
        // we're kissing this player and looking through our own eyes: pose them so it looks right from up close
        p.firstPersonPartner = other != null && other == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
        if (other != null) {
            Vec3 a = self.getPosition(partialTick);
            Vec3 b = other.getPosition(partialTick);
            Vec3 d = b.subtract(a);
            p.hasPartner = true;
            p.faceYaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90f;
            double horiz = Math.sqrt(d.x * d.x + d.z * d.z);
            double dy = (b.y + other.getEyeHeight()) - (a.y + self.getEyeHeight());
            p.lookPitch = (float) -Math.atan2(dy, Math.max(0.2, horiz));
            p.distance = (float) horiz;
        }
        return p;
    }

    private static float smooth(float x) {
        x = Mth.clamp(x, 0f, 1f);
        return x * x * (3f - 2f * x);
    }

    /** Everything the renderer needs to pose one player. Angles in degrees unless noted. */
    public static final class Pose {
        public float weight;
        public int style;
        public int variant;
        public boolean initiator;
        public float time;
        public boolean hasPartner;
        /** The viewer is this player's partner, in first person. */
        public boolean firstPersonPartner;
        /** World yaw that faces the partner. */
        public float faceYaw;
        /** Radians, head pitch that looks at the partner's eyes. */
        public float lookPitch;
        public float distance;

        private KissPoses.Rig rig;

        /** The body animation for this frame. */
        public KissPoses.Rig rig() {
            if (rig == null) rig = KissPoses.rig(style, variant, initiator, time, firstPersonPartner);
            return rig;
        }

        /** Blocks to slide toward the partner so the faces just meet (visual only). */
        public float closer() {
            if (!hasPartner || style == Kisses.BLOW) return 0f;
            // seen from your own eyes, they step in less so their face doesn't fill the screen
            float g = firstPersonPartner ? Math.max(gap(), 0.72f) + 0.12f : gap();
            return Mth.clamp((distance - g) / (firstPersonPartner ? 1f : 2f), 0f, 1.4f) * rig().step;
        }

        /** Distance between the two players' feet once they've stepped in. Heads are half a block deep and
         *  sit about 1.6 blocks up, so every degree of lean brings the faces closer. */
        private float gap() {
            switch (style) {
                case Kisses.SWEET: return 0.9f;
                case Kisses.HUG: return 0.78f;
                case Kisses.CHEEK: return 0.72f;
                case Kisses.DIP: return 0.68f;
                case Kisses.FACE_HOLD: return 0.86f;
                case Kisses.FOREHEAD: return 0.98f;
                case Kisses.TOGETHER: return 0.88f;
                default: return 0.9f;
            }
        }
    }
}
