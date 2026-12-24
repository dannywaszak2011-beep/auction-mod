package de.auctionmod;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Die laufende oder zuletzt beendete Auktion bzw. das Giveaway. */
public final class Event {
    public static Event current;

    public final boolean auction;
    public final ItemStack item;
    public final BigDecimal minBid;
    public final String keyword;
    public final boolean announce;
    private long end;
    private final long duration;
    private long extendedAt;
    private long revealAt;
    private boolean revealed;
    public final boolean antiSnipe;
    /** Jedes gueltige Gebot in den letzten 10s verlaengert um 5s */
    private static final long SNIPE_WINDOW = 10_000;
    private static final long SNIPE_EXTRA = 5_000;

    /** Gesamtsumme pro Spieler (Auktion) */
    public final Map<String, BigDecimal> bids = new LinkedHashMap<>();
    /** Teilnehmer (Giveaway) */
    public final List<String> players = new ArrayList<>();
    public boolean finished;
    public boolean cancelled;
    public String winner;
    private String leader;

    public Event(boolean auction, ItemStack item, int seconds, BigDecimal minBid, String keyword, boolean announce,
                 boolean antiSnipe) {
        this.auction = auction;
        this.antiSnipe = auction && antiSnipe;
        this.item = item.copy();
        this.minBid = minBid;
        this.keyword = keyword.trim();
        this.announce = announce;
        this.duration = seconds * 1000L;
        this.end = System.currentTimeMillis() + duration;
        Config.log("START " + (auction ? "Auktion " : "Giveaway ") + itemName());
        if (announce) say(auction
                ? "Auktion: " + itemName() + " | " + seconds + "s | ab " + Parser.display(minBid) + " | per /pay an mich"
                : "Giveaway: " + itemName() + " | " + seconds + "s | schreibt mir per /msg"
                        + (this.keyword.isEmpty() ? "" : " das Wort " + this.keyword));
    }

    public static boolean running() {
        return current != null && (!current.finished || !current.revealed && !current.cancelled);
    }

    public String itemName() {
        return item.getCount() + "x " + item.getHoverName().getString();
    }

    public long secondsLeft() {
        return Math.max(0, (end - System.currentTimeMillis() + 999) / 1000);
    }

    /** Anteil der Restzeit, 1 = gerade gestartet */
    public float progress() {
        long left = Math.max(0, end - System.currentTimeMillis());
        return left / (float) Math.max(duration, left);
    }

    public boolean justExtended() {
        return !finished && System.currentTimeMillis() - extendedAt < 1500;
    }

    /** Beim Giveaway laufen kurz die Namen durch, bevor der Gewinner feststeht. */
    public boolean rolling() {
        return finished && !revealed && !cancelled;
    }

    public String leader() {
        return leader;
    }

    public void pay(String name, BigDecimal amount) {
        Config.log("PAY " + name + " " + Parser.format(amount));
        tick(); // Zahlungen nach Ablauf zaehlen nicht mehr
        if (finished || !auction) return;
        BigDecimal total = bids.merge(name, amount, BigDecimal::add);
        // Bei Gleichstand bleibt vorne, wer die Summe zuerst erreicht hat
        if (total.compareTo(minBid) >= 0 && (leader == null || total.compareTo(bids.get(leader)) > 0)) leader = name;
        // Nur Spieler, deren Summe das Mindestangebot erreicht
        if (antiSnipe && total.compareTo(minBid) >= 0 && end - System.currentTimeMillis() <= SNIPE_WINDOW) {
            end += SNIPE_EXTRA;
            extendedAt = System.currentTimeMillis();
            chat("Anti-Snipe: +5 Sekunden (" + name + " hat gezahlt)");
            if (announce) say("Anti-Snipe: +5s! " + leader + " führt mit " + Parser.display(bids.get(leader)));
        }
    }

    public void message(String name, String text) {
        if (finished || auction || players.contains(name)) return;
        if (!keyword.isEmpty() && !text.toLowerCase().contains(keyword.toLowerCase())) return;
        players.add(name);
    }

    public void tick() {
        if (!finished && System.currentTimeMillis() >= end) finish();
        if (rolling() && System.currentTimeMillis() >= revealAt) reveal();
    }

    private void finish() {
        finished = true;
        if (auction) winner = leader;
        else if (!players.isEmpty()) winner = players.get(ThreadLocalRandom.current().nextInt(players.size()));
        revealAt = System.currentTimeMillis() + (!auction && players.size() > 1 ? 3000 : 0);
        if (System.currentTimeMillis() >= revealAt) reveal();
    }

    private void reveal() {
        revealed = true;
        String text = winner == null ? "Kein Gewinner."
                : "Gewinner: " + winner + (auction ? " mit " + Parser.display(bids.get(winner)) : "");
        Config.log("ENDE " + text);
        chat(text);
        if (announce) say(itemName() + " - " + text);
    }

    public void cancel() {
        if (finished) return;
        finished = true;
        cancelled = true;
        Config.log("ABBRUCH");
    }

    /** Alle, die gezahlt und nicht gewonnen haben. */
    public Map<String, BigDecimal> refunds() {
        Map<String, BigDecimal> out = new LinkedHashMap<>(bids);
        if (winner != null) out.remove(winner);
        return out;
    }

    private static void say(String text) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.connection.sendChat(text.length() > 256 ? text.substring(0, 256) : text);
    }

    private static void chat(String text) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.displayClientMessage(Component.literal("§6[Auktion] §f" + text), false);
    }
}
