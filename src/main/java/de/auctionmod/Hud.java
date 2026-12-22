package de.auctionmod;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

public final class Hud {
    /** Groesse der Anzeige: 1.0 = normal */
    private static final float SCALE = 1.35f;

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Event e = Event.current;
        if (e == null || e.cancelled) return;
        var font = Minecraft.getInstance().font;

        List<String> lines = new ArrayList<>();
        lines.add((e.auction ? "§6§lAUKTION" : "§d§lGIVEAWAY") + (e.finished ? " §7beendet" : " §f" + e.secondsLeft() + "s"));
        lines.add(e.itemName());
        if (e.finished) {
            if (e.winner == null) lines.add("§cKein Gewinner");
            else {
                lines.add("§a§lGewinner: " + e.winner);
                if (e.auction) lines.add("§aGezahlt: " + Parser.display(e.bids.get(e.winner)));
            }
        }
        if (e.auction) {
            if (!e.finished) lines.add("Mindestangebot: " + Parser.display(e.minBid));
            // Nur Gebote ab dem Mindestangebot anzeigen
            var top = e.bids.entrySet().stream()
                    .filter(b -> b.getValue().compareTo(e.minBid) >= 0)
                    .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                    .limit(5)
                    .toList();
            if (!top.isEmpty()) lines.add("§eTop 5:");
            int place = 1;
            for (var bid : top) {
                lines.add((bid.getKey().equals(e.leader()) ? "§a" : "§7")
                        + place++ + ". " + bid.getKey() + ": " + Parser.display(bid.getValue()));
            }
        } else if (!e.finished) {
            lines.add("Teilnehmer: " + e.players.size());
        }

        int width = 130;
        for (String s : lines) width = Math.max(width, font.width(s) + 32);
        int height = 8 + lines.size() * 11;

        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(g.guiWidth() - width * SCALE - 6, 6);
        pose.scale(SCALE, SCALE);
        g.fill(0, 0, width, height, 0xA0000000);
        g.renderItem(e.item, 4, 4);
        for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), 26, 5 + i * 11, 0xFFFFFFFF);
        pose.popMatrix();
    }
}
