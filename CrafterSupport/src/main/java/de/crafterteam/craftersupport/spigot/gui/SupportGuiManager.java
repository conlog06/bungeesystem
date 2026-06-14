package de.crafterteam.craftersupport.spigot.gui;

import de.crafterteam.craftersupport.spigot.CrafterSupportSpigot;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class SupportGuiManager {

    private final CrafterSupportSpigot plugin;
    // Track open GUIs by player UUID
    private final Map<UUID, ReportGuiHolder> reportGuis = new HashMap<>();
    private final Map<UUID, AdminGuiHolder> adminGuis = new HashMap<>();

    // Track pending report state per player
    private final Map<UUID, String> pendingTarget = new HashMap<>();
    private final Map<UUID, String> pendingReason = new HashMap<>();
    private final Map<UUID, List<String>> availableReasons = new HashMap<>();

    // Admin GUI: track which report each slot corresponds to
    private final Map<UUID, Map<Integer, String>> adminSlotReportId = new HashMap<>();

    public SupportGuiManager(CrafterSupportSpigot plugin) {
        this.plugin = plugin;
    }

    // ─── Player Report GUI ────────────────────────────────────────────────────

    public void openReasonGUI(Player player, String targetName, List<String> reasons) {
        pendingTarget.put(player.getUniqueId(), targetName);
        availableReasons.put(player.getUniqueId(), reasons);

        int size = Math.max(9, ((reasons.size() / 9) + 1) * 9);
        ReportGuiHolder holder = new ReportGuiHolder();
        Inventory gui = Bukkit.createInventory(holder, size,
            "§c§lReport: §f" + targetName);
        holder.setInventory(gui);

        // Fill border
        ItemStack gray = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 0; i < size; i++) gui.setItem(i, gray);

        // Reason items
        Material[] icons = {
            Material.DIAMOND_SWORD, Material.SNOWBALL, Material.BOOK, Material.TNT,
            Material.BARRIER, Material.ZOMBIE_SPAWN_EGG, Material.ANVIL, Material.COMPASS,
            Material.POISONOUS_POTATO, Material.WITHER_SKELETON_SKULL
        };
        for (int i = 0; i < reasons.size(); i++) {
            Material mat = icons[i % icons.length];
            gui.setItem(i + 1, createItem(mat, "§c" + reasons.get(i),
                "§7Klicke um diesen Grund zu wählen"));
        }

        player.openInventory(gui);
        reportGuis.put(player.getUniqueId(), holder);
    }

    public void handleReasonClick(Player player, int slot) {
        List<String> reasons = availableReasons.get(player.getUniqueId());
        if (reasons == null) return;
        int reasonIndex = slot - 1;
        if (reasonIndex < 0 || reasonIndex >= reasons.size()) return;

        String reason = reasons.get(reasonIndex);
        pendingReason.put(player.getUniqueId(), reason);

        player.closeInventory();
        player.sendMessage("§aDu hast gewählt: §e" + reason);
        player.sendMessage("§7Schreibe jetzt Details im Chat (oder §f'skip' §7zum Überspringen):");

        // Start chat input (simple approach: store state, handle in chat event)
        // The SupportGuiListener handles the chat input
    }

    // ─── Admin GUI ─────────────────────────────────────────────────────────────

    public void openAdminGUI(Player admin, List<AdminReportEntry> reports) {
        int size = Math.max(54, ((reports.size() / 9) + 2) * 9);
        size = Math.min(54, size); // Max 54 slots

        AdminGuiHolder holder = new AdminGuiHolder();
        Inventory gui = Bukkit.createInventory(holder, size, "§c§lSupport §8» §7Offene Reports");
        holder.setInventory(gui);

        ItemStack gray = createItem(Material.GRAY_STAINED_GLASS_PANE, " ");
        for (int i = 45; i < 54; i++) gui.setItem(i, gray);

        Map<Integer, String> slotMap = new HashMap<>();

        for (int i = 0; i < Math.min(reports.size(), 45); i++) {
            AdminReportEntry r = reports.get(i);
            Material mat = r.status().equals("IN_PROGRESS") ? Material.YELLOW_WOOL : Material.RED_WOOL;
            String claimedBy = r.claimedBy().isEmpty() ? "§7Niemand" : "§e" + r.claimedBy();

            ItemStack item = createItem(mat, "§c" + r.id() + " §8| §f" + r.targetName(),
                "§7Reporter: §f" + r.reporterName(),
                "§7Grund: §c" + r.reason(),
                "§7Server: §b" + r.server(),
                "§7Zeit: §f" + r.time(),
                "§7Status: §e" + r.status(),
                "§7Bearbeitet von: " + claimedBy,
                "",
                "§aKlicken um zu übernehmen & Server zu joinen",
                "§cShift+Klick um zu schließen");

            gui.setItem(i, item);
            slotMap.put(i, r.id());
        }

        // Refresh button
        gui.setItem(49, createItem(Material.LIME_DYE, "§aAktualisieren", "§7Klicke um die Liste zu aktualisieren"));

        admin.openInventory(gui);
        adminGuis.put(admin.getUniqueId(), holder);
        adminSlotReportId.put(admin.getUniqueId(), slotMap);
    }

    public String getReportIdFromSlot(Player admin, int slot) {
        Map<Integer, String> map = adminSlotReportId.get(admin.getUniqueId());
        return map != null ? map.get(slot) : null;
    }

    // ─── GUI checks ───────────────────────────────────────────────────────────

    public boolean isReportGui(Inventory inv) {
        return inv.getHolder() instanceof ReportGuiHolder;
    }

    public boolean isAdminGui(Inventory inv) {
        return inv.getHolder() instanceof AdminGuiHolder;
    }

    // ─── Pending state ────────────────────────────────────────────────────────

    public String getPendingTarget(UUID uuid) { return pendingTarget.get(uuid); }
    public String getPendingReason(UUID uuid) { return pendingReason.get(uuid); }
    public void clearPendingState(UUID uuid) {
        pendingTarget.remove(uuid);
        pendingReason.remove(uuid);
        availableReasons.remove(uuid);
    }

    // Tracks players waiting for chat input
    private final Set<UUID> awaitingChatInput = new HashSet<>();
    public void setAwaitingInput(UUID uuid) { awaitingChatInput.add(uuid); }
    public boolean isAwaitingInput(UUID uuid) { return awaitingChatInput.contains(uuid); }
    public void clearAwaitingInput(UUID uuid) { awaitingChatInput.remove(uuid); }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private ItemStack createItem(Material mat, String name, String... lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(name);
        if (lore.length > 0) meta.setLore(Arrays.asList(lore));
        item.setItemMeta(meta);
        return item;
    }

    // ─── Data record ─────────────────────────────────────────────────────────

    public record AdminReportEntry(String id, String reporterName, String targetName,
                                   String reason, String server, String time,
                                   String status, String claimedBy) {}
}
