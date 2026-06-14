package de.crafterteam.craftersocial.bungee.commands;

import de.crafterteam.craftersocial.bungee.CrafterSocialBungee;
import de.crafterteam.craftersocial.bungee.manager.ClanManager;
import de.crafterteam.craftersocial.bungee.manager.ClanManager.ClanInfo;
import de.crafterteam.craftersocial.bungee.manager.ClanManager.ClanMember;
import de.crafterteam.craftersocial.bungee.manager.ClanManager.ClanRole;
import de.crafterteam.craftersocial.bungee.manager.DatabaseManager;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;

import java.util.List;

public class ClanCommand extends Command {

    private final CrafterSocialBungee plugin;

    public ClanCommand(CrafterSocialBungee plugin) {
        super("clan", null, "c");
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {
        if (!(sender instanceof ProxiedPlayer player)) {
            sender.sendMessage(c("&cNur für Spieler.")); return;
        }

        ClanManager cm = plugin.getClanManager();
        DatabaseManager dm = plugin.getDatabaseManager();
        String uuid = player.getUniqueId().toString();

        if (args.length == 0) { sendHelp(player); return; }

        switch (args[0].toLowerCase()) {

            case "create", "erstellen" -> {
                if (args.length < 3) { player.sendMessage(c("&cUsage: /clan create <Name> <Tag>")); return; }
                cm.createClan(uuid, player.getName(), args[1], args[2]).thenAccept(result -> {
                    switch (result) {
                        case "NAME_LENGTH"   -> player.sendMessage(c("&cName muss 3-32 Zeichen lang sein."));
                        case "TAG_LENGTH"    -> player.sendMessage(c("&cTag muss 2-6 Zeichen lang sein."));
                        case "NAME_INVALID"  -> player.sendMessage(c("&cName darf nur Buchstaben, Zahlen und _ enthalten."));
                        case "TAG_INVALID"   -> player.sendMessage(c("&cTag darf nur Buchstaben und Zahlen enthalten."));
                        case "ALREADY_EXISTS"-> player.sendMessage(c("&cName oder Tag ist bereits vergeben."));
                        case "ALREADY_IN_CLAN"->player.sendMessage(c("&cDu bist bereits in einem Clan."));
                        case "ERROR"         -> player.sendMessage(c("&cFehler beim Erstellen des Clans."));
                        default              -> player.sendMessage(c("&aClan &e" + args[1] + " &a[" + args[2] + "] &aerfolgreich erstellt!"));
                    }
                });
            }

            case "info" -> {
                String clanId;
                if (args.length >= 2) {
                    ClanInfo ci = cm.getClanByTag(args[1]);
                    clanId = ci != null ? ci.id() : null;
                } else {
                    clanId = cm.getClanIdByMember(uuid);
                }
                if (clanId == null) { player.sendMessage(c("&cClan nicht gefunden.")); return; }
                ClanInfo info = cm.getClanInfo(clanId);
                List<ClanMember> members = cm.getMembers(clanId);
                player.sendMessage(c("&8&m                                        "));
                player.sendMessage(c("  &b&l[" + info.tag() + "] &f" + info.name()));
                if (info.description() != null && !info.description().isEmpty())
                    player.sendMessage(c("  &7" + info.description()));
                player.sendMessage(c("  &7Owner: &f" + dm.getNameByUuid(info.ownerUuid())));
                player.sendMessage(c("  &7Mitglieder: &b" + members.size()));
                player.sendMessage(c("  &7Bank: &a" + info.bankBalance() + " Coins"));
                player.sendMessage(c(" "));
                for (ClanMember m : members) {
                    String roleColor = switch (m.role()) {
                        case OWNER    -> "§c";
                        case CO_OWNER -> "§6";
                        case ELDER    -> "§e";
                        default       -> "§7";
                    };
                    boolean online = plugin.getFriendManager().isOnline(m.uuid());
                    player.sendMessage(c("  §8• " + (online ? "§a" : "§8") + m.name() +
                        " " + roleColor + m.role().name()));
                }
                player.sendMessage(c("&8&m                                        "));
            }

            case "invite", "einladen" -> {
                if (args.length < 2) { player.sendMessage(c("&cUsage: /clan invite <Spieler>")); return; }
                String clanId = cm.getClanIdByMember(uuid);
                if (clanId == null) { player.sendMessage(c("&cDu bist in keinem Clan.")); return; }
                ClanRole role = cm.getMemberRole(clanId, uuid);
                if (role == null || !role.isAtLeast(ClanRole.ELDER)) {
                    player.sendMessage(c("&cDu brauchst mindestens die Rolle &eElder&c.")); return;
                }
                ProxiedPlayer target = ProxyServer.getInstance().getPlayer(args[1]);
                if (target == null) { player.sendMessage(c("&cSpieler nicht online.")); return; }
                String targetUuid = target.getUniqueId().toString();
                if (cm.getClanIdByMember(targetUuid) != null) {
                    player.sendMessage(c("&cDieser Spieler ist bereits in einem Clan.")); return;
                }
                ClanInfo info = cm.getClanInfo(clanId);
                boolean sent = cm.sendInvite(clanId, targetUuid, uuid);
                if (!sent) { player.sendMessage(c("&cEinladung konnte nicht gesendet werden.")); return; }
                player.sendMessage(c("&aEinladung an &e" + target.getName() + " &agesendet."));
                target.sendMessage(c("&bClan &e[" + info.tag() + "] " + info.name() +
                    " &7hat dich eingeladen! &a/clan accept " + info.tag() + " &7oder &c/clan deny"));
            }

            case "accept" -> {
                if (args.length < 2) { player.sendMessage(c("&cUsage: /clan accept <Tag>")); return; }
                ClanInfo ci = cm.getClanByTag(args[1]);
                if (ci == null) { player.sendMessage(c("&cClan nicht gefunden.")); return; }
                if (!cm.acceptInvite(ci.id(), uuid, player.getName())) {
                    player.sendMessage(c("&cKeine Einladung gefunden.")); return;
                }
                player.sendMessage(c("&aDu bist dem Clan &e[" + ci.tag() + "] " + ci.name() + " &abeigetreten!"));
                broadcastClan(ci.id(), "&e" + player.getName() + " &aist dem Clan beigetreten!");
            }

            case "leave", "verlassen" -> {
                String clanId = cm.getClanIdByMember(uuid);
                if (clanId == null) { player.sendMessage(c("&cDu bist in keinem Clan.")); return; }
                ClanRole role = cm.getMemberRole(clanId, uuid);
                if (role == ClanRole.OWNER) {
                    player.sendMessage(c("&cAls Owner musst du zuerst Leadership übertragen oder den Clan auflösen.")); return;
                }
                cm.removeMember(clanId, uuid);
                player.sendMessage(c("&7Du hast den Clan verlassen."));
                broadcastClan(clanId, "&c" + player.getName() + " &7hat den Clan verlassen.");
            }

            case "kick" -> {
                if (args.length < 2) { player.sendMessage(c("&cUsage: /clan kick <Spieler>")); return; }
                String clanId = cm.getClanIdByMember(uuid);
                if (clanId == null) { player.sendMessage(c("&cDu bist in keinem Clan.")); return; }
                ClanRole myRole = cm.getMemberRole(clanId, uuid);
                if (!myRole.isAtLeast(ClanRole.ELDER)) {
                    player.sendMessage(c("&cKeine Berechtigung.")); return;
                }
                String targetUuid = dm.getUuidByName(args[1]);
                if (targetUuid == null) { player.sendMessage(c("&cSpieler nicht gefunden.")); return; }
                ClanRole targetRole = cm.getMemberRole(clanId, targetUuid);
                if (targetRole == null) { player.sendMessage(c("&cDieser Spieler ist nicht in deinem Clan.")); return; }
                if (targetRole.getLevel() >= myRole.getLevel()) {
                    player.sendMessage(c("&cDu kannst keine Spieler mit höherer oder gleicher Rolle kicken.")); return;
                }
                cm.removeMember(clanId, targetUuid);
                player.sendMessage(c("&e" + args[1] + " &7wurde aus dem Clan gekickt."));
                broadcastClan(clanId, "&c" + args[1] + " &7wurde aus dem Clan gekickt.");
            }

            case "promote" -> {
                if (args.length < 2) { player.sendMessage(c("&cUsage: /clan promote <Spieler>")); return; }
                handleRoleChange(player, args[1], true);
            }

            case "demote" -> {
                if (args.length < 2) { player.sendMessage(c("&cUsage: /clan demote <Spieler>")); return; }
                handleRoleChange(player, args[1], false);
            }

            case "bank" -> {
                if (args.length < 3) { player.sendMessage(c("&cUsage: /clan bank <deposit|withdraw> <Betrag>")); return; }
                String clanId = cm.getClanIdByMember(uuid);
                if (clanId == null) { player.sendMessage(c("&cDu bist in keinem Clan.")); return; }
                long amount;
                try { amount = Long.parseLong(args[2]); } catch (NumberFormatException e) {
                    player.sendMessage(c("&cUngültiger Betrag.")); return;
                }
                if (amount <= 0) { player.sendMessage(c("&cBetrag muss positiv sein.")); return; }

                switch (args[1].toLowerCase()) {
                    case "deposit", "einzahlen" -> {
                        // Integrate with CrafterEconomy via plugin message
                        sendEconomyMessage(player, clanId, "CLAN_DEPOSIT", amount);
                    }
                    case "withdraw", "auszahlen" -> {
                        ClanRole role = cm.getMemberRole(clanId, uuid);
                        if (!role.isAtLeast(ClanRole.CO_OWNER)) {
                            player.sendMessage(c("&cDu brauchst mindestens Co-Owner zum Auszahlen.")); return;
                        }
                        sendEconomyMessage(player, clanId, "CLAN_WITHDRAW", amount);
                    }
                    default -> player.sendMessage(c("&cUsage: /clan bank <deposit|withdraw> <Betrag>"));
                }
            }

            case "desc", "beschreibung" -> {
                if (args.length < 2) { player.sendMessage(c("&cUsage: /clan desc <Text>")); return; }
                String clanId = cm.getClanIdByMember(uuid);
                if (clanId == null) { player.sendMessage(c("&cDu bist in keinem Clan.")); return; }
                ClanRole role = cm.getMemberRole(clanId, uuid);
                if (!role.isAtLeast(ClanRole.CO_OWNER)) {
                    player.sendMessage(c("&cKeine Berechtigung.")); return;
                }
                String desc = String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length));
                cm.setDescription(clanId, desc);
                player.sendMessage(c("&aBeschreibung aktualisiert."));
            }

            case "disband", "auflösen" -> {
                String clanId = cm.getClanIdByMember(uuid);
                if (clanId == null) { player.sendMessage(c("&cDu bist in keinem Clan.")); return; }
                if (cm.getMemberRole(clanId, uuid) != ClanRole.OWNER) {
                    player.sendMessage(c("&cNur der Owner kann den Clan auflösen.")); return;
                }
                broadcastClan(clanId, "&cDer Clan wurde aufgelöst.");
                cm.deleteClan(clanId);
            }

            default -> sendHelp(player);
        }
    }

    private void handleRoleChange(ProxiedPlayer player, String targetName, boolean promote) {
        ClanManager cm = plugin.getClanManager();
        DatabaseManager dm = plugin.getDatabaseManager();
        String uuid = player.getUniqueId().toString();
        String clanId = cm.getClanIdByMember(uuid);
        if (clanId == null) { player.sendMessage(c("&cDu bist in keinem Clan.")); return; }
        ClanRole myRole = cm.getMemberRole(clanId, uuid);
        if (!myRole.isAtLeast(ClanRole.CO_OWNER)) { player.sendMessage(c("&cKeine Berechtigung.")); return; }
        String targetUuid = dm.getUuidByName(targetName);
        if (targetUuid == null) { player.sendMessage(c("&cSpieler nicht gefunden.")); return; }
        ClanRole targetRole = cm.getMemberRole(clanId, targetUuid);
        if (targetRole == null) { player.sendMessage(c("&cNicht im Clan.")); return; }

        ClanRole[] roles = ClanRole.values(); // OWNER=0, CO_OWNER=1, ELDER=2, MEMBER=3
        // find index
        int idx = -1;
        for (int i = 0; i < roles.length; i++) if (roles[i] == targetRole) { idx = i; break; }
        int newIdx = promote ? idx - 1 : idx + 1;
        if (newIdx < 0 || newIdx >= roles.length) {
            player.sendMessage(c("&cKeine weitere " + (promote ? "Beförderung" : "Degradierung") + " möglich.")); return;
        }
        ClanRole newRole = roles[newIdx];
        if (newRole.getLevel() >= myRole.getLevel() && myRole != ClanRole.OWNER) {
            player.sendMessage(c("&cDu kannst nur zu Rollen unterhalb deiner eigenen befördern.")); return;
        }
        cm.setRole(clanId, targetUuid, newRole);
        player.sendMessage(c("&e" + targetName + " &7ist jetzt &b" + newRole.name() + "&7."));
        broadcastClan(clanId, "&e" + targetName + " &7wurde zu &b" + newRole.name() + " &7" +
            (promote ? "befördert" : "degradiert") + ".");
    }

    private void broadcastClan(String clanId, String message) {
        for (ClanMember m : plugin.getClanManager().getMembers(clanId)) {
            ProxiedPlayer mp = ProxyServer.getInstance().getPlayer(java.util.UUID.fromString(m.uuid()));
            if (mp != null) mp.sendMessage(c("&8[&6Clan&8] &7" + message));
        }
    }

    private void sendEconomyMessage(ProxiedPlayer player, String clanId, String action, long amount) {
        try {
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream out = new java.io.DataOutputStream(bos);
            out.writeUTF(action);
            out.writeUTF(player.getName());
            out.writeUTF(clanId);
            out.writeLong(amount);
            if (player.getServer() != null)
                player.getServer().sendData("crafterteam:social", bos.toByteArray());
        } catch (java.io.IOException e) { e.printStackTrace(); }
    }

    private void sendHelp(ProxiedPlayer player) {
        player.sendMessage(c("&8&m                                        "));
        player.sendMessage(c("  &6&lClan &8» &7Befehle"));
        player.sendMessage(c("  &6/clan create &f<Name> <Tag>"));
        player.sendMessage(c("  &6/clan info &f[Tag]"));
        player.sendMessage(c("  &6/clan invite &f<Spieler>"));
        player.sendMessage(c("  &6/clan accept &f<Tag> &8/ &6deny"));
        player.sendMessage(c("  &6/clan leave &8/ &6disband"));
        player.sendMessage(c("  &6/clan kick &f<Spieler>"));
        player.sendMessage(c("  &6/clan promote &f<Spieler> &8/ &6demote"));
        player.sendMessage(c("  &6/clan bank &fdepoisit|withdraw <Betrag>"));
        player.sendMessage(c("  &6/clan desc &f<Text>"));
        player.sendMessage(c("&8&m                                        "));
    }

    private TextComponent c(String s) {
        return new TextComponent(ChatColor.translateAlternateColorCodes('&', s));
    }
}
