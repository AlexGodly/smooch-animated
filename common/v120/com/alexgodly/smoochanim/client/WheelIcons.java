package com.alexgodly.smoochanim.client;

import net.minecraft.client.gui.GuiGraphics;

/** Small pixel icons for the kiss wheel, drawn with rectangles. */
final class WheelIcons {
    private WheelIcons() {}

    // . empty  R red  P pink  L light pink  W white  S skin  s skin shade  B brown  D dark  Y gold
    private static final String[][] ICONS = {
            { // surprise me: a heart with a question mark
                    "..RR....RR..",
                    ".RRRR..RRRR.",
                    "RRRWWWWRRRRR",
                    "RRWWRRWWRRRR",
                    "RRRRRRWWRRRR",
                    ".RRRRWWRRRR.",
                    "..RRRWWRRR..",
                    "...RRRRRR...",
                    "....RWWR....",
                    ".....RR.....",
                    "............",
                    "............"},
            { // sweet kiss: lips
                    "............",
                    "............",
                    "...RR..RR...",
                    "..RPPRRPPR..",
                    ".RPPPPPPPPR.",
                    "RRRRRRRRRRRR",
                    ".RDDDDDDDDR.",
                    ".RRPPPPPPRR.",
                    "..RRPPPPRR..",
                    "...RRRRRR...",
                    "............",
                    "............"},
            { // hug: two hearts leaning together
                    "............",
                    ".PP.PP......",
                    "PPPPPPP.RR.RR",
                    "PPPPPPPRRRRRR",
                    ".PPPPPRRRRRRR",
                    "..PPPRRRRRRR.",
                    "...PRRRRRRR..",
                    "....RRRRRR...",
                    ".....RRRR....",
                    "......RR.....",
                    "............",
                    "............"},
            { // cheek: a smiling face with a kiss mark
                    "...SSSSSS...",
                    "..SSSSSSSS..",
                    ".SSDSSSSDSS.",
                    ".SSSSSSSSSS.",
                    ".SSSSSSSRRS.",
                    ".SLSSSSSRRS.",
                    ".SSSDDDDSSS.",
                    "..SSSSSSSS..",
                    "...SSSSSS...",
                    "............",
                    "............",
                    "............"},
            { // dip: a swooping arrow under a heart
                    "........RR..",
                    ".......RRRR.",
                    "........RR..",
                    "............",
                    "W..........W",
                    "WW........WW",
                    ".WW......WW.",
                    "..WWW..WWW..",
                    "....WWWW....",
                    "......W.....",
                    ".....WWW....",
                    "............"},
            { // face hold: two hands around a face
                    "............",
                    "....SSSS....",
                    "L..SSSSSS..L",
                    "LL.SDSSDS.LL",
                    "LL.SSSSSS.LL",
                    "LL.SSRRSS.LL",
                    "LL..SSSS..LL",
                    ".L........L.",
                    "............",
                    "............",
                    "............",
                    "............"},
            { // forehead: a head with a kiss mark on top
                    "....RR.RR...",
                    "....RRRRR...",
                    ".....RRR....",
                    "...BBBBBB...",
                    "..BSSSSSSB..",
                    "..SSDSSDSS..",
                    "..SSSSSSSS..",
                    "..SSSDDSSS..",
                    "...SSSSSS...",
                    "............",
                    "............",
                    "............"},
            { // blow a kiss: hand and flying hearts
                    "........R.R.",
                    "........RRR.",
                    ".....R.R.R..",
                    ".....RRR....",
                    "......R.....",
                    "SS..........",
                    "SSSS........",
                    "SSSSSS......",
                    "SSSSSSs.....",
                    ".SSSSs......",
                    "..SSs.......",
                    "............"},
    };

    private static int color(char c) {
        switch (c) {
            case 'R': return 0xFFE8325F;
            case 'P': return 0xFFFF86A8;
            case 'L': return 0xFFFFC4D6;
            case 'W': return 0xFFFFFFFF;
            case 'S': return 0xFFF2C4A0;
            case 's': return 0xFFD9A07A;
            case 'B': return 0xFF8A5432;
            case 'D': return 0xFF5A2A3A;
            case 'Y': return 0xFFF2C94C;
            default: return 0;
        }
    }

    /** Icon i centred on (cx, cy), each pixel scale x scale, faded by alpha 0..1. */
    static void draw(GuiGraphics g, int i, int cx, int cy, int scale, float alpha) {
        String[] rows = ICONS[i];
        int w = 0;
        for (String r : rows) w = Math.max(w, r.length());
        int x0 = cx - w * scale / 2, y0 = cy - rows.length * scale / 2;
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                int c = color(rows[y].charAt(x));
                if (c == 0) continue;
                int a = (int) (((c >>> 24) & 255) * alpha);
                c = (a << 24) | (c & 0xFFFFFF);
                g.fill(x0 + x * scale, y0 + y * scale, x0 + (x + 1) * scale, y0 + (y + 1) * scale, c);
            }
        }
    }

    private static final String[] HEART = {
            ".XX.XX.",
            "XXXXXXX",
            "XXXXXXX",
            ".XXXXX.",
            "..XXX..",
            "...X..."};

    static void heart(GuiGraphics g, int cx, int cy, int scale, int color) {
        int x0 = cx - 7 * scale / 2, y0 = cy - 6 * scale / 2;
        for (int y = 0; y < HEART.length; y++)
            for (int x = 0; x < 7; x++)
                if (HEART[y].charAt(x) == 'X') g.fill(x0 + x * scale, y0 + y * scale, x0 + (x + 1) * scale, y0 + (y + 1) * scale, color);
    }
}
