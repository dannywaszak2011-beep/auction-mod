package de.auctionmod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.item.ItemStack;

/** Verkleinertes Inventar: Klick auf ein Item waehlt es aus. */
public final class ItemScreen extends Ui {
    private static final int SLOT = 20;
    private final boolean auction;

    public ItemScreen(boolean auction) {
        super("Wähle ein Item");
        this.auction = auction;
    }

    @Override
    protected void init() {
        clearKnobs();
        knob("« Zurück", Gfx.GRAY, width / 2 - 50, height / 2 + 70, 100, () -> minecraft.setScreen(new MenuScreen()));
    }

    private int left() {
        return width / 2 - SLOT * 9 / 2;
    }

    private int slotY(int slot) {
        int top = height / 2 - 55;
        if (slot == 40) return top + SLOT * 4 + 10;   // Zweithand
        if (slot < 9) return top + SLOT * 3 + 5;      // Hotbar
        return top + (slot / 9 - 1) * SLOT;
    }

    private int slotX(int slot) {
        return slot == 40 ? left() : left() + (slot % 9) * SLOT;
    }

    private int slotAt(double x, double y) {
        for (int i = 0; i <= 40; i++) {
            if (i >= 36 && i < 40) continue;          // Ruestung
            if (x >= slotX(i) && x < slotX(i) + SLOT && y >= slotY(i) && y < slotY(i) + SLOT) return i;
        }
        return -1;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        panel(g, width / 2 - 105, height / 2 - 82, 210, 177, auction ? Gfx.AUCTION : Gfx.GIVEAWAY);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        var inventory = minecraft.player.getInventory();
        int hover = slotAt(mouseX, mouseY);
        for (int i = 0; i <= 40; i++) {
            if (i >= 36 && i < 40) continue;
            int x = slotX(i), y = slotY(i);
            var theme = auction ? Gfx.AUCTION : Gfx.GIVEAWAY;
            int border = i == hover ? 0xFFFFFFFF : i < 9 ? Gfx.alpha(theme.a(), 0xB0) : 0xFF39415A;
            Gfx.slot(g, x, y, SLOT, border);
            ItemStack stack = inventory.getItem(i);
            g.renderItem(stack, x + 2, y + 2);
            g.renderItemDecorations(font, stack, x + 2, y + 2);
        }
        if (hover >= 0 && !inventory.getItem(hover).isEmpty()) {
            g.setTooltipForNextFrame(font, inventory.getItem(hover), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int slot = slotAt(event.x(), event.y());
        if (event.button() == 0 && slot >= 0) {
            ItemStack stack = minecraft.player.getInventory().getItem(slot);
            if (!stack.isEmpty()) {
                minecraft.setScreen(new SetupScreen(auction, stack.copy()));
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
}
