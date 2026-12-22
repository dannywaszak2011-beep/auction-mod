package de.auctionmod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Verkleinertes Inventar: Klick auf ein Item waehlt es aus. */
public final class ItemScreen extends Screen {
    private static final int SLOT = 20;
    private final boolean auction;

    public ItemScreen(boolean auction) {
        super(Component.literal("Wähle ein Item"));
        this.auction = auction;
    }

    private int left() {
        return width / 2 - SLOT * 9 / 2;
    }

    private int slotY(int slot) {
        int top = height / 2 - 45;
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
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, height / 2 - 65, 0xFFFFFFFF);
        var inventory = minecraft.player.getInventory();
        int hover = slotAt(mouseX, mouseY);
        for (int i = 0; i <= 40; i++) {
            if (i >= 36 && i < 40) continue;
            int x = slotX(i), y = slotY(i);
            g.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, i == hover ? 0xFF8B8B8B : 0xFF373737);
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

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
