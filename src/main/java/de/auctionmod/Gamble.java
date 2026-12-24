package de.auctionmod;

import com.google.gson.Gson;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Der Gambling-Bot: speichert Zahlungen und lost sie einzeln aus. */
public final class Gamble {
    public static final long ROLL_MILLIS = 3000, SHOW_MILLIS = 9000;

    public static final class Entry {
        String name;
        BigDecimal amount;
        /** Gezogene Zahlen, 0 = noch nicht ausgelost */
        int mine, theirs;
        /** exact: echte Servermeldung, paid: /pay wurde schon gesendet */
        boolean exact, paid;

        boolean done() {
            return mine > 0;
        }

        boolean won() {
            return mine > theirs;
        }
    }

    private static final SecureRandom RANDOM = new SecureRandom();
    static final List<Entry> entries = new ArrayList<>();
    static boolean recording;
    static boolean autoPay = true;
    /** Zaehlt Aenderungen, damit offene Menues sich neu aufbauen */
    static int version;
    private static Path file;
    private static Entry current;
    private static long startedAt;
    private static boolean revealed = true;

    static void init(Path path) {
        file = path;
        entries.clear();
        if (!Files.exists(file)) return;
        try {
            Entry[] saved = new Gson().fromJson(Files.readString(file), Entry[].class);
            if (saved != null) entries.addAll(Arrays.asList(saved));
        } catch (Exception e) {
            System.err.println("[auctionmod] Gambling-Datei defekt: " + e);
            try {
                Files.move(file, file.resolveSibling("auctionmod-gambling.defekt"), StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception ignored) {
                System.err.println("[auctionmod] Sicherung fehlgeschlagen");
            }
        }
    }

    private static void changed() {
        version++;
        if (file == null) return;
        try {
            Path tmp = file.resolveSibling("auctionmod-gambling.tmp");
            Files.writeString(tmp, new Gson().toJson(entries));
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            System.err.println("[auctionmod] Speichern fehlgeschlagen: " + e);
        }
    }

    /** true, wenn die Zahlung gespeichert wurde */
    static boolean record(String name, BigDecimal amount, boolean exact) {
        if (!recording) return false;
        Entry e = new Entry();
        e.name = name;
        e.amount = amount;
        e.exact = exact;
        entries.add(e);
        changed();
        return true;
    }

    /** Lost sofort und speichert das Ergebnis, angezeigt wird es erst nach der Animation. */
    static boolean start(Entry e) {
        if (e.done() || rolling() || !entries.contains(e)) return false;
        do {
            e.mine = 1 + RANDOM.nextInt(9);
            e.theirs = 1 + RANDOM.nextInt(9);
        } while (e.mine == e.theirs);              // Gleichstand: neu ziehen
        current = e;
        startedAt = System.currentTimeMillis();
        revealed = false;
        changed();
        return true;
    }

    static boolean rolling() {
        return current != null && !revealed;
    }

    static Entry current() {
        return current;
    }

    /** Ergebnis ist noch auf dem Bildschirm */
    static boolean showing() {
        return current != null && System.currentTimeMillis() - startedAt < SHOW_MILLIS;
    }

    /** Gibt genau einmal den Eintrag zurueck, dessen Animation gerade fertig ist. */
    static Entry tick() {
        if (!rolling() || System.currentTimeMillis() - startedAt < ROLL_MILLIS) return null;
        revealed = true;
        version++;
        return current;
    }

    /** Auszahlung an den Gewinner: doppelter Einsatz */
    static String payCommand(Entry e) {
        return "pay " + e.name + " " + Parser.format(e.amount.multiply(BigDecimal.valueOf(2)));
    }

    /**
     * Gibt den Befehl zurueck, wenn jetzt automatisch gezahlt werden soll, sonst null.
     * Wird vor dem Senden als bezahlt gespeichert, damit nie doppelt gezahlt wird.
     */
    static String claimPayout(Entry e) {
        if (!autoPay || !e.done() || e.won() || e.paid || !e.exact) return null;
        e.paid = true;
        changed();
        return payCommand(e);
    }

    static void remove(Entry e) {
        if (e == current && rolling()) return;
        if (e == current) current = null;
        entries.remove(e);
        changed();
    }

    static void clear() {
        if (rolling()) return;
        current = null;
        entries.clear();
        changed();
    }
}
