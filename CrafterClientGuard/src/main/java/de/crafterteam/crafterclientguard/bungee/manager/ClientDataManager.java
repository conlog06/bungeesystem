package de.crafterteam.crafterclientguard.bungee.manager;

import de.crafterteam.crafterclientguard.bungee.CrafterClientGuardBungee;

import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ClientDataManager {

    private final CrafterClientGuardBungee plugin;
    private final Map<UUID, ClientData> dataMap = new ConcurrentHashMap<>();

    public ClientDataManager(CrafterClientGuardBungee plugin) {
        this.plugin = plugin;
    }

    public ClientData getOrCreate(UUID uuid, String name) {
        return dataMap.computeIfAbsent(uuid, k -> new ClientData(uuid, name));
    }

    public ClientData get(UUID uuid) {
        return dataMap.get(uuid);
    }

    public void remove(UUID uuid) {
        dataMap.remove(uuid);
    }

    public Collection<ClientData> getAll() {
        return dataMap.values();
    }
}
