package com.alexgodly.smoochanim.client;

/**
 * A small software painter for the kiss wheel. Shapes are filled at twice the final resolution and
 * averaged down, so edges come out smooth on every Minecraft version without any GPU code.
 */
public final class Canvas {
    private static final int SS = 2;

    public final int width, height;
    private final int sw, sh;
    /** Premultiplied ARGB, supersampled. */
    private final int[] px;

    /** Where the drawing coordinates land: canvas pixel = (x - originX) * scale. */
    private float originX, originY, scale = 1f;
    private float alpha = 1f;

    public Canvas(int width, int height) {
        this.width = Math.max(1, width);
        this.height = Math.max(1, height);
        this.sw = this.width * SS;
        this.sh = this.height * SS;
        this.px = new int[sw * sh];
    }

    /** Drawing coordinates from now on: (x, y) maps to canvas pixel ((x - ox) * scale, (y - oy) * scale). */
    public void view(float ox, float oy, float scale) {
        this.originX = ox;
        this.originY = oy;
        this.scale = scale;
    }

    public void alpha(float a) {
        this.alpha = a;
    }

    public void tri(float x0, float y0, float x1, float y1, float x2, float y2, int argb) {
        int a = Math.round(((argb >>> 24) & 255) * alpha);
        if (a <= 0) return;
        float k = scale * SS;
        float ax = (x0 - originX) * k, ay = (y0 - originY) * k;
        float bx = (x1 - originX) * k, by = (y1 - originY) * k;
        float cx = (x2 - originX) * k, cy = (y2 - originY) * k;
        float area = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
        if (area == 0f) return;
        if (area < 0f) {   // make it counter-clockwise
            float tx = bx, ty = by;
            bx = cx; by = cy;
            cx = tx; cy = ty;
        }
        int minX = Math.max(0, (int) Math.floor(Math.min(ax, Math.min(bx, cx))));
        int maxX = Math.min(sw - 1, (int) Math.ceil(Math.max(ax, Math.max(bx, cx))));
        int minY = Math.max(0, (int) Math.floor(Math.min(ay, Math.min(by, cy))));
        int maxY = Math.min(sh - 1, (int) Math.ceil(Math.max(ay, Math.max(by, cy))));
        if (minX > maxX || minY > maxY) return;

        int r = (argb >> 16) & 255, g = (argb >> 8) & 255, b = argb & 255;
        int pr = r * a / 255, pg = g * a / 255, pb = b * a / 255;
        int inv = 255 - a;
        for (int y = minY; y <= maxY; y++) {
            float py = y + 0.5f;
            int row = y * sw;
            for (int x = minX; x <= maxX; x++) {
                float pxf = x + 0.5f;
                if ((bx - ax) * (py - ay) - (by - ay) * (pxf - ax) < 0f) continue;
                if ((cx - bx) * (py - by) - (cy - by) * (pxf - bx) < 0f) continue;
                if ((ax - cx) * (py - cy) - (ay - cy) * (pxf - cx) < 0f) continue;
                int d = px[row + x];
                int da = (d >>> 24) & 255, dr = (d >> 16) & 255, dg = (d >> 8) & 255, db = d & 255;
                int oa = a + da * inv / 255;
                int or = pr + dr * inv / 255, og = pg + dg * inv / 255, ob = pb + db * inv / 255;
                px[row + x] = (oa << 24) | (or << 16) | (og << 8) | ob;
            }
        }
    }

    /** A piece of a ring between two angles (radians, 0 at the top, clockwise), colors blend from inside to outside. */
    public void ring(float cx, float cy, float r0, float r1, float a0, float a1, int cIn, int cOut) {
        int steps = Math.max(2, (int) ((a1 - a0) / 0.03f));
        for (int s = 0; s < steps; s++) {
            float t0 = a0 + (a1 - a0) * s / steps;
            float t1 = a0 + (a1 - a0) * (s + 1) / steps;
            float sin0 = (float) Math.sin(t0), cos0 = (float) Math.cos(t0);
            float sin1 = (float) Math.sin(t1), cos1 = (float) Math.cos(t1);
            float x00 = cx + sin0 * r0, y00 = cy - cos0 * r0;
            float x01 = cx + sin0 * r1, y01 = cy - cos0 * r1;
            float x10 = cx + sin1 * r0, y10 = cy - cos1 * r0;
            float x11 = cx + sin1 * r1, y11 = cy - cos1 * r1;
            if (cIn == cOut) {
                tri(x00, y00, x11, y11, x01, y01, cIn);
                tri(x00, y00, x10, y10, x11, y11, cIn);
            } else {
                // a radial blend in a few bands
                int bands = 14;
                for (int k = 0; k < bands; k++) {
                    float f0 = (float) k / bands, f1 = (float) (k + 1) / bands;
                    float ra = r0 + (r1 - r0) * f0, rb = r0 + (r1 - r0) * f1;
                    int c = lerpColor(cIn, cOut, (f0 + f1) / 2f);
                    tri(cx + sin0 * ra, cy - cos0 * ra, cx + sin1 * rb, cy - cos1 * rb, cx + sin0 * rb, cy - cos0 * rb, c);
                    tri(cx + sin0 * ra, cy - cos0 * ra, cx + sin1 * ra, cy - cos1 * ra, cx + sin1 * rb, cy - cos1 * rb, c);
                }
            }
        }
    }

    static int lerpColor(int a, int b, float t) {
        int aa = (a >>> 24) & 255, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = (b >>> 24) & 255, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return (Math.round(aa + (ba - aa) * t) << 24) | (Math.round(ar + (br - ar) * t) << 16)
                | (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
    }

    /** The finished picture, straight (not premultiplied) ARGB, width * height. */
    public int[] pixels() {
        int[] out = new int[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int sa = 0, sr = 0, sg = 0, sb = 0;
                for (int j = 0; j < SS; j++) {
                    int row = (y * SS + j) * sw + x * SS;
                    for (int i = 0; i < SS; i++) {
                        int c = px[row + i];
                        sa += (c >>> 24) & 255;
                        sr += (c >> 16) & 255;
                        sg += (c >> 8) & 255;
                        sb += c & 255;
                    }
                }
                if (sa == 0) continue;
                int n = SS * SS;
                int a = sa / n;
                int r = Math.min(255, sr * 255 / sa), g = Math.min(255, sg * 255 / sa), b = Math.min(255, sb * 255 / sa);
                out[y * width + x] = (a << 24) | (r << 16) | (g << 8) | b;
            }
        }
        return out;
    }
}
