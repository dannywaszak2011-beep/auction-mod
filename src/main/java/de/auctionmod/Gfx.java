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

    /** Karte mit abgerundeten Ecken, Verlauf und wanderndem Farbrahmen */
    public static void card(GuiGraphics g, int x, int y, int w, int h, Theme theme) {
        g.fill(x + 1, y + h + 1, x + w + 2, y + h + 3, 0x50000000);
        g.fill(x + w + 1, y + 2, x + w + 3, y + h + 1, 0x50000000);
        g.fillGradient(x, y, x + w, y + h, 0xF2171B2E, 0xF20B0D16);
        for (int i = 1; i < w - 1; i += 2) {
            float t = i / (float) w;
            int end = x + Math.min(w - 1, i + 2);
            g.fill(x + i, y - 1, end, y, mix(theme.a, theme.b, wave(3000, t)));
            g.fill(x + i, y + h, end, y + h + 1, mix(theme.a, theme.b, wave(3000, t + 0.5f)));
        }
        g.fillGradient(x - 1, y + 1, x, y + h - 1, theme.a, theme.b);
        g.fillGradient(x + w, y + 1, x + w + 1, y + h - 1, theme.b, theme.a);
        g.fill(x, y, x + 1, y + 1, theme.a);
        g.fill(x + w - 1, y, x + w, y + 1, theme.b);
        g.fill(x, y + h - 1, x + 1, y + h, theme.b);
        g.fill(x + w - 1, y + h - 1, x + w, y + h, theme.a);
    }

    /** Farbige Kopfzeile mit Glanz */
    public static void header(GuiGraphics g, int x, int y, int w, int h, Theme theme) {
        across(g, x, y, w, h, theme.a, theme.b);
        g.fillGradient(x, y, x + w, y + h, 0x38FFFFFF, 0x40000000);
        int shine = (int) (System.currentTimeMillis() % 3500 / 3500f * (w + 120)) - 60;
        for (int i = 0; i < 24; i++) {
            int sx = x + shine + i;
            if (sx >= x && sx < x + w) g.fill(sx, y, sx + 1, y + h, alpha(0xFFFFFF, 48 - Math.abs(i - 12) * 4));
        }
    }

    /** Inventarfach */
    public static void slot(GuiGraphics g, int x, int y, int size, int border) {
        g.fill(x, y, x + size, y + size, border);
        g.fillGradient(x + 1, y + 1, x + size - 1, y + size - 1, 0xFF252A3D, 0xFF151827);
    }

    public static String fit(Font font, String text, int max) {
        if (font.width(text) <= max) return text;
        return font.plainSubstrByWidth(text, max - font.width("...")) + "...";
    }
}
