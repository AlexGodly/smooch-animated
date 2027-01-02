package com.alexgodly.smoochanim.client;

/** The little bit of math the animations need, so it doesn't depend on the game's helpers. */
public final class M {
    public static final float RAD_TO_DEG = (float) (180.0 / Math.PI);

    private M() {}

    public static float lerp(float t, float a, float b) {
        return a + (b - a) * t;
    }

    public static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : Math.min(v, hi);
    }

    public static float wrapDegrees(float deg) {
        float d = deg % 360f;
        if (d >= 180f) d -= 360f;
        if (d < -180f) d += 360f;
        return d;
    }

    public static double atan2(double y, double x) {
        return Math.atan2(y, x);
    }
}
