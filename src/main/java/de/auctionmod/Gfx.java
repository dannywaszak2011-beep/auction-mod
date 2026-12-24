package de.auctionmod;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Zeichenhilfen: Farbverlaeufe, abgerundete Karten, animierte Rahmen. */
public final class Gfx {
    public record Theme(int a, int b) {}

    public static final Theme AUCTION = new Theme(0xFFFFB800, 0xFFFF3D7F);
    public static final Theme GIVEAWAY = new Theme(0xFF8B5CF6, 0xFF06D6E0);
    public static final Theme GAMBLING = new Theme(0xFF10B981, 0xFFA855F7);
    public static final Theme BLUE = new Theme(0xFF3B82F6, 0xFF22D3EE);
    public static final Theme GREEN = new Theme(0xFF16A34A, 0xFF84CC16);
    public static final Theme RED = new Theme(0xFFDC2626, 0xFFFB7185);
    public static final Theme GRAY = new Theme(0xFF3F4657, 0xFF64748B);

    public static int mix(int from, int to, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int x = from >>> shift & 255, y = to >>> shift & 255;
            out |= Math.round(x + (y - x) * t) << shift;
        }
        return out;
    }

    public static int alpha(int color, int alpha) {
        return color & 0x00FFFFFF | alpha << 24;
    }

    /** 0..1..0, fuer Pulsieren und Schimmern */
    public static float wave(long periodMillis, float offset) {
        double t = (System.currentTimeMillis() % periodMillis) / (double) periodMillis + offset;
        return (float) (0.5 - 0.5 * Math.cos(t * Math.PI * 2));
    }

    /** Verlauf von links nach rechts */
    public static void across(GuiGraphics g, int x, int y, int w, int h, int left, int right) {
        for (int i = 0; i < w; i += 2) {
            g.fill(x + i, y, x + Math.min(w, i + 2), y + h, mix(left, right, i / (float) Math.max(1, w - 2)));
        }
    }

    private static int inset(int row, int h, int r) {
        int d = Math.min(row, h - 1 - row);
        if (d >= r) return 0;
        double y = r - d - 0.5;
        return (int) Math.round(r - Math.sqrt(r * r - y * y));
    }

    /** Rechteck mit runden Ecken und Verlauf von oben nach unten */
    public static void round(GuiGraphics g, int x, int y, int w, int h, int r, int top, int bottom) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int row = 0; row < h; row++) {
            int in = inset(row, h, r);
            g.fill(x + in, y + row, x + w - in, y + row + 1, mix(top, bottom, row / (float) Math.max(1, h - 1)));
        }
    }

    /** Duenner runder Rand */
    public static void outline(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        for (int row = 0; row < h; row++) {
            int in = inset(row, h, r);
            if (row == 0 || row == h - 1) {
                g.fill(x + in, y + row, x + w - in, y + row + 1, color);
                continue;
            }
            int next = inset(row < h / 2 ? row - 1 : row + 1, h, r);
            int len = Math.max(1, next - in);
            g.fill(x + in, y + row, x + in + len, y + row + 1, color);
            g.fill(x + w - in - len, y + row, x + w - in, y + row + 1, color);
        }
    }

    /** Glasfenster: durchscheinend, weicher Schatten, heller Rand */
    public static void card(GuiGraphics g, int x, int y, int w, int h, Theme theme) {
        outline(g, x - 1, y - 1, w + 2, h + 2, 9, 0x40000000);
        outline(g, x - 2, y - 2, w + 4, h + 4, 10, 0x20000000);
        round(g, x, y, w, h, 8, 0xD02A3145, 0xE00E111B);
        outline(g, x, y, w, h, 8, 0x55FFFFFF);
        // Farbiger Lichtstreifen oben
        for (int i = 10; i < w - 10; i += 2) {
            float t = i / (float) w;
            g.fill(x + i, y, x + Math.min(w - 10, i + 2), y + 1, mix(theme.a, theme.b, wave(3000, t)));
        }
    }

    /** Kopfzeile: heller Glanz und Farblinie */
    public static void header(GuiGraphics g, int x, int y, int w, int h, Theme theme) {
        g.fillGradient(x + 6, y + 1, x + w - 6, y + h - 2, 0x22FFFFFF, 0x05FFFFFF);
        across(g, x + 8, y + h - 1, w - 16, 1, alpha(theme.a, 0xD0), alpha(theme.b, 0xD0));
    }

    /** Inventarfach */
    public static void slot(GuiGraphics g, int x, int y, int size, int border) {
        round(g, x, y, size, size, 4, 0x30FFFFFF, 0x14FFFFFF);
        outline(g, x, y, size, size, 4, border);
    }

    public static String fit(Font font, String text, int max) {
        if (font.width(text) <= max) return text;
        return font.plainSubstrByWidth(text, max - font.width("...")) + "...";
    }
}
