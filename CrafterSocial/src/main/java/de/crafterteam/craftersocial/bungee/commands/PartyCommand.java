package de.crafterteam.craftersocial.bungee.commands;

import de.crafterteam.craftersocial.bungee.CrafterSocialBungee;
import de.crafterteam.craftersocial.bungee.manager.PartyManager;
import de.crafterteam.craftersocial.bungee.manager.PartyManager.Party;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.*;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

public class PartyCommand extends Command {

    private final CrafterSocialBungee plugin;

    public PartyCommand(CrafterSocialBungee plugin) {
        super("party", null, "p");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (!(sender instanceof ProxiedPlayer player)) {
            sender.sendMessage(c("&cNur für Spieler.")); return;
        }

        PartyManager pm = plugin.getPartyManager();
        String uuid = player.getUniqueId().toString();

        if (args.length == 0) { sendHelp(player); return; }

        switch (args[0].toLowerCase()) {

            case "invite", "einladen" -> {
                if (args.length < 2) { player.sendMessage(c("&cUsage: /party invite <Spieler>")); return; }
                ProxiedPlayer target = ProxyServer.getInstance().getPlayer(args[1]);
                if (target == null) { player.sendMessage(c("&cSpieler nicht online.")); return; }
                if (target.equals(player)) { player.sendMessage(c("&cDu kannst dich nicht selbst einladen.")); return; }
                String targetUuid = target.getUniqueId().toString();
                boolean sent = pm.invite(uuid, targetUuid);
                if (!sent) {
                    player.sendMessage(c("&cEinladung konnte nicht gesendet werden. (Spieler bereits in Party oder Party voll)"));
                    return;
                }
                player.sendMessage(c("&aEinladung an &e" + target.getName() + " &agesendet."));

                // Notify with clickable buttons
                TextComponent msg = new TextComponent(ChatColor.translateAlternateColorCodes('&',
                    "&9[Party] &e" + player.getName() + " &7hat dich in eine Party eingeladen! "));
                TextComponent accept = new TextComponent(ChatColor.translateAlternateColorCodes('&', "&a[Annehmen]"));
                accept.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/party accept"));
                accept.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,
                    new BaseComponent[]{new TextComponent(ChatColor.translateAlternateColorCodes('&', "&aParty beitreten"))}));
                TextComponent deny = new TextComponent(ChatColor.translateAlternateColorCodes('&', " &c[Ablehnen]"));
                deny.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/party deny"));
                msg.addExtra(accept); msg.addExtra(deny);
                target.sendMessage(msg);
            }

            case "accept" -> {
                if (!pm.hasPendingInvite(uuid)) {
                    player.sendMessage(c("&cKeine Party-Einladung gefunden.")); return;
                }
                boolean joined = pm.acceptInvite(uuid, player.getName());
                if (!joined) player.sendMessage(c("&cEinladung abgelaufen oder ungültig."));
                else player.sendMessage(c("&aDu bist der Party beigetreten!"));
            }

            case "deny" -> {
                boolean denied = pm.denyInvite(uuid);
                player.sendMessage(c(denied ? "&7Einladung abgelehnt." : "&cKeine Einladung gefunden."));
            }

            case "leave", "verlassen" -> {
                boolean left = pm.leaveParty(uuid, player.getName());
                if (!left) player.sendMessage(c("&cDu bist in keiner Party."));
            }

            case "kick" -> {
                if (args.length < 2) { player.sendMessage(c("&cUsage: /party kick <Spieler>")); return; }
                String targetUuid = plugin.getDatabaseManager().getUuidByName(args[1]);
                if (targetUuid == null) { player.sendMessage(c("&cSpieler nicht gefunden.")); return; }
                boolean kicked = pm.kickFromParty(uuid, targetUuid);
                player.sendMessage(c(kicked ? "&c" + args[1] + " &7wurde gekickt." : "&cFehler beim Kicken."));
            }

            case "list" -> {
                Party party = pm.getParty(uuid);
                if (party == null) { player.sendMessage(c("&cDu bist in keiner Party.")); return; }
                player.sendMessage(c("&9&lParty &8(" + party.size() + " Mitglieder)"));
                for (String mUuid : party.getMembers()) {
                    String name = plugin.getDatabaseManager().getNameByUuid(mUuid);
                    boolean isLeader = party.isLeader(mUuid);
                    player.sendMessage(c("  §8• " + (isLeader ? "§e★ " : "") + "§f" + name));
                }
            }

            case "chat", "c" -> {
                if (args.length < 2) { player.sendMessage(c("&cUsage: /party chat <Nachricht>")); return; }
                if (!pm.isInParty(uuid)) { player.sendMessage(c("&cDu bist in keiner Party.")); return; }
                String msg = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
                pm.sendPartyChat(uuid, player.getName(), msg);
            }

            case "transfer" -> {
                if (args.length < 2) { player.sendMessage(c("&cUsage: /party transfer <Spieler>")); return; }
                String targetUuid = plugin.getDatabaseManager().getUuidByName(args[1]);
                if (targetUuid == null) { player.sendMessage(c("&cSpieler nicht gefunden.")); return; }
                boolean transferred = pm.transferLeader(uuid, targetUuid);
                player.sendMessage(c(transferred ? "&aLeadership an &e" + args[1] + " &aübertragen." : "&cFehler."));
            }

            case "warp" -> {
                // Party leader warps everyone to their current server
                Party party = pm.getParty(uuid);
                if (party == null) { player.sendMessage(c("&cDu bist in keiner Party.")); return; }
                if (!party.isLeader(uuid)) { player.sendMessage(c("&cNur der Party-Leader kann warpen.")); return; }
                if (player.getServer() == null) return;
                String serverName = player.getServer().getInfo().getName();
                net.md_5.bungee.api.config.ServerInfo si = ProxyServer.getInstance().getServerInfo(serverName);
                if (si == null) return;
                for (String mUuid : party.getMembers()) {
                    if (!mUuid.equals(uuid)) {
                        ProxiedPlayer mp = ProxyServer.getInstance().getPlayer(java.util.UUID.fromString(mUuid));
                        if (mp != null) {
                            mp.connect(si);
                            mp.sendMessage(c("&9[Party] &7Du wurdest zu &e" + player.getName() + " &7auf &b" + serverName + " &7gewarpt."));
                        }
                    }
                }
                player.sendMessage(c("&9[Party] &aAlle Mitglieder wurden zu dir gewarpt."));
            }

            default -> sendHelp(player);
        }
    }

    private void sendHelp(ProxiedPlayer player) {
        player.sendMessage(c("&8&m                                        "));
        player.sendMessage(c("  &9&lParty &8» &7Befehle"));
        player.sendMessage(c("  &9/party invite &f<Spieler>"));
        player.sendMessage(c("  &9/party accept &8/ &9deny"));
        player.sendMessage(c("  &9/party leave &8/ &9list"));
        player.sendMessage(c("  &9/party kick &f<Spieler>"));
        player.sendMessage(c("  &9/party chat &f<Nachricht>"));
        player.sendMessage(c("  &9/party warp &8— &7Alle zum Leader warpen"));
        player.sendMessage(c("  &9/party transfer &f<Spieler>"));
        player.sendMessage(c("&8&m                                        "));
    }

    private TextComponent c(String s) {
        return new TextComponent(ChatColor.translateAlternateColorCodes('&', s));
    }
}
