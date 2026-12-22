package de.auctionmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private static final class Data {
        List<String> payPatterns = Parser.DEFAULT_PAY;
        List<String> msgPatterns = Parser.DEFAULT_MSG;
    }

    public static List<Pattern> pay = compile(Parser.DEFAULT_PAY);
    public static List<Pattern> msg = compile(Parser.DEFAULT_MSG);

    private static Path dir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    private static List<Pattern> compile(List<String> list) {
        List<Pattern> out = new ArrayList<>();
        for (String s : list) out.add(Pattern.compile(s));
        return out;
    }

    public static void load() {
        Path file = dir().resolve("auctionmod.json");
        try {
            if (!Files.exists(file)) Files.writeString(file, GSON.toJson(new Data()));
            Data d = GSON.fromJson(Files.readString(file), Data.class);
            pay = compile(d.payPatterns);
            msg = compile(d.msgPatterns);
        } catch (Exception e) {
            System.err.println("[auctionmod] Config fehlerhaft, nutze Standard: " + e);
        }
    }

    public static void log(String line) {
        try {
            Files.writeString(dir().resolve("auctionmod-log.txt"), LocalDateTime.now() + " " + line + "\n",
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception e) {
            System.err.println("[auctionmod] Log: " + e);
        }
    }
}
