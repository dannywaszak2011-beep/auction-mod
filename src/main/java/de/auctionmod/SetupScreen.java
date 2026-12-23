package de.auctionmod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.math.BigDecimal;

/** Schritt 1: Dauer. Schritt 2: Mindestangebot bzw. Stichwort, dann Start. */
public final class SetupScreen extends Screen {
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
        super(Component.literal(auction ? "Auktion" : "Giveaway"));
        this.auction = auction;
        this.item = item;
    }

    private Button button(String label, int x, int y, int w, Button.OnPress action) {
        return addRenderableWidget(Button.builder(Component.literal(label), action).bounds(x, y, w, 20).build());
    }

    @Override
    protected void init() {
        int cx = width / 2, cy = height / 2;
        box = new EditBox(font, cx - 100, cy - 20, 200, 20, Component.literal("Eingabe"));
        box.setMaxLength(32);
        box.setValue(input);
        box.setResponder(value -> input = value);
        addRenderableWidget(box);
        setInitialFocus(box);

        if (step == 1) {
            String[] presets = {"30", "1m", "2m", "5m"};
            for (int i = 0; i < presets.length; i++) {
                String p = presets[i];
                button(p.equals("30") ? "30s" : p, cx - 100 + i * 51, cy + 6, 47, b -> box.setValue(p));
            }
            button("Weiter", cx - 100, cy + 34, 200, b -> next());
        } else {
            button(announceLabel(), cx - 100, cy + 6, 200, b -> {
                announce = !announce;
                b.setMessage(Component.literal(announceLabel()));
            });
            if (auction) {
                button(snipeLabel(), cx - 100, cy + 30, 200, b -> {
                    antiSnipe = !antiSnipe;
                    b.setMessage(Component.literal(snipeLabel()));
                });
            }
            button("Jetzt starten", cx - 100, cy + 56, 200, b -> start());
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
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int cx = width / 2, cy = height / 2;
        String question = step == 1 ? "Wie lange? (Sekunden, oder z.B. 2m)"
                : auction ? "Mindestangebot?" : "Stichwort für /msg (leer = jede Nachricht)";
        g.renderItem(item, cx - 8, cy - 70);
        g.drawCenteredString(font, item.getCount() + "x " + item.getHoverName().getString(), cx, cy - 50, 0xFFFFFFFF);
        g.drawCenteredString(font, question, cx, cy - 34, 0xFFFFAA00);
        g.drawCenteredString(font, error, cx, cy + 82, 0xFFFF5555);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
