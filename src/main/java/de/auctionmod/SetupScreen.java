package de.auctionmod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.math.BigDecimal;

/** Schritt 1: Dauer. Schritt 2: Mindestangebot bzw. Stichwort, dann Start. */
public final class SetupScreen extends Ui {
    private final boolean auction;
    private final ItemStack item;
    private int step = 1;
    private int seconds = 30;
    private boolean announce = false;
    private boolean antiSnipe = true;
    private String input = "30";
    private String error = "";
    private EditBox box;

    public SetupScreen(boolean auction, ItemStack item) {
        super(auction ? "Auktion" : "Giveaway");
        this.auction = auction;
        this.item = item;
    }

    @Override
    protected void init() {
        clearKnobs();
        int cx = width / 2, cy = height / 2;
        box = new EditBox(font, cx - 100, cy - 20, 200, 20, Component.literal("Eingabe"));
        box.setMaxLength(32);
        box.setValue(input);
        box.setResponder(value -> input = value);
        addRenderableWidget(box);
        setInitialFocus(box);

        knob("«", Gfx.GRAY, cx - 106, cy - 87, 16, 14, () -> {
            if (step == 1) minecraft.setScreen(new ItemScreen(auction));
            else {
                step = 1;
                input = String.valueOf(seconds);
                error = "";
                rebuildWidgets();
            }
        });

        if (step == 1) {
            presets(new String[] {"30", "1m", "2m", "5m"}, new String[] {"30s", "1 Min", "2 Min", "5 Min"});
            knob("Weiter »", Gfx.GREEN, cx - 100, cy + 40, 200, 22, this::next);
        } else {
            if (auction) {
                presets(new String[] {"1k", "10k", "100k", "1m"}, new String[] {"1k", "10k", "100k", "1M"});
            }
            knob(announceLabel(), announce ? Gfx.BLUE : Gfx.GRAY, cx - 100, cy + 27, 200, 18, () -> {
                announce = !announce;
                rebuildWidgets();
            });
            if (auction) {
                knob(snipeLabel(), antiSnipe ? Gfx.BLUE : Gfx.GRAY, cx - 100, cy + 48, 200, 18, () -> {
                    antiSnipe = !antiSnipe;
                    rebuildWidgets();
                });
            }
            knob("Jetzt starten", Gfx.GREEN, cx - 100, cy + 72, 200, 22, this::start);
        }
    }

    private void presets(String[] values, String[] labels) {
        for (int i = 0; i < values.length; i++) {
            String value = values[i];
            knob(labels[i], auction ? Gfx.AUCTION : Gfx.GIVEAWAY, width / 2 - 100 + i * 51, height / 2 + 5, 47, 17,
                    () -> box.setValue(value));
        }
    }

    private String announceLabel() {
        return "Im Chat ankündigen: " + (announce ? "Ja" : "Nein");
    }

    private String snipeLabel() {
        return "Anti-Snipe (10s / +5s): " + (antiSnipe ? "An" : "Aus");
    }

    private void next() {
        int s = Parser.seconds(input);
        if (s < 0) {
            error = "5 Sekunden bis 60 Minuten, z.B. 45 oder 2m";
            return;
        }
        seconds = s;
        step = 2;
        input = "";
        error = "";
        rebuildWidgets();
    }

    private void start() {
        BigDecimal min = BigDecimal.ZERO;
        if (auction) {
            min = Parser.amount(input);
            if (min == null) {
                error = "Bitte eine Zahl eingeben, z.B. 1000 oder 5k";
                return;
            }
        }
        Event.current = new Event(auction, item, seconds, min, auction ? "" : input, announce, antiSnipe);
        onClose();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        int cx = width / 2, cy = height / 2;
        panel(g, cx - 110, cy - 90, 220, step == 1 ? 160 : 204, auction ? Gfx.AUCTION : Gfx.GIVEAWAY);
        String question = step == 1 ? "Schritt 1: Wie lange?"
                : auction ? "Schritt 2: Mindestangebot?" : "Stichwort für /msg (leer = alles)";
        Gfx.slot(g, cx - 12, cy - 68, 24, auction ? Gfx.AUCTION.a() : Gfx.GIVEAWAY.a());
        g.renderItem(item, cx - 8, cy - 64);
        g.drawCenteredString(font, item.getCount() + "x " + item.getHoverName().getString(), cx, cy - 42, 0xFFFFFFFF);
        g.drawCenteredString(font, question, cx, cy - 31, 0xFFFFD166);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        // Zeile unter dem Eingabefeld: Fehler oder ausgeschriebener Betrag
        int cx = width / 2, cy = height / 2;
        BigDecimal amount = step == 2 && auction ? Parser.amount(input) : null;
        int y = step == 1 ? cy + 27 : cy + 98;
        if (!error.isEmpty()) g.drawCenteredString(font, error, cx, y, 0xFFFF6B6B);
        else if (amount != null) g.drawCenteredString(font, "= $" + Parser.display(amount), cx, y, 0xFF4ADE80);
    }
}
