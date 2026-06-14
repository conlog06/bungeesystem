package de.crafterteam.craftersupport.bungee.commands;

import de.crafterteam.craftersupport.bungee.CrafterSupportBungee;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

public class ReportCommand extends Command {

    private final CrafterSupportBungee plugin;

    public ReportCommand(CrafterSupportBungee plugin) {
        super("report", null, "melden");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (!(sender instanceof ProxiedPlayer player)) {
            sender.sendMessage(new net.md_5.bungee.api.chat.TextComponent(
                ChatColor.RED + "Nur für Spieler."));
            return;
        }

        // The actual GUI is opened on Spigot side
        // This just forwards the request via plugin message
        if (args.length == 0) {
            player.sendMessage(new net.md_5.bungee.api.chat.TextComponent(
                ChatColor.translateAlternateColorCodes('&', "&cUsage: /report <Spieler>")));
            return;
        }

        // If Spigot side handles the GUI, send plugin message
        String targetName = args[0];
        ProxiedPlayer target = net.md_5.bungee.api.ProxyServer.getInstance().getPlayer(targetName);
        if (target == null) {
            player.sendMessage(new net.md_5.bungee.api.chat.TextComponent(
                ChatColor.translateAlternateColorCodes('&', "&cSpieler &e" + targetName + " &cnicht gefunden!")));
            return;
        }

        try {
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream out = new java.io.DataOutputStream(bos);
            out.writeUTF("OPEN_REPORT_GUI_FOR");
            out.writeUTF(player.getName());
            out.writeUTF(target.getName());
            player.getServer().sendData("crafterteam:support", bos.toByteArray());
        } catch (java.io.IOException e) { e.printStackTrace(); }
    }
}
