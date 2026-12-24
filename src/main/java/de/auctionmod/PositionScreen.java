package de.auctionmod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;

/** Anzeige mit der Maus verschieben oder an eine Ecke setzen. */
public final class PositionScreen extends Ui {
    private boolean dragging;
    private double grabX, grabY;

    public PositionScreen() {
        super("§lAnzeige verschieben");
    }

    @Override
    protected void init() {
        clearKnobs();
        int cx = width / 2, cy = height / 2;
        String[] names = {"↖ Oben links", "↑ Oben Mitte", "↗ Oben rechts",
                "↙ Unten links", "↓ Unten Mitte", "↘ Unten rechts"};
        for (int i = 0; i < 6; i++) {
            float x = (i % 3) * 0.5f, y = i / 3;
            knob(names[i], Gfx.BLUE, cx - 137 + (i % 3) * 92, cy - 30 + (i / 3) * 24, 90,
                    () -> Config.setHud(x, y, Config.hudScale()));
        }
        knob("Kleiner −", Gfx.GRAY, cx - 92, cy + 22, 90, () -> resize(-0.1f));
        knob("Größer +", Gfx.GRAY, cx + 2, cy + 22, 90, () -> resize(0.1f));
        knob("✔ Fertig", Gfx.GREEN, cx - 60, cy + 50, 120, () -> minecraft.setScreen(new MenuScreen()));
    }

    private void resize(float step) {
        Config.setHud(Config.hudX(), Config.hudY(), Config.hudScale() + step);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // Ohne Unschaerfe, damit man das Spiel und die Position gut sieht
        g.fill(0, 0, width, height, 0x50000000);
        panel(g, width / 2 - 145, height / 2 - 62, 290, 140, Gfx.BLUE);
        g.drawCenteredString(font, "§7Zieh das Rechteck mit der Maus oder wähle:", width / 2, height / 2 - 40, 0xFFFFFFFF);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        Hud.draw(g, Hud.sample());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int[] size = Hud.size(Hud.sample());
        float[] pos = Hud.position(width, height, size);
        float scale = Config.hudScale();
        if (event.button() == 0 && event.x() >= pos[0] && event.x() < pos[0] + size[0] * scale
                && event.y() >= pos[1] && event.y() < pos[1] + size[1] * scale) {
            dragging = true;
            grabX = event.x() - pos[0];
            grabY = event.y() - pos[1];
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!dragging) return super.mouseDragged(event, dx, dy);
        int[] size = Hud.size(Hud.sample());
        float scale = Config.hudScale();
        float freeX = Math.max(1, width - size[0] * scale - 2 * Hud.MARGIN);
        float freeY = Math.max(1, height - size[1] * scale - 2 * Hud.MARGIN);
        Config.setHud((float) (event.x() - grabX - Hud.MARGIN) / freeX,
                (float) (event.y() - grabY - Hud.MARGIN) / freeY, scale);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = false;
        return super.mouseReleased(event);
    }

    @Override
    public void removed() {
        Config.save();
    }
}
