package de.auctionmod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class MenuScreen extends Ui {
    private static final int W = 320;
    private int panelHeight;
    private int top;
    private int refundTitleY;
    private int refundStart;

    public MenuScreen() {
        super("§lAuktion, Giveaway & Gambling");
    }

    @Override
    protected void init() {
        clearKnobs();
        refundTitleY = 0;
        top = Math.max(4, height / 2 - 110);
        int x = width / 2 - 150, y = top + 40;
        boolean running = Event.running();
        if (running) {
            bigTile("Abbrechen", "Runde\nbeenden", new ItemStack(Items.BARRIER), Gfx.RED, x, y, 196, () -> {
                Event.current.cancel();
                rebuildWidgets();
            });
        } else {
            bigTile("Auktion", "Höchstes Gebot\ngewinnt", new ItemStack(Items.GOLD_INGOT), Gfx.AUCTION, x, y, 96,
                    () -> minecraft.setScreen(new ItemScreen(true)));
            bigTile("Giveaway", "Zufall\nentscheidet", new ItemStack(Items.CHEST), Gfx.GIVEAWAY, x + 102, y, 96,
                    () -> minecraft.setScreen(new ItemScreen(false)));
        }
        bigTile("Gambling", Gamble.recording ? "Bot speichert\ngerade" : "Bot für\nZahlungen",
                new ItemStack(Items.EMERALD), Gfx.GAMBLING, x + 204, y, 96,
                () -> minecraft.setScreen(new GamblingScreen()));
        y += 106;

        boolean old = !running && Event.current != null;
        knob("Anzeige verschieben", Gfx.BLUE, x, y, old ? 147 : 300,
                () -> minecraft.setScreen(new PositionScreen()));
        if (old) {
            var refunds = Event.current.refunds();
            knob("Ergebnis ausblenden", Gfx.GRAY, x + 153, y, 147, () -> {
                Event.current = null;
                rebuildWidgets();
            });
            y += 24;
            if (!refunds.isEmpty()) {
                refundTitleY = y + 2;
                y += 14;
                // So viele wie auf den Bildschirm passen, der Rest ueber "Weitere"
                var list = new java.util.ArrayList<>(refunds.entrySet());
                int fit = Math.max(1, (height - 18 - y) / 19);
                if (refundStart >= list.size()) refundStart = 0;
                if (list.size() > fit) {
                    knob("Weitere »", Gfx.GRAY, x + 232, y - 14, 68, 13, () -> {
                        refundStart += fit;
                        rebuildWidgets();
                    });
                }
                for (int i = refundStart; i < list.size() && i < refundStart + fit; i++, y += 19) {
                    var entry = list.get(i);
                    String cmd = "/pay " + entry.getKey() + " " + Parser.format(entry.getValue());
                    knob(entry.getKey() + ": $" + Parser.display(entry.getValue()), Gfx.GREEN, x, y, 300, 16,
                            () -> minecraft.keyboardHandler.setClipboard(cmd));
                }
            }
        } else {
            y += 24;
        }
        panelHeight = y - top + 16;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        panel(g, width / 2 - W / 2, top, W, panelHeight, Gfx.AUCTION);
        g.drawCenteredString(font, Event.running() ? "§aEs läuft gerade eine Runde" : "§7Wähle ein Feature",
                width / 2, top + 26, 0xFFFFFFFF);
        g.drawCenteredString(font, "§8Klicke auf eine Kachel  -  ESC zum Schließen",
                width / 2, top + panelHeight - 11, 0xFFFFFFFF);
        if (refundTitleY > 0) {
            g.drawCenteredString(font, "§eZurückzahlen (Klick kopiert):", width / 2 - 30, refundTitleY, 0xFFFFFFFF);
        }
    }
}
