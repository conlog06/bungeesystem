package de.crafterteam.crafterbridge.bungee.manager;

import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.TextComponent;

public class ColorUtil {

    public static TextComponent color(String message) {
        return new TextComponent(ChatColor.translateAlternateColorCodes('&', message));
    }

    public static String colorString(String message) {
        return ChatColor.translateAlternateColorCodes('&', message);
    }
}
