package de.auctionmod;

import net.minecraft.client.gui.GuiGraphics;


/** Liste der gespeicherten Zahlungen. Klick auf eine offene Zahlung lost sie aus. */
public final class GamblingScreen extends Ui {
    private static final int W = 270;
    private int page;
    private int rows;
    private int top;
    private int seen;
    private boolean confirmClear;

    public GamblingScreen() {
        super("§lGambling-Bot");
    }

    @Override
    protected void init() {
        clearKnobs();
        seen = Gamble.version;
        rows = Math.max(1, Math.min(7, (height - 160) / 19));
        top = Math.max(4, height / 2 - (130 + rows * 19) / 2);
        int x = width / 2 - 125;

        knob("«", Gfx.GRAY, width / 2 - W / 2 + 4, top + 3, 16, 14, () -> minecraft.setScreen(new MenuScreen()));
        knob(Gamble.recording ? "● Speichern: AN" : "○ Speichern: AUS", Gamble.recording ? Gfx.GREEN : Gfx.RED,
                x, top + 25, 123, 20, () -> {
                    Gamble.recording = !Gamble.recording;
                    rebuildWidgets();
                });
        knob(Gamble.autoPay ? "● Auto-Pay: AN" : "○ Auto-Pay: AUS", Gamble.autoPay ? Gfx.GREEN : Gfx.RED,
                x + 127, top + 25, 123, 20, () -> {
                    Gamble.autoPay = !Gamble.autoPay;
                    rebuildWidgets();
                });

        int pages = Math.max(1, (Gamble.entries.size() + rows - 1) / rows);
        page = Math.max(0, Math.min(page, pages - 1));
        int y = top + 90;
        // Wer zuerst gezahlt hat, steht oben
        for (int i = page * rows; i < Gamble.entries.size() && i < (page + 1) * rows; i++, y += 19) {
            row(Gamble.entries.get(i), x, y);
        }

        y = top + 93 + rows * 19;
        knob("<", Gfx.GRAY, x, y, 24, 18, () -> {
            page--;
            rebuildWidgets();
        });
        knob(">", Gfx.GRAY, x + 28, y, 24, 18, () -> {
            page++;
            rebuildWidgets();
        });
        knob(confirmClear ? "Wirklich alles löschen?" : "Alles löschen", Gfx.RED, x + 110, y, 140, 18, () -> {
            if (confirmClear) Gamble.clear();
            confirmClear = !confirmClear;
            rebuildWidgets();
        });
    }

    private void row(Gamble.Entry e, int x, int y) {
        String base = e.name + "  $" + Parser.display(e.amount);
        boolean pending = e == Gamble.current() && Gamble.rolling();
        if (pending) {
            knob(base + "  ...", Gfx.GIVEAWAY, x, y, 230, 17, () -> {});
        } else if (!e.done()) {
            knob("▶ " + base, Gfx.BLUE, x, y, 230, 17, () -> {
                Gamble.start(e);
                rebuildWidgets();
            });
        } else if (e.won()) {
            knob("✔ " + base + "  (" + e.mine + ":" + e.theirs + ")", Gfx.GREEN, x, y, 230, 17, () -> {});
        } else {
            // Verloren: Klick kopiert die Auszahlung, falls sie nicht ankam
            String cmd = "/" + Gamble.payCommand(e);
            knob("✖ " + base + (e.paid ? "  gesendet" : "  kopieren"), e.paid ? Gfx.GRAY : Gfx.RED, x, y, 230, 17,
                    () -> minecraft.keyboardHandler.setClipboard(cmd));
        }
        knob("x", Gfx.GRAY, x + 234, y, 16, 17, () -> {
            Gamble.remove(e);
            rebuildWidgets();
        });
    }

    @Override
    public void tick() {
        if (seen != Gamble.version) rebuildWidgets();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.renderBackground(g, mouseX, mouseY, delta);
        panel(g, width / 2 - W / 2, top, W, 118 + rows * 19, Gfx.GAMBLING);
        int cx = width / 2;
        if (Gamble.showing()) {
            Gamble.Entry e = Gamble.current();
            boolean rolling = Gamble.rolling();
            dice(g, cx - 40, top + 50, rolling ? spin(0) : e.mine, !rolling && e.won(), rolling);
            dice(g, cx + 14, top + 50, rolling ? spin(4) : e.theirs, !rolling && !e.won(), rolling);
            g.drawCenteredString(font, "§lVS", cx, top + 59, 0xFFFFFFFF);
            g.drawString(font, "Du", cx - 44 - font.width("Du"), top + 59, 0xFFFFFFFF);
            g.drawString(font, Gfx.fit(font, e.name, 80), cx + 44, top + 59, 0xFFFFFFFF);
            String result = rolling ? "§7Der Bot lost aus..." : e.won() ? "§a§lYOU WIN!" : "§c§l" + e.name + " gewinnt";
            g.drawCenteredString(font, result, cx, top + 79, 0xFFFFFFFF);
        } else {
            long open = Gamble.entries.stream().filter(e -> !e.done()).count();
            g.drawCenteredString(font, Gamble.entries.size() + " gespeichert, " + open + " offen", cx, top + 55, 0xFFFFFFFF);
            g.drawCenteredString(font, "§7Klick auf eine Zahlung zum Auslosen", cx, top + 69, 0xFFFFFFFF);
        }
    }

    private static int spin(int offset) {
        return (int) ((System.currentTimeMillis() / 80 + offset) % 9) + 1;
    }

    private void dice(GuiGraphics g, int x, int y, int number, boolean winner, boolean rolling) {
        Gfx.slot(g, x, y, 26, winner ? 0xFF4ADE80 : rolling ? 0xFFF0ABFC : 0xFF64748B);
        var pose = g.pose();
        pose.pushMatrix();
        pose.translate(x + 8, y + 6);
        pose.scale(2f, 2f);
        g.drawString(font, String.valueOf(number), 0, 0, winner ? 0xFF4ADE80 : 0xFFFFFFFF);
        pose.popMatrix();
    }
}
