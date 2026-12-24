package de.auctionmod;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class AuctionMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();
        Gamble.init(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("auctionmod-gambling.json"));

        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("auctionmod", "main"));
        KeyMapping open = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.auctionmod.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (Event.current != null) Event.current.tick();
            Gamble.Entry result = Gamble.tick();
            if (result != null && client.player != null) {
                client.player.displayClientMessage(Component.literal(result.won()
                        ? "§6[Gambling] §a§lYOU WIN! §f" + result.mine + " vs " + result.theirs + " gegen " + result.name
                        : "§6[Gambling] §c§l" + result.name + " §fhat die höhere Zahl und gewinnt: "
                                + result.theirs + " vs " + result.mine), false);
                String command = Gamble.claimPayout(result);
                if (command != null) {
                    client.player.connection.sendCommand(command);
                    client.player.displayClientMessage(Component.literal("§6[Gambling] §7Gesendet: /" + command), false);
                    Config.log("AUSZAHLUNG /" + command);
                } else if (!result.won()) {
                    client.player.displayClientMessage(Component.literal(
                            "§6[Gambling] §eNicht automatisch bezahlt. Klick im Menü auf die rote Zeile."), false);
                }
                Config.log("GAMBLE " + result.name + " " + Parser.format(result.amount)
                        + " ich=" + result.mine + " gegner=" + result.theirs);
            }
            while (open.consumeClick()) {
                if (client.player != null && client.screen == null) {
                    Config.load();
                    client.setScreen(new MenuScreen());
                }
            }
        });

        // Zahlungen nur aus Servermeldungen, damit niemand sie per Chat faelschen kann
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return;
            String line = message.getString();
            Parser.Payment p = Parser.payment(line, Config.pay);
            if (p != null) {
                // Gebote einer laufenden Auktion kommen nicht in den Gambling-Bot
                if (Event.running() && Event.current.auction && !Event.current.finished) {
                    Event.current.pay(p.name(), p.amount());
                } else if (Gamble.record(p.name(), p.amount(), Parser.exact(line))) {
                    Config.log("GAMBLE-PAY " + p.name() + " " + Parser.format(p.amount()));
                }
                return;
            }
            if (!Event.running()) return;
            for (var pattern : Config.msg) {
                var m = pattern.matcher(Parser.clean(line));
                if (m.find()) {
                    Event.current.message(m.group("name"), m.group("text"));
                    return;
                }
            }
        });

        // Normales /msg (Vanilla) kommt als signierte Chatnachricht an
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> {
            if (!Event.running() || sender == null || signed == null) return;
            if (params.chatType().is(ChatType.MSG_COMMAND_INCOMING)) {
                Event.current.message(sender.name(), signed.signedContent());
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            if (Event.running()) Event.current.cancel();
            Gamble.recording = false;
        });

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("auctionmod", "status"), Hud::render);
    }
}
