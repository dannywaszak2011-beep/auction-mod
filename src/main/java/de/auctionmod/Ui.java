package de.auctionmod;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Gemeinsames Aussehen aller Menues: Karten mit Farbverlauf und bunte Knoepfe. */
public abstract class Ui extends Screen {
    private record Knob(int x, int y, int w, int h, String label, String sub, ItemStack icon,
                        Gfx.Theme theme, Runnable action) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final List<Knob> knobs = new ArrayList<>();

    protected Ui(String title) {
        super(Component.literal(title));
    }

    protected void clearKnobs() {
        knobs.clear();
    }

    protected void knob(String label, Gfx.Theme theme, int x, int y, int w, int h, Runnable action) {
        knobs.add(new Knob(x, y, w, h, label, null, null, theme, action));
    }

    protected void knob(String label, Gfx.Theme theme, int x, int y, int w, Runnable action) {
        knob(label, theme, x, y, w, 20, action);
    }

    /** Grosser Knopf mit Item und Beschreibung */
    protected void tile(String label, String sub, ItemStack icon, Gfx.Theme theme, int x, int y, int w, Runnable action) {
        knobs.add(new Knob(x, y, w, 32, label, sub, icon, theme, action));
    }

    /** Hohe Kachel fuer die Startseite */
    protected void bigTile(String label, String sub, ItemStack icon, Gfx.Theme theme, int x, int y, int w,
                           Runnable action) {
        knobs.add(new Knob(x, y, w, 98, label, sub, icon, theme, action));
    }

    protected void panel(GuiGraphics g, int x, int y, int w, int h, Gfx.Theme theme) {
        Gfx.card(g, x, y, w, h, theme);
        Gfx.header(g, x + 1, y + 1, w - 2, 20, theme);
        g.drawCenteredString(font, title, x + w / 2, y + 7, 0xFFFFFFFF);
    }

    protected void drawKnobs(GuiGraphics g, int mouseX, int mouseY) {
        for (Knob k : knobs) {
            boolean hover = k.contains(mouseX, mouseY);
            int strength = hover ? 0xD8 : 0x90;
            if (k.h > 40) {
                drawTile(g, k, hover);
                continue;
            }
            Gfx.round(g, k.x, k.y, k.w, k.h, 6,
                    Gfx.alpha(k.theme.a(), strength), Gfx.alpha(k.theme.b(), strength - 0x30));
            Gfx.outline(g, k.x, k.y, k.w, k.h, 6, hover ? 0xFFFFFFFF : 0x48FFFFFF);
            if (k.icon == null) {
                g.drawCenteredString(font, Gfx.fit(font, k.label, k.w - 6), k.x + k.w / 2,
                        k.y + (k.h - 8) / 2, 0xFFFFFFFF);
            } else {
                g.renderItem(k.icon, k.x + 8, k.y + 8);
                g.drawString(font, "§l" + k.label, k.x + 34, k.y + 6, 0xFFFFFFFF);
                g.drawString(font, k.sub, k.x + 34, k.y + 19, 0xFFF1F5F9);
            }
        }
    }

    /** Grosse Kachel: Symbol oben, darunter Name und Beschreibung */
    private void drawTile(GuiGraphics g, Knob k, boolean hover) {
        int y = hover ? k.y - 2 : k.y;
        int cx = k.x + k.w / 2;
        Gfx.round(g, k.x, y, k.w, k.h, 8, hover ? 0x48FFFFFF : 0x26FFFFFF, 0x0CFFFFFF);
        Gfx.round(g, k.x + 4, y + 4, k.w - 8, 48, 6,
                Gfx.alpha(k.theme.a(), hover ? 0xC0 : 0x80), Gfx.alpha(k.theme.b(), 0x18));
        Gfx.outline(g, k.x, y, k.w, k.h, 8, hover ? Gfx.alpha(k.theme.a(), 0xFF) : 0x40FFFFFF);
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(cx - 16, y + 12);
        pose.scale(2f, 2f);
        g.renderItem(k.icon, 0, 0);
        pose.popMatrix();
        g.drawCenteredString(font, "§l" + k.label, cx, y + 58, 0xFFFFFFFF);
        String[] lines = k.sub.split("\n");
        for (int i = 0; i < lines.length; i++) {
            g.drawCenteredString(font, lines[i], cx, y + 72 + i * 10, 0xFFAEB8CC);
        }
        Gfx.across(g, k.x + 16, y + k.h - 4, k.w - 32, 2, k.theme.a(), k.theme.b());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        drawKnobs(g, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (Knob k : knobs) {
                if (k.contains(event.x(), event.y())) {
                    minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    k.action.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
