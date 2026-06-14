package de.crafterteam.crafterclientguard.spigot.listeners;

import de.crafterteam.crafterclientguard.spigot.CrafterClientGuardSpigot;
import de.crafterteam.crafterclientguard.spigot.checks.*;
import de.crafterteam.crafterclientguard.spigot.manager.AntiHackManager;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.*;

import java.util.UUID;

public class AntiHackListener implements Listener {

    private final CrafterClientGuardSpigot plugin;
    private final AntiHackManager mgr;

    public AntiHackListener(CrafterClientGuardSpigot plugin) {
        this.plugin = plugin;
        this.mgr = plugin.getAntiHackManager();
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Player player)) return;

        KillAuraCheck kac = (KillAuraCheck) mgr.getCheck("KillAura");
        if (kac != null) kac.onAttack(player, event.getEntity());

        ReachCheck rc = (ReachCheck) mgr.getCheck("Reach");
        if (rc != null) rc.onAttack(player, event.getEntity());

        VelocityCheck vc = (VelocityCheck) mgr.getCheck("Velocity");
        if (vc != null) vc.onDamage(event);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (event.getFrom().getX() == event.getTo().getX()
            && event.getFrom().getY() == event.getTo().getY()
            && event.getFrom().getZ() == event.getTo().getZ()) return;

        FlyCheck fc = (FlyCheck) mgr.getCheck("Fly");
        if (fc != null) fc.onMove(player);

        SpeedCheck sc = (SpeedCheck) mgr.getCheck("Speed");
        if (sc != null) sc.onMove(player);

        NoFallCheck nfc = (NoFallCheck) mgr.getCheck("NoFall");
        if (nfc != null) nfc.onMove(player);

        VelocityCheck vc = (VelocityCheck) mgr.getCheck("Velocity");
        if (vc != null) vc.onMove(player, event.getTo().getY() - event.getFrom().getY());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        ScaffoldCheck sc = (ScaffoldCheck) mgr.getCheck("Scaffold");
        if (sc != null) sc.onBlockPlace(event.getPlayer(), event);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onArmSwing(PlayerAnimationEvent event) {
        if (event.getAnimationType() != PlayerAnimationType.ARM_SWING) return;
        AutoClickerCheck acc = (AutoClickerCheck) mgr.getCheck("AutoClicker");
        if (acc != null) acc.onClick(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFallDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        NoFallCheck nfc = (NoFallCheck) mgr.getCheck("NoFall");
        if (nfc != null) nfc.onFallDamage(event);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        plugin.getViolationManager().clearPlayer(uuid);
        for (var check : mgr.getChecks()) {
            if (check instanceof KillAuraCheck c) c.clearPlayer(uuid);
            if (check instanceof FlyCheck c)      c.clearPlayer(uuid);
            if (check instanceof SpeedCheck c)    c.clearPlayer(uuid);
            if (check instanceof ScaffoldCheck c) c.clearPlayer(uuid);
            if (check instanceof AutoClickerCheck c) c.clearPlayer(uuid);
            if (check instanceof NoFallCheck c)   c.clearPlayer(uuid);
        }
    }
}
