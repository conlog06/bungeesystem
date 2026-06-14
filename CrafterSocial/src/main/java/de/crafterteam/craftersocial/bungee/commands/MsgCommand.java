package de.crafterteam.craftersocial.bungee.commands;

import de.crafterteam.craftersocial.bungee.CrafterSocialBungee;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class MsgCommand extends Command {

    private final CrafterSocialBungee plugin;
    // Last PM partner per player UUID
    private static final Map<UUID, UUID> lastPmPartner = new ConcurrentHashMap<>();

    public MsgCommand(CrafterSocialBungee plugin) {
        super("msg", null, "m", "pm", "tell");
        this.plugin = plugin;

        // Register /r (reply) as separate command
        ProxyServer.getInstance().getPluginManager().registerCommand(plugin,
            new Command("r", null) {
                @Override
                public void execute(CommandSender sender, String[] args) {
                    if (!(sender instanceof ProxiedPlayer player)) return;
                    UUID last = lastPmPartner.get(player.getUniqueId());
                    if (last == null) { player.sendMessage(c("&cKeine letzte Nachricht zum Antworten.")); return; }
                    ProxiedPlayer partner = ProxyServer.getInstance().getPlayer(last);
                    if (partner == null) { player.sendMessage(c("&cSpieler ist nicht mehr online.")); return; }
                    if (args.length == 0) { player.sendMessage(c("&cUsage: /r <Nachricht>")); return; }
                    String msg = String.join(" ", args);
                    sendPrivateMessage(player, partner, msg);
                }
            });
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (!(sender instanceof ProxiedPlayer player)) {
            sender.sendMessage(c("&cNur für Spieler.")); return;
        }
        if (args.length < 2) { player.sendMessage(c("&cUsage: /msg <Spieler> <Nachricht>")); return; }

        ProxiedPlayer target = ProxyServer.getInstance().getPlayer(args[0]);
        if (target == null || target.equals(player)) {
            player.sendMessage(c("&cSpieler nicht online.")); return;
        }

        String msg = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
        sendPrivateMessage(player, target, msg);
    }

    private void sendPrivateMessage(ProxiedPlayer from, ProxiedPlayer to, String message) {
        String sent = ChatColor.translateAlternateColorCodes('&',
            "&8[&7Du &8→ &f" + to.getName() + "&8] &7" + message);
        String received = ChatColor.translateAlternateColorCodes('&',
            "&8[&f" + from.getName() + " &8→ &7Du&8] &f" + message);

        from.sendMessage(new TextComponent(sent));
        to.sendMessage(new TextComponent(received));

        // Update reply targets
        lastPmPartner.put(from.getUniqueId(), to.getUniqueId());
        lastPmPartner.put(to.getUniqueId(), from.getUniqueId());
    }

    private TextComponent c(String s) {
        return new TextComponent(ChatColor.translateAlternateColorCodes('&', s));
    }
}
