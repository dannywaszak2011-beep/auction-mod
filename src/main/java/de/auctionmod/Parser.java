package de.auctionmod;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Liest Zahlungen, Nachrichten und Eingaben. Ohne Minecraft-Code, damit testbar. */
public final class Parser {
    public record Payment(String name, BigDecimal amount) {}

    private static final String NAME = "(?<name>[.*~]?[A-Za-z0-9_]{2,16})";
    private static final String AMOUNT = "[$€]?\\s?(?<amount>\\d[\\d.,]*\\s?[kKmMbB]?)(?:\\s?(?:\\$|€|Coins|coins))?";
    private static final String PREFIX = "^(?:\\[[^\\]]{1,20}\\]\\s*|\\$\\s*)?";

    public static final List<String> DEFAULT_PAY = List.of(
            PREFIX + NAME + " (?:has )?(?:paid|sent) you " + AMOUNT + "[.!]?$",
            PREFIX + "You(?: have|'ve)? received " + AMOUNT + " from " + NAME + "[.!]?$",
            PREFIX + AMOUNT + " has been received from " + NAME + "[.!]?$",
            PREFIX + "Du hast " + AMOUNT + " von " + NAME + " (?:erhalten|bekommen)[.!]?$",
            PREFIX + NAME + " hat dir " + AMOUNT + " (?:gezahlt|gegeben|überwiesen|geschickt|gesendet)[.!]?$");

    public static final List<String> DEFAULT_MSG = List.of(
            "^" + NAME + " (?:whispers to you|flüstert dir zu): (?<text>.*)$",
            "^\\[" + NAME + " -> (?:me|mir|you|dir|Du)\\] (?<text>.*)$",
            "^(?:From|Von) " + NAME + ": (?<text>.*)$");

    private static final Pattern EXACT = Pattern.compile(
            "^You received \\$\\d[\\d.,]*[kKmMbB]? from [.*~]?[A-Za-z0-9_]{2,16}\\.?$");

    /** Nur die genaue Servermeldung darf spaeter automatisch ausgezahlt werden. */
    public static boolean exact(String line) {
        return EXACT.matcher(clean(line)).matches();
    }

    public static String clean(String s) {
        return s.replaceAll("§.", "").trim();
    }

    public static Payment payment(String line, List<Pattern> patterns) {
        for (Pattern p : patterns) {
            Matcher m = p.matcher(clean(line));
            if (m.find()) {
                BigDecimal a = amount(m.group("amount"));
                if (a != null && a.signum() > 0) return new Payment(m.group("name"), a);
            }
        }
        return null;
    }

    /** Versteht 1000, 1.000, 1,000.50, 1.000,50, 2,5k, 1.5m */
    public static BigDecimal amount(String raw) {
        if (raw == null) return null;
        String s = raw.replace("$", "").replace("€", "").replace(" ", "").toLowerCase();
        long factor = 1;
        if (s.endsWith("k")) factor = 1_000L;
        else if (s.endsWith("m")) factor = 1_000_000L;
        else if (s.endsWith("b")) factor = 1_000_000_000L;
        if (factor > 1) s = s.substring(0, s.length() - 1);
        if (!s.matches("\\d[\\d.,]{0,20}")) return null;

        int dot = s.lastIndexOf('.'), comma = s.lastIndexOf(',');
        int sep = Math.max(dot, comma);
        boolean decimal = false;
        if (sep >= 0) {
            char c = s.charAt(sep);
            boolean both = dot >= 0 && comma >= 0;
            boolean repeated = s.indexOf(c) != sep;
            boolean threeDigits = s.length() - sep - 1 == 3;
            decimal = both || (!repeated && (!threeDigits || factor > 1));
        }
        String digits = decimal
                ? s.substring(0, sep).replaceAll("[.,]", "") + "." + s.substring(sep + 1)
                : s.replaceAll("[.,]", "");
        try {
            return new BigDecimal(digits).multiply(BigDecimal.valueOf(factor));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** "30" = 30 Sekunden, "2m" = 2 Minuten. -1 bei Fehler. */
    public static int seconds(String raw) {
        Matcher m = Pattern.compile("^(\\d{1,4})\\s*(s|sek|m|min)?$").matcher(raw.trim().toLowerCase());
        if (!m.matches()) return -1;
        int v = Integer.parseInt(m.group(1));
        if (m.group(2) != null && m.group(2).startsWith("m")) v *= 60;
        return v >= 5 && v <= 3600 ? v : -1;
    }

    /** Fuer die Anzeige: 300.000.001 bzw. 1.000,5. Nicht fuer Befehle benutzen. */
    public static String display(BigDecimal v) {
        DecimalFormat f = new DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(Locale.GERMANY));
        return f.format(v);
    }

    public static String format(BigDecimal v) {
        return v.stripTrailingZeros().toPlainString();
    }
}
