package de.crafterteam.craftersocial.bungee.commands;

import de.crafterteam.craftersocial.bungee.CrafterSocialBungee;
import de.crafterteam.craftersocial.bungee.manager.DatabaseManager;
import de.crafterteam.craftersocial.bungee.manager.FriendManager;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.*;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

public class FriendCommand extends Command {

    private final CrafterSocialBungee plugin;

    public FriendCommand(CrafterSocialBungee plugin) {
        super("friend", null, "f", "freund");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (!(sender instanceof ProxiedPlayer player)) {
            sender.sendMessage(c("&cNur für Spieler.")); return;
        }
        if (args.length == 0) { sendHelp(player); return; }

        FriendManager fm = plugin.getFriendManager();
        DatabaseManager dm = plugin.getDatabaseManager();
        String uuid = player.getUniqueId().toString();

        switch (args[0].toLowerCase()) {
            case "add" -> {
                if (args.length < 2) { player.sendMessage(c("&cUsage: /friend add <Spieler>")); return; }
                ProxiedPlayer target = ProxyServer.getInstance().getPlayer(args[1]);
                if (target == null) { player.sendMessage(c("&cSpieler nicht online.")); return; }
                if (target.equals(player)) { player.sendMessage(c("&cDu kannst dir selbst keine Anfrage schicken.")); return; }
                String targetUuid = target.getUniqueId().toString();
                fm.sendRequest(uuid, targetUuid).thenAccept(success -> {
                    if (!success) { player.sendMessage(c("&cBereits befreundet oder Anfrage läuft bereits.")); return; }
                    player.sendMessage(c("&aAnfrage an &e" + target.getName() + " &agesendet!"));
                    TextComponent msg = new TextComponent(ChatColor.translateAlternateColorCodes('&',
                        "&b" + player.getName() + " &7hat dir eine Freundschaftsanfrage geschickt! "));
                    TextComponent accept = new TextComponent(ChatColor.translateAlternateColorCodes('&', "&a[Annehmen]"));
                    accept.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/friend accept " + player.getName()));
                    TextComponent deny = new TextComponent(ChatColor.translateAlternateColorCodes('&', " &c[Ablehnen]"));
                    deny.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/friend deny " + player.getName()));
                    msg.addExtra(accept); msg.addExtra(deny);
                    target.sendMessage(msg);
                });
            }
            case "accept" -> {
                if (args.length < 2) { player.sendMessage(c("&cUsage: /friend accept <Spieler>")); return; }
                String fromUuid = dm.getUuidByName(args[1]);
                if (fromUuid == null) { player.sendMessage(c("&cSpieler nicht gefunden.")); return; }
                fm.acceptRequest(fromUuid, uuid).thenAccept(success -> {
                    if (!success) { player.sendMessage(c("&cKeine Anfrage von &e" + args[1] + " &cgefunden.")); return; }
                    player.sendMessage(c("&aDu bist jetzt mit &e" + args[1] + " &abefreundet!"));
                    ProxiedPlayer from = ProxyServer.getInstance().getPlayer(args[1]);
                    if (from != null) from.sendMessage(c("&e" + player.getName() + " &ahat deine Anfrage angenommen!"));
                });
            }
            case "deny" -> {
                if (args.length < 2) { player.sendMessage(c("&cUsage: /friend deny <Spieler>")); return; }
                String fromUuid = dm.getUuidByName(args[1]);
                if (fromUuid == null) { player.sendMessage(c("&cSpieler nicht gefunden.")); return; }
                fm.denyRequest(fromUuid, uuid).thenAccept(s ->
                    player.sendMessage(c(s ? "&7Anfrage abgelehnt." : "&cKeine Anfrage gefunden.")));
            }
            case "remove" -> {
                if (args.length < 2) { player.sendMessage(c("&cUsage: /friend remove <Spieler>")); return; }
                String targetUuid = dm.getUuidByName(args[1]);
                if (targetUuid == null) { player.sendMessage(c("&cSpieler nicht gefunden.")); return; }
                fm.removeFriend(uuid, targetUuid).thenAccept(s ->
                    player.sendMessage(c(s ? "&7&e" + args[1] + " &7entfernt." : "&cNicht dein Freund.")));
            }
            case "list" -> {
                fm.getFriends(uuid).thenAccept(friends -> {
                    player.sendMessage(c("&8&m                                        "));
                    player.sendMessage(c("  &b&lFreunde &8(" + friends.size() + ")"));
                    if (friends.isEmpty()) { player.sendMessage(c("  &7Noch keine Freunde.")); }
                    else {
                        for (String fUuid : friends) {
                            boolean online = fm.isOnline(fUuid);
                            String name = dm.getNameByUuid(fUuid);
                            String server = online ? fm.getServer(fUuid) : null;
                            String status = online ? "§a● " + (server != null ? "§7" + server : "") : "§8● Offline";
                            TextComponent line = new TextComponent(ChatColor.translateAlternateColorCodes('&',
                                "  §8• §f" + name + " " + status + "  "));
                            if (online) {
                                TextComponent tp = new TextComponent(ChatColor.translateAlternateColorCodes('&', "§b[TP]"));
                                tp.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/friend tp " + name));
                                line.addExtra(tp);
                            }
                            player.sendMessage(line);
                        }
                    }
                    player.sendMessage(c("&8&m                                        "));
                });
            }
            case "requests" -> {
                fm.getPendingRequests(uuid).thenAccept(requests -> {
                    if (requests.isEmpty()) { player.sendMessage(c("&7Keine offenen Anfragen.")); return; }
                    player.sendMessage(c("&7Offene Anfragen: &b" + requests.size()));
                    for (String fromUuid : requests) {
                        String name = dm.getNameByUuid(fromUuid);
                        TextComponent line = new TextComponent(ChatColor.translateAlternateColorCodes('&', "  &8• &f" + name + " "));
                        TextComponent acc = new TextComponent(ChatColor.translateAlternateColorCodes('&', "&a[✔]"));
                        acc.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/friend accept " + name));
                        TextComponent den = new TextComponent(ChatColor.translateAlternateColorCodes('&', " &c[✗]"));
                        den.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/friend deny " + name));
                        line.addExtra(acc); line.addExtra(den);
                        player.sendMessage(line);
                    }
                });
            }
            case "tp" -> {
                if (args.length < 2) { player.sendMessage(c("&cUsage: /friend tp <Spieler>")); return; }
                String targetUuid = dm.getUuidByName(args[1]);
                if (targetUuid == null || !fm.areFriends(uuid, targetUuid)) {
                    player.sendMessage(c("&cNicht befreundet.")); return;
                }
                String server = fm.getServer(targetUuid);
                if (server == null) { player.sendMessage(c("&cFreund ist offline.")); return; }
                net.md_5.bungee.api.config.ServerInfo si = ProxyServer.getInstance().getServerInfo(server);
                if (si != null) { player.connect(si); player.sendMessage(c("&aTeleportiere zu &e" + args[1] + "§a...")); }
            }
            default -> sendHelp(player);
        }
    }

    private void sendHelp(ProxiedPlayer player) {
        player.sendMessage(c("&8&m                                        "));
        player.sendMessage(c("  &b&lFreunde &8» &7Befehle"));
        player.sendMessage(c("  &b/friend add &f<Spieler> &8— &7Anfrage senden"));
        player.sendMessage(c("  &b/friend accept &f<Spieler> &8— &7Annehmen"));
        player.sendMessage(c("  &b/friend deny &f<Spieler> &8— &7Ablehnen"));
        player.sendMessage(c("  &b/friend remove &f<Spieler> &8— &7Entfernen"));
        player.sendMessage(c("  &b/friend list &8— &7Freundesliste"));
        player.sendMessage(c("  &b/friend requests &8— &7Offene Anfragen"));
        player.sendMessage(c("  &b/friend tp &f<Spieler> &8— &7Teleportieren"));
        player.sendMessage(c("&8&m                                        "));
    }

    private TextComponent c(String s) {
        return new TextComponent(ChatColor.translateAlternateColorCodes('&', s));
    }
}
