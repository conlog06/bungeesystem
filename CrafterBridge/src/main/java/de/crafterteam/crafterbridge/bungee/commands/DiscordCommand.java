package de.crafterteam.crafterbridge.bungee.commands;

import de.crafterteam.crafterbridge.bungee.CrafterBridgeBungee;
import de.crafterteam.crafterbridge.bungee.manager.ColorUtil;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.chat.*;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

public class DiscordCommand extends Command {

    private final CrafterBridgeBungee plugin;

    public DiscordCommand(CrafterBridgeBungee plugin) {
        super("dc", null, "discord");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        String link = plugin.getConfiguration().getString("discord-link", "https://discord.gg/crafterteam");

        String[] lines = {
            "&8&m                                        ",
            "  &b&lCrafterTeam &8\u00bb &7Discord",
            " ",
            "  &7Tritt unserem Discord-Server bei:",
            "  &b" + link,
            " ",
            "&8&m                                        "
        };

        for (String line : lines) {
            sender.sendMessage(ColorUtil.color(line));
        }

        if (sender instanceof ProxiedPlayer player) {
            TextComponent msg = new TextComponent(
                ChatColor.translateAlternateColorCodes('&', "  &7[&bKlicke hier um beizutreten&7]"));
            msg.setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, link));
            // Fix: ComponentBuilder statt new BaseComponent[]{}
            msg.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                new ComponentBuilder(
                    ChatColor.translateAlternateColorCodes('&', "&7\u00d6ffnet den Discord-Link im Browser"))
                    .create()));
            player.sendMessage(msg);
        }
    }
}
