package com.alexgodly.smoochanim;

/** The kiss animations. Ids are sent over the network, so keep the order. */
public final class Kisses {
    public static final int SWEET = 0;
    public static final int HUG = 1;
    public static final int CHEEK = 2;
    public static final int DIP = 3;
    public static final int FACE_HOLD = 4;
    public static final int FOREHEAD = 5;
    /** Number of kisses you can pick from (random, favorite, own keys). */
    public static final int COUNT = 6;
    public static final int BLOW = 6;
    /** Both players kissed each other at the same moment. Can't be picked; it just happens. */
    public static final int TOGETHER = 7;

    public static final String[] KEYS = {"sweet", "hug", "cheek", "dip", "face_hold", "forehead", "blow", "together"};

    /** How long the blow kiss plays, in ticks. */
    public static final int BLOW_TICKS = 36;
    /** Tick of the blow kiss when the hand throws the kiss. */
    public static final int BLOW_RELEASE = 13;
    /** Each kiss has this many versions, picked at random. */
    public static final int VARIANTS = 3;

    /** Style and version in one number, for the animation packet. */
    public static int pack(int style, int variant) {
        return style | (variant << 4);
    }

    public static int style(int packed) {
        return packed & 15;
    }

    public static int variant(int packed) {
        return (packed >> 4) & 15;
    }

    /** Ticks two kisses may be apart and still count as kissing at the same time. */
    public static final int TOGETHER_WINDOW = 12;

    private Kisses() {}

    public static boolean valid(int style) {
        return style >= 0 && style < COUNT;
    }
}
