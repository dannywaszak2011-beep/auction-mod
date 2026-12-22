package de.auctionmod;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

public final class Hud {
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
                if (e.auction) lines.add("§aGezahlt: " + Parser.format(e.bids.get(e.winner)));
            }
        } else if (e.auction) {
            lines.add("Mindestangebot: " + Parser.format(e.minBid));
            e.bids.entrySet().stream()
                    .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                    .limit(3)
                    .forEach(b -> lines.add((b.getKey().equals(e.leader()) ? "§a" : "§7")
                            + b.getKey() + ": " + Parser.format(b.getValue())));
        } else {
            lines.add("Teilnehmer: " + e.players.size());
        }

        int width = 0;
        for (String s : lines) width = Math.max(width, font.width(s));
        width += 30;
        int x = g.guiWidth() - width - 6;
        g.fill(x, 6, x + width, 14 + lines.size() * 11, 0xA0000000);
        g.renderItem(e.item, x + 4, 10);
        for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), x + 24, 11 + i * 11, 0xFFFFFFFF);
    }
}
