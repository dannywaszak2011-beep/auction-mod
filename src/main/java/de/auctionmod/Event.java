package de.auctionmod;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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
    public final boolean antiSnipe;
    /** Fuehrungswechsel in den letzten 3s setzt die Uhr wieder auf 10s */
    private static final long SNIPE_WINDOW = 3_000;
    private static final long SNIPE_RESET = 10_000;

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
        this.end = System.currentTimeMillis() + seconds * 1000L;
        Config.log("START " + (auction ? "Auktion " : "Giveaway ") + itemName());
        if (announce) say(auction
                ? "Auktion: " + itemName() + " | " + seconds + "s | ab " + Parser.display(minBid) + " | per /pay an mich"
                : "Giveaway: " + itemName() + " | " + seconds + "s | schreibt mir per /msg"
                        + (this.keyword.isEmpty() ? "" : " das Wort " + this.keyword));
    }

    public static boolean running() {
        return current != null && !current.finished;
    }

    public String itemName() {
        return item.getCount() + "x " + item.getHoverName().getString();
    }

    public long secondsLeft() {
        return Math.max(0, (end - System.currentTimeMillis() + 999) / 1000);
    }

    public String leader() {
        return leader;
    }

    public void pay(String name, BigDecimal amount) {
        Config.log("PAY " + name + " " + Parser.format(amount));
        tick(); // Zahlungen nach Ablauf zaehlen nicht mehr
        if (finished || !auction) return;
        String before = leader;
        BigDecimal total = bids.merge(name, amount, BigDecimal::add);
        // Bei Gleichstand bleibt vorne, wer die Summe zuerst erreicht hat
        if (total.compareTo(minBid) >= 0 && (leader == null || total.compareTo(bids.get(leader)) > 0)) leader = name;
        // Nur ein neuer Fuehrender verlaengert, sonst koennte man mit $1 endlos ziehen
        if (antiSnipe && !Objects.equals(before, leader) && end - System.currentTimeMillis() <= SNIPE_WINDOW) {
            end = System.currentTimeMillis() + SNIPE_RESET;
            chat("Anti-Snipe: wieder 10 Sekunden (" + leader + " führt)");
            if (announce) say("Anti-Snipe: noch 10s! " + leader + " führt mit " + Parser.display(bids.get(leader)));
        }
    }

    public void message(String name, String text) {
        if (finished || auction || players.contains(name)) return;
        if (!keyword.isEmpty() && !text.toLowerCase().contains(keyword.toLowerCase())) return;
        players.add(name);
    }

    public void tick() {
        if (!finished && System.currentTimeMillis() >= end) finish();
    }

    private void finish() {
        finished = true;
        if (auction) winner = leader;
        else if (!players.isEmpty()) winner = players.get(ThreadLocalRandom.current().nextInt(players.size()));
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
