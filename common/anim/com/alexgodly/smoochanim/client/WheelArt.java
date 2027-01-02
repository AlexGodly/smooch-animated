package com.alexgodly.smoochanim.client;

import com.alexgodly.smoochanim.Kisses;

/**
 * Paints the kiss wheel into images: one with every petal as it normally looks, and one per petal for when
 * the mouse points at it. The screen shows these as textures and writes the names on top.
 */
public final class WheelArt {
    /** What each slice does: -1 random kiss, 0..COUNT-1 that kiss, BLOW blow a kiss. */
    public static final int[] SLICES = {-1, Kisses.SWEET, Kisses.HUG, Kisses.CHEEK, Kisses.DIP, Kisses.FACE_HOLD, Kisses.FOREHEAD, Kisses.BLOW};
    public static final String[] NAMES = {"Surprise me", "Sweet kiss", "Hug kiss", "Cheek kiss", "Dip kiss", "Face hold", "Forehead kiss", "Blow a kiss"};
    public static final String[] TIPS = {"A random kiss", "Lips meet, on tiptoe", "Arms around each other", "A peck on the cheek",
            "Lower them back slowly", "Hands on their face", "A kiss on the forehead", "Send one from afar"};

    public static final float HOT_GROW = 1.07f;
    private static final float GAP = 0.03f;

    // colors (ARGB)
    private static final int PETAL = 0xC8451A35;
    private static final int PETAL_IN = 0xC8652A4A;
    private static final int PETAL_EDGE = 0xE0FFB7CF;
    private static final int PETAL_HOT = 0xF0FF5C93;
    private static final int PETAL_HOT_IN = 0xF0FF8FB4;
    private static final int PETAL_OFF = 0x90302028;
    private static final int CENTER = 0xFFFFF0F5;
    private static final int CENTER_RING = 0xFFFF7AA2;

    /** One image, placed at (x, y) pixels from the wheel's top-left corner. */
    public static final class Layer {
        public final int x, y, w, h;
        public final int[] argb;

        Layer(int x, int y, int w, int h, int[] argb) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.argb = argb;
        }
    }

    public static final class Art {
        /** Pixels per GUI unit, and the wheel's size in GUI units (it's a square around the centre). */
        public final float px;
        public final float half;
        public final Layer base;
        public final Layer[] hot;
        public final long key;

        Art(float px, float half, Layer base, Layer[] hot, long key) {
            this.px = px;
            this.half = half;
            this.base = base;
            this.hot = hot;
            this.key = key;
        }
    }

    private WheelArt() {}

    public static float inner(float outer) {
        return outer * 0.4f;
    }

    /** Something that identifies a wheel so it's only painted again when it changes. */
    public static long key(float outer, float px, boolean[] on) {
        long k = Math.round(outer * 16) * 31L + Math.round(px * 16);
        for (boolean b : on) k = k * 2 + (b ? 1 : 0);
        return k;
    }

    /** Paints the wheel for an outer radius in GUI units and a number of screen pixels per GUI unit. */
    public static Art build(float outer, float px, boolean[] on) {
        float inner = inner(outer);
        // whole pixels from the centre to the edge, so the texture lines up with the screen
        int halfPx = (int) Math.ceil((outer * HOT_GROW + 2f) * px);
        float half = halfPx / px;
        int size = halfPx * 2;
        int n = SLICES.length;

        Canvas base = new Canvas(size, size);
        base.view(-half, -half, px);
        for (int i = 0; i < n; i++) {
            float a0 = (float) (Math.PI * 2 * (i - 0.5) / n) + GAP;
            float a1 = (float) (Math.PI * 2 * (i + 0.5) / n) - GAP;
            base.ring(0, 0, inner, outer, a0, a1, on[i] ? PETAL_IN : PETAL_OFF, on[i] ? PETAL : PETAL_OFF);
            base.ring(0, 0, outer - 1.5f, outer, a0, a1, PETAL_EDGE, PETAL_EDGE);
            icon(base, i, outer, inner, false, on[i]);
        }
        base.ring(0, 0, 0, inner - 4, 0, (float) Math.PI * 2, CENTER, CENTER);
        base.ring(0, 0, inner - 4, inner - 2, 0, (float) Math.PI * 2, CENTER_RING, CENTER_RING);
        WheelIcons.heart(base, 0, -13, inner * 0.16f, 0xFFFF5C93);
        Layer baseLayer = new Layer(0, 0, size, size, base.pixels());

        Layer[] hot = new Layer[n];
        float ro = outer * HOT_GROW;
        for (int i = 0; i < n; i++) {
            float a0 = (float) (Math.PI * 2 * (i - 0.5) / n) + GAP;
            float a1 = (float) (Math.PI * 2 * (i + 0.5) / n) - GAP;
            // the petal's bounding box
            float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
            for (int s = 0; s <= 16; s++) {
                float t = a0 + (a1 - a0) * s / 16f;
                for (float r : new float[]{inner, ro}) {
                    float x = (float) Math.sin(t) * r, y = -(float) Math.cos(t) * r;
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
            int x0 = Math.max(0, (int) Math.floor((minX + half) * px) - 2);
            int y0 = Math.max(0, (int) Math.floor((minY + half) * px) - 2);
            int x1 = Math.min(size, (int) Math.ceil((maxX + half) * px) + 2);
            int y1 = Math.min(size, (int) Math.ceil((maxY + half) * px) + 2);
            Canvas c = new Canvas(x1 - x0, y1 - y0);
            c.view(-half + x0 / px, -half + y0 / px, px);
            c.ring(0, 0, inner, ro, a0, a1, on[i] ? PETAL_HOT_IN : PETAL_OFF, on[i] ? PETAL_HOT : PETAL_OFF);
            c.ring(0, 0, ro - 1.5f, ro, a0, a1, PETAL_EDGE, PETAL_EDGE);
            icon(c, i, outer, inner, true, on[i]);
            hot[i] = new Layer(x0, y0, c.width, c.height, c.pixels());
        }
        return new Art(px, half, baseLayer, hot, key(outer, px, on));
    }

    private static void icon(Canvas c, int i, float outer, float inner, boolean hot, boolean on) {
        double a = Math.PI * 2 * i / SLICES.length;
        float band = outer - inner;
        float r = (inner + band * 0.52f) * (hot ? HOT_GROW : 1f);
        float x = (float) Math.sin(a) * r, y = -(float) Math.cos(a) * r;
        float size = band * (hot ? 0.2f : 0.17f);
        WheelIcons.draw(c, i, x, y - size * 0.55f, size, on ? 1f : 0.35f);
    }

    /** Centre of slice i's name, in GUI units from the wheel centre. */
    public static float[] labelAt(int i, float outer, boolean hot) {
        float inner = inner(outer);
        float band = outer - inner;
        double a = Math.PI * 2 * i / SLICES.length;
        float r = (inner + band * 0.52f) * (hot ? HOT_GROW : 1f);
        float size = band * (hot ? 0.2f : 0.17f);
        float x = (float) Math.sin(a) * r, y = -(float) Math.cos(a) * r;
        return new float[]{x, y + size * 0.9f + 3, (float) (r * Math.PI * 2 / SLICES.length) * 0.7f};
    }

    /** Which slice the mouse points at, or -1 in the middle. dx, dy in GUI units from the centre. */
    public static int hovered(double dx, double dy, float outer) {
        float inner = inner(outer);
        if (dx * dx + dy * dy <= inner * inner * 0.5) return -1;
        int n = SLICES.length;
        double a = Math.atan2(dx, -dy);   // 0 at the top, clockwise
        if (a < 0) a += Math.PI * 2;
        return (int) Math.floor((a + Math.PI / n) / (Math.PI * 2 / n)) % n;
    }
}
