package de.auctionmod;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public final class Hud {
    static final int MARGIN = 6;

    record Row(String badge, String name, String value, int color) {}

    /** progress < 0 blendet den Balken aus, winner == null das Ergebnisfeld */
    record View(Gfx.Theme theme, String title, String badge, float progress, ItemStack item, String itemName,
                String subtitle, String info, List<Row> rows, String winner, String winnerInfo,
                boolean hurry, boolean extended) {}

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Event e = Event.current;
        // Beim Verschieben zeichnet das Menue selbst die Vorschau
        if (Minecraft.getInstance().screen instanceof PositionScreen) return;
        boolean event = e != null && !e.cancelled;
        // Vorrang: frisches Gambling-Ergebnis, dann laufende Runde, dann Bot, dann altes Ergebnis
        if (Gamble.showing() || Gamble.recording && !Event.running()) draw(g, gambleView());
        else if (event) draw(g, view(e));
    }

    private static int medal(int place) {
        return switch (place) {
            case 0 -> 0xFFFFC531;
            case 1 -> 0xFFCBD5E1;
            case 2 -> 0xFFD98A4E;
            default -> 0xFF64748B;
        };
    }

    static View view(Event e) {
        List<Row> rows = new ArrayList<>();
        String info;
        String winnerInfo = "";
        String winner = null;
        if (e.auction) {
            // Nur Gebote ab dem Mindestangebot anzeigen
            var top = e.bids.entrySet().stream()
                    .filter(b -> b.getValue().compareTo(e.minBid) >= 0)
                    .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                    .limit(5)
                    .toList();
            for (int i = 0; i < top.size(); i++) {
                rows.add(new Row(String.valueOf(i + 1), top.get(i).getKey(),
                        "$" + Parser.display(top.get(i).getValue()), medal(i)));
            }
            info = "Mindestangebot: $" + Parser.display(e.minBid);
            if (e.finished) {
                winner = e.winner == null ? "Kein Gewinner" : e.winner;
                if (e.winner != null) winnerInfo = "$" + Parser.display(e.bids.get(e.winner));
            }
        } else {
            int size = e.players.size();
            for (int i = size - 1; i >= Math.max(0, size - 5); i--) {
                rows.add(new Row(String.valueOf(i + 1), e.players.get(i), "dabei", 0xFF8B5CF6));
            }
            info = "Teilnehmer: " + size + (e.keyword.isEmpty() ? "" : "  |  Wort: " + e.keyword);
            if (e.finished) {
                if (e.rolling()) {
                    winner = e.players.get((int) (System.currentTimeMillis() / 90 % size));
                    winnerInfo = "wird ausgelost...";
                } else {
                    winner = e.winner == null ? "Kein Gewinner" : e.winner;
                    if (e.winner != null) winnerInfo = "aus " + size + " Teilnehmern";
                }
            }
        }
        long s = e.secondsLeft();
        return new View(e.auction ? Gfx.AUCTION : Gfx.GIVEAWAY, e.auction ? "AUKTION" : "GIVEAWAY",
                e.finished ? "ENDE" : String.format("%d:%02d", s / 60, s % 60),
                e.finished ? 0 : e.progress(), e.item, e.itemName(),
                e.auction ? "wird versteigert" : "wird verlost", info, rows, winner, winnerInfo,
                !e.finished && s <= 10, e.justExtended());
    }

    static View gambleView() {
        List<Row> rows = new ArrayList<>();
        // Aelteste offene Zahlung zuerst
        int first = 0;
        while (first < Gamble.entries.size() && Gamble.entries.get(first).done()) first++;
        first = Math.max(0, Math.min(first, Gamble.entries.size() - 5));
        for (int i = first; i < Gamble.entries.size() && rows.size() < 5; i++) {
            Gamble.Entry p = Gamble.entries.get(i);
            boolean hidden = p == Gamble.current() && Gamble.rolling();
            String badge = !p.done() || hidden ? "?" : p.won() ? "✔" : "✖";
            int color = !p.done() || hidden ? 0xFF3B82F6 : p.won() ? 0xFF16A34A : 0xFFDC2626;
            rows.add(new Row(badge, p.name, "$" + Parser.display(p.amount), color));
        }
        Gamble.Entry e = Gamble.showing() ? Gamble.current() : null;
        String winner = null, winnerInfo = "";
        if (e != null && Gamble.rolling()) {
            long t = System.currentTimeMillis() / 80;
            winner = (t % 9 + 1) + "  vs  " + ((t + 4) % 9 + 1);
            winnerInfo = "Du gegen " + e.name;
        } else if (e != null) {
            winner = e.won() ? "YOU WIN!" : e.name + " gewinnt";
            winnerInfo = "Du " + e.mine + "  :  " + e.theirs + " " + e.name;
        }
        BigDecimal sum = BigDecimal.ZERO;
        for (Gamble.Entry p : Gamble.entries) sum = sum.add(p.amount);
        return new View(Gfx.GAMBLING, "GAMBLING", Gamble.recording ? "● AN" : "AUS", -1,
                new ItemStack(Items.EMERALD), "Gambling-Bot",
                Gamble.recording ? "speichert Zahlungen" : "Speichern ist aus",
                Gamble.entries.size() + " Zahlungen  |  $" + Parser.display(sum), rows, winner, winnerInfo, false, false);
    }

    /** Beispiel fuer den Bildschirm zum Verschieben */
    static View sample() {
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            rows.add(new Row(String.valueOf(i + 1), "Spieler_" + (i + 1), "$" + (5 - i) + ".000.000", medal(i)));
        }
        return new View(Gfx.AUCTION, "AUKTION", "0:30", 0.7f, new ItemStack(Items.ELYTRA), "1x Elytra",
                "wird versteigert", "Mindestangebot: $1.000", rows, null, "", false, false);
    }

    /** Breite und Hoehe ohne Skalierung */
    static int[] size(View v) {
        Font font = Minecraft.getInstance().font;
        int width = Math.max(176, font.width(v.info) + 16);
        for (Row r : v.rows) width = Math.max(width, font.width(r.name) + font.width(r.value) + 40);
        int height = 60;                                  // Kopf, Balken, Item
        if (v.winner != null) height += 36;               // Ergebnis
        height += 14;                                     // Info
        height += v.rows.size() * 13;
        return new int[] {width, height + 3};
    }

    /** Linke obere Ecke auf dem Bildschirm */
    static float[] position(int screenWidth, int screenHeight, int[] size) {
        float scale = Config.hudScale();
        float freeX = Math.max(0, screenWidth - size[0] * scale - 2 * MARGIN);
        float freeY = Math.max(0, screenHeight - size[1] * scale - 2 * MARGIN);
        return new float[] {MARGIN + Config.hudX() * freeX, MARGIN + Config.hudY() * freeY};
    }

    static void draw(GuiGraphics g, View v) {
        int[] size = size(v);
        float[] pos = position(g.guiWidth(), g.guiHeight(), size);
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(pos[0], pos[1]);
        pose.scale(Config.hudScale(), Config.hudScale());
        content(g, v, size[0], size[1]);
        pose.popMatrix();
    }

    private static void content(GuiGraphics g, View v, int w, int h) {
        Font font = Minecraft.getInstance().font;
        Gfx.Theme theme = v.theme;
        boolean hurry = v.hurry;
        Gfx.card(g, 0, 0, w, h, hurry ? Gfx.RED : theme);

        // Kopfzeile mit Restzeit
        Gfx.header(g, 1, 1, w - 2, 18, theme);
        g.drawString(font, "§l" + v.title, 7, 6, 0xFFFFFFFF);
        String time = v.badge;
        int tw = font.width(time) + 10;
        g.fill(w - tw - 4, 3, w - 4, 17, hurry ? Gfx.mix(0xFF7F1D1D, 0xFFEF4444, Gfx.wave(800, 0)) : 0xB0000000);
        g.drawString(font, time, w - tw + 1, 6, 0xFFFFFFFF);

        // Zeitbalken: gruen, gelb, rot
        if (v.progress >= 0) g.fill(4, 21, w - 4, 25, 0xFF05060A);
        if (v.progress > 0) {
            int color = v.progress > 0.5f
                    ? Gfx.mix(0xFFFACC15, 0xFF22C55E, (v.progress - 0.5f) * 2)
                    : Gfx.mix(0xFFEF4444, 0xFFFACC15, v.progress * 2);
            int bar = Math.round((w - 10) * v.progress);
            Gfx.across(g, 5, 22, bar, 2, Gfx.mix(color, 0xFFFFFFFF, 0.35f), color);
        }

        // Item
        Gfx.slot(g, 6, 29, 24, theme.a());
        g.renderItem(v.item, 10, 33);
        g.drawString(font, Gfx.fit(font, v.itemName, w - 42), 36, 32, 0xFFFFFFFF);
        g.drawString(font, v.subtitle, 36, 43, 0xFF94A3B8);
        if (v.extended) g.drawString(font, "§l+5s", w - font.width("+5s") - 10, 43, 0xFF4ADE80);

        int y = 58;
        if (v.winner != null) {
            Gfx.across(g, 5, y, w - 10, 32, 0xFF166534, 0xFF854D0E);
            g.fill(5, y, w - 5, y + 1, Gfx.mix(0xFFFDE047, 0xFFFFFFFF, Gfx.wave(1200, 0)));
            g.fill(5, y + 31, w - 5, y + 32, 0xFFFDE047);
            g.drawCenteredString(font, "§l" + v.winner, w / 2, y + 6, 0xFFFFF3B0);
            g.drawCenteredString(font, v.winnerInfo, w / 2, y + 19, 0xFFFFFFFF);
            y += 36;
        }

        g.drawString(font, v.info, 7, y + 2, 0xFFCBD5E1);
        y += 14;

        for (int i = 0; i < v.rows.size(); i++, y += 13) {
            Row r = v.rows.get(i);
            boolean first = theme == Gfx.AUCTION && i == 0;
            Gfx.across(g, 5, y, w - 10, 12, Gfx.alpha(r.color, first ? 0x70 : 0x30), Gfx.alpha(r.color, 0x08));
            g.fill(5, y, 17, y + 12, r.color);
            g.drawCenteredString(font, r.badge, 11, y + 2, 0xFFFFFFFF);
            g.drawString(font, r.name, 21, y + 2, first ? 0xFFFFE58A : 0xFFFFFFFF);
            g.drawString(font, r.value, w - font.width(r.value) - 8, y + 2, theme == Gfx.GIVEAWAY ? 0xFFA5F3FC : 0xFF4ADE80);
        }
    }
}
