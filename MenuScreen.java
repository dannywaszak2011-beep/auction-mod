package de.auctionmod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class MenuScreen extends Screen {
    public MenuScreen() {
        super(Component.literal("Auktion & Giveaway"));
    }

    private void button(String label, int y, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
                .bounds(width / 2 - 100, y, 200, 20).build());
    }

    @Override
    protected void init() {
        int y = 45;
        if (Event.running()) {
            button("Abbrechen", y, () -> {
                Event.current.cancel();
                rebuildWidgets();
            });
            return;
        }
        button("Auktion", y, () -> minecraft.setScreen(new ItemScreen(true)));
        button("Giveaway", y + 24, () -> minecraft.setScreen(new ItemScreen(false)));
        if (Event.current != null) {
            int row = y + 72;
            for (var entry : Event.current.refunds().entrySet()) {
                if (row > height - 50) break;
                String cmd = "/pay " + entry.getKey() + " " + Parser.format(entry.getValue());
                button("Kopieren: " + cmd, row, () -> minecraft.keyboardHandler.setClipboard(cmd));
                row += 22;
            }
            button("Anzeige ausblenden", height - 28, () -> {
                Event.current = null;
                rebuildWidgets();
            });
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        g.drawCenteredString(font, title, width / 2, 20, 0xFFFFFFFF);
        if (!Event.running() && Event.current != null && !Event.current.refunds().isEmpty()) {
            g.drawCenteredString(font, "Zurückzahlen (alle außer Gewinner):", width / 2, 103, 0xFFFFAA00);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
