package com.alexgodly.smoochanim;

/** The kiss animations. Ids are sent over the network, so keep the order. */
public final class Kisses {
    public static final int SWEET = 0;
    public static final int HUG = 1;
    public static final int CHEEK = 2;
    public static final int DIP = 3;
    public static final int FACE_HOLD = 4;
    /** Number of kisses you can pick from (random, favorite, own keys). */
    public static final int COUNT = 5;
    public static final int BLOW = 5;

    public static final String[] KEYS = {"sweet", "hug", "cheek", "dip", "face_hold", "blow"};

    /** How long the blow kiss plays, in ticks. */
    public static final int BLOW_TICKS = 30;
    /** Tick of the blow kiss when the hand throws the kiss. */
    public static final int BLOW_RELEASE = 11;

    private Kisses() {}

    public static boolean valid(int style) {
        return style >= 0 && style < COUNT;
    }
}
