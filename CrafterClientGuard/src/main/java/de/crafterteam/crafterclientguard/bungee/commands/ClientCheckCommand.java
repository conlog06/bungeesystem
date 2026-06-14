package de.crafterteam.crafterclientguard.bungee.commands;

import de.crafterteam.crafterclientguard.bungee.CrafterClientGuardBungee;
import de.crafterteam.crafterclientguard.bungee.manager.ClientData;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

public class ClientCheckCommand extends Command {

    private final CrafterClientGuardBungee plugin;

    public ClientCheckCommand(CrafterClientGuardBungee plugin) {
        super("clientcheck", "crafterteam.clientguard.admin", "cc", "modcheck");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (args.length == 0) {
            // List all players with client info
            sender.sendMessage(new TextComponent(ChatColor.translateAlternateColorCodes('&',
                "&8&m                                        ")));
            sender.sendMessage(new TextComponent(ChatColor.translateAlternateColorCodes('&',
                "  &b&lClientGuard &8» &7Spieler-Übersicht")));
            sender.sendMessage(new TextComponent(" "));

            for (ClientData data : plugin.getClientDataManager().getAll()) {
                String line = "  &8• &f" + data.getPlayerName() +
                    " &8| &7" + data.getClientType().name() +
                    " &8| &7Mods: &b" + data.getDetectedMods().size() +
                    (data.hasIllegalMods() ? " &8| &cVERSTOSS: " + data.getBlockedMods().size() : "");
                sender.sendMessage(new TextComponent(ChatColor.translateAlternateColorCodes('&', line)));
            }
            sender.sendMessage(new TextComponent(ChatColor.translateAlternateColorCodes('&',
                "&8&m                                        ")));
            return;
        }

        // /clientcheck <player>
        String targetName = args[0];
        ProxiedPlayer target = ProxyServer.getInstance().getPlayer(targetName);
        if (target == null) {
            sender.sendMessage(new TextComponent(ChatColor.translateAlternateColorCodes('&',
                "&cSpieler &e" + targetName + " &cnicht online.")));
            return;
        }

        ClientData data = plugin.getClientDataManager().get(target.getUniqueId());
        if (data == null) {
            sender.sendMessage(new TextComponent(ChatColor.translateAlternateColorCodes('&',
                "&cKeine Client-Daten für &e" + targetName + " &cverfügbar.")));
            return;
        }

        // Detailed view
        sender.sendMessage(new TextComponent(ChatColor.translateAlternateColorCodes('&',
            "&8&m                                        ")));
        sender.sendMessage(new TextComponent(ChatColor.translateAlternateColorCodes('&',
            "  &b&lClientGuard &8» &f" + data.getPlayerName())));
        sender.sendMessage(new TextComponent(ChatColor.translateAlternateColorCodes('&',
            "  &7Client: &b" + data.getClientType().name() + " &8" + data.getClientVersion())));
        sender.sendMessage(new TextComponent(ChatColor.translateAlternateColorCodes('&',
            "  &7Erkannte Mods &8(" + data.getDetectedMods().size() + ")&7:")));
        for (String mod : data.getDetectedMods()) {
            boolean blocked = data.getBlockedMods().stream().anyMatch(b -> b.contains(mod));
            sender.sendMessage(new TextComponent(ChatColor.translateAlternateColorCodes('&',
                "    " + (blocked ? "&c✗ " : "&a✓ ") + mod)));
        }
        if (data.hasIllegalMods()) {
            sender.sendMessage(new TextComponent(ChatColor.translateAlternateColorCodes('&',
                "  &c&lVERSTOSSE: " + String.join(", ", data.getBlockedMods()))));
        }
        sender.sendMessage(new TextComponent(ChatColor.translateAlternateColorCodes('&',
            "&8&m                                        ")));
    }
}
