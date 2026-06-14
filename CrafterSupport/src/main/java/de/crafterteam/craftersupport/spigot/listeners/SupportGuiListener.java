package de.crafterteam.craftersupport.spigot.listeners;

import de.crafterteam.craftersupport.spigot.CrafterSupportSpigot;
import de.crafterteam.craftersupport.spigot.gui.SupportGuiManager;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;

public class SupportGuiListener implements Listener {

    private final CrafterSupportSpigot plugin;
    private final SupportGuiManager guiManager;

    public SupportGuiListener(CrafterSupportSpigot plugin) {
        this.plugin = plugin;
        this.guiManager = plugin.getGuiManager();
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (event.getCurrentItem() == null) return;

        // ── Report Reason GUI ──────────────────────────────────────────────
        if (guiManager.isReportGui(event.getInventory())) {
            event.setCancelled(true);
            guiManager.handleReasonClick(player, event.getRawSlot());
            // After selecting reason, player must type details in chat
            guiManager.setAwaitingInput(player.getUniqueId());
        }

        // ── Admin GUI ──────────────────────────────────────────────────────
        else if (guiManager.isAdminGui(event.getInventory())) {
            event.setCancelled(true);
            int slot = event.getRawSlot();

            // Refresh button
            if (slot == 49) {
                plugin.getSupportMessenger().requestAdminGui(player);
                player.sendMessage("§7Aktualisiere Reports...");
                return;
            }

            String reportId = guiManager.getReportIdFromSlot(player, slot);
            if (reportId == null) return;

            if (event.isShiftClick()) {
                // Close report
                plugin.getSupportMessenger().closeReport(player, reportId);
                player.closeInventory();
            } else {
                // Claim report → BungeeCord teleports admin to the server
                plugin.getSupportMessenger().claimReport(player, reportId);
                player.closeInventory();
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        // If player closes report GUI without completing, clear pending state
        if (guiManager.isReportGui(event.getInventory())) {
            if (!guiManager.isAwaitingInput(player.getUniqueId())) {
                guiManager.clearPendingState(player.getUniqueId());
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (!guiManager.isAwaitingInput(player.getUniqueId())) return;

        event.setCancelled(true);
        guiManager.clearAwaitingInput(player.getUniqueId());

        String target = guiManager.getPendingTarget(player.getUniqueId());
        String reason = guiManager.getPendingReason(player.getUniqueId());
        if (target == null || reason == null) return;

        String details = PlainTextComponentSerializer.plainText().serialize(event.message());
        if (details.equalsIgnoreCase("skip")) details = "";

        guiManager.clearPendingState(player.getUniqueId());
        plugin.getSupportMessenger().submitReport(player, target, reason, details);
    }
}
