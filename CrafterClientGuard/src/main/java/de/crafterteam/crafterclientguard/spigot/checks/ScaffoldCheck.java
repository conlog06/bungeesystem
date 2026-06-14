package de.crafterteam.crafterclientguard.spigot.checks;

import de.crafterteam.crafterclientguard.spigot.CrafterClientGuardSpigot;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockPlaceEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ScaffoldCheck extends AbstractCheck {

    private final Map<UUID, List<Long>> placements = new ConcurrentHashMap<>();

    public ScaffoldCheck(CrafterClientGuardSpigot plugin) {
        super(plugin, "Scaffold");
    }

    public void onBlockPlace(Player player, BlockPlaceEvent event) {
        if (isExempt(player)) return;

        UUID uuid = player.getUniqueId();
        long now = System.currentTimeMillis();

        // ── Check A: BPS ─────────────────────────────────────────────────
        List<Long> times = placements.computeIfAbsent(uuid, k -> new ArrayList<>());
        times.add(now);
        times.removeIf(t -> now - t > 1000);

        int maxBps = plugin.getConfig().getInt("checks.Scaffold.max-bps", 8);
        if (times.size() > maxBps) {
            flag(player, "BPS " + times.size() + " > " + maxBps);
            return;
        }

        // ── Check B: Backward bridge without sneaking ─────────────────────
        if (event.getBlockAgainst().getFace(event.getBlock()) == BlockFace.UP) {
            double blockY = event.getBlock().getLocation().getY();
            double playerY = player.getLocation().getY();
            if (blockY < playerY - 0.5 && !player.isSneaking()) {
                flag(player, "Scaffold-bridge without sneaking at Y=" + blockY);
            }
        }
    }

    public void clearPlayer(UUID uuid) {
        placements.remove(uuid);
    }
}
