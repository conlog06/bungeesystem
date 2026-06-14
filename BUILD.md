# CrafterTeam BungeeCord System — Build-Anleitung

## Voraussetzungen
- Java 21+
- Maven 3.8+ (z.B. `C:\apache-maven-3.9.15\bin\mvn.cmd`)

---

## Jedes Plugin einzeln bauen

### CrafterBridge
```powershell
# BungeeCord JAR (→ in BungeeCord /plugins/)
mvn -f pom.xml clean package

# Spigot JAR (→ auf jeden Spigot-Server in /plugins/)
mvn -f pom-spigot.xml clean package
```

### CrafterSupport
```powershell
mvn -f pom-bungee.xml clean package
mvn -f pom-spigot.xml clean package
```

### CrafterClientGuard
```powershell
mvn -f pom-bungee.xml clean package
mvn -f pom-spigot.xml clean package
```

### CrafterSocial (nur BungeeCord)
```powershell
mvn -f pom-bungee.xml clean package
```

JARs landen jeweils in `target/`.

---

## Installationsreihenfolge

### BungeeCord `/plugins/`:
1. `CrafterBridge-Bungee-1.0.0.jar`
2. `CrafterSupport-Bungee-1.0.0.jar`
3. `CrafterClientGuard-Bungee-1.0.0.jar`
4. `CrafterSocial-Bungee-1.0.0.jar`

### Jeden Spigot-Server `/plugins/`:
1. `CrafterBridge-Spigot-1.0.0.jar`
2. `CrafterSupport-Spigot-1.0.0.jar`
3. `CrafterClientGuard-Spigot-1.0.0.jar`

### CrafterSocial benötigt keinen Spigot-Teil
(Alle Daten laufen über BungeeCord)

---

## BungeeCord config.yml — Wichtig!
```yaml
# In BungeeCord config.yml muss ip_forward: true sein!
ip_forward: true

servers:
  lobby:
    motd: '&1Lobby'
    address: localhost:25566
    restricted: false
  bedwars:
    motd: '&1BedWars'
    address: localhost:25567
    restricted: false

listeners:
- query_port: 25577
  host: 0.0.0.0:25565
  priorities:
  - lobby          # ← Lobby muss erste Priorität sein
  default_server: lobby
  force_default_server: true
```

## Spigot/Paper server.properties
```properties
# Alle Backend-Server müssen haben:
online-mode=false
```

## Plugin-Channels (automatisch registriert)
- `crafterteam:bridge` — Restart-Signale
- `crafterteam:support` — Report-System
- `crafterteam:clientguard` — Mod-Check
- `crafterteam:social` — Clan-Bank Economy-Bridge

