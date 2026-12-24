package de.auctionmod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class MenuScreen extends Ui {
    private static final int W = 230;
    private int panelHeight;
    private int top;
    private int refundTitleY;

    public MenuScreen() {
        super("§lAuktion, Giveaway & Gambling");
    }

    @Override
    protected void init() {
        clearKnobs();
        refundTitleY = 0;
        top = Math.max(4, height / 2 - 125);
        int x = width / 2 - 105, y = top + 38;
        if (Event.running()) {
            tile("Abbrechen", "Laufende Runde beenden", new ItemStack(Items.BARRIER), Gfx.RED, x, y, 210, () -> {
                Event.current.cancel();
                rebuildWidgets();
            });
            y += 37;
        } else {
            tile("Auktion", "Höchstes Gebot gewinnt", new ItemStack(Items.GOLD_INGOT), Gfx.AUCTION, x, y, 210,
                    () -> minecraft.setScreen(new ItemScreen(true)));
            tile("Giveaway", "Der Zufall entscheidet", new ItemStack(Items.CHEST), Gfx.GIVEAWAY, x, y + 37, 210,
                    () -> minecraft.setScreen(new ItemScreen(false)));
            y += 74;
        }
        tile("Gambling", Gamble.recording ? "Bot speichert gerade" : "Bot für Zahlungen",
                new ItemStack(Items.EMERALD), Gfx.GAMBLING, x, y, 210,
                () -> minecraft.setScreen(new GamblingScreen()));
        y += 37;
        boolean old = !Event.running() && Event.current != null;
        knob(old ? "Verschieben" : "Anzeige verschieben", Gfx.BLUE, x, y, old ? 103 : 210,
                () -> minecraft.setScreen(new PositionScreen()));
        if (old) {
            var refunds = Event.current.refunds();
            knob("Ausblenden", Gfx.GRAY, x + 107, y, 103, () -> {
                Event.current = null;
                rebuildWidgets();
            });
            y += 25;
            if (!refunds.isEmpty()) {
                refundTitleY = y + 2;
                y += 14;
                for (var entry : refunds.entrySet()) {
                    if (y > height - 22) break;
                    String cmd = "/pay " + entry.getKey() + " " + Parser.format(entry.getValue());
                    knob(entry.getKey() + ": $" + Parser.display(entry.getValue()), Gfx.GREEN, x, y, 210, 16,
                            () -> minecraft.keyboardHandler.setClipboard(cmd));
                    y += 19;
                }
            }
        } else {
            y += 25;
        }
        panelHeight = y - top + 2;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        panel(g, width / 2 - W / 2, top, W, panelHeight, Gfx.AUCTION);
        g.drawCenteredString(font, Event.running() ? "§aEs läuft gerade eine Runde" : "§7Was möchtest du starten?",
                width / 2, top + 26, 0xFFFFFFFF);
        if (refundTitleY > 0) {
            g.drawCenteredString(font, "§eZurückzahlen (Klick kopiert):", width / 2, refundTitleY, 0xFFFFFFFF);
        }
    }
}
