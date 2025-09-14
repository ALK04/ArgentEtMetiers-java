package org.example;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.*;

public class FactionManager {
    private final JavaPlugin plugin;
    private final Map<String, Faction> factions = new HashMap<>(); // name -> faction
    private final Map<String, String> chunkToFaction = new HashMap<>(); // chunkKey -> factionName

    private File file;
    private FileConfiguration cfg;

    public FactionManager(JavaPlugin plugin) {
        this.plugin = plugin;
        initFile();
    }
    public void removeFaction(Faction f) {
        for (String claim : new HashSet<>(f.getClaims())) unclaimChunk(f, claim);
        factions.remove(f.getName().toLowerCase());
        save();
    }

    private void initFile() {
        file = new File(plugin.getDataFolder(), "factions.yml");
        if (!file.exists()) {
            plugin.saveResource("factions.yml", false); // if you ship a default; otherwise create blank
        }
        cfg = YamlConfiguration.loadConfiguration(file);
        load();
    }

    public void load() {
        factions.clear();
        chunkToFaction.clear();
        if (!cfg.contains("factions")) return;

        for (String name : cfg.getConfigurationSection("factions").getKeys(false)) {
            String path = "factions." + name;
            try {
                UUID owner = UUID.fromString(cfg.getString(path + ".owner"));
                Faction f = new Faction(name, owner);

                if (cfg.contains(path + ".members")) {
                    for (String s : cfg.getStringList(path + ".members")) {
                        try { f.addMember(UUID.fromString(s)); } catch (Exception ignored) {}
                    }
                }

                if (cfg.contains(path + ".claims")) {
                    for (String chunkKey : cfg.getStringList(path + ".claims")) {
                        f.addClaim(chunkKey);
                        chunkToFaction.put(chunkKey, name);
                    }
                }

                if (cfg.contains(path + ".home")) {
                    String home = cfg.getString(path + ".home");
                    String[] parts = home.split(",");
                    if (parts.length >= 5) {
                        try {
                            String world = parts[0];
                            double x = Double.parseDouble(parts[1]);
                            double y = Double.parseDouble(parts[2]);
                            double z = Double.parseDouble(parts[3]);
                            float yaw = Float.parseFloat(parts[4]);
                            float pitch = Float.parseFloat(parts[5]);
                            f.setHome(new Location(Bukkit.getWorld(world), x, y, z, yaw, pitch));
                        } catch (Exception ignored) {}
                    }
                }

                factions.put(name.toLowerCase(), f);
            } catch (Exception e) {
                plugin.getLogger().warning("Erreur chargement faction " + name + " : " + e.getMessage());
            }
        }
    }

    public void save() {
        cfg.set("factions", null);
        for (Faction f : factions.values()) {
            String path = "factions." + f.getName();
            cfg.set(path + ".owner", f.getOwner().toString());
            List<String> members = new ArrayList<>();
            for (UUID u : f.getMembers()) members.add(u.toString());
            cfg.set(path + ".members", members);

            List<String> claims = new ArrayList<>(f.getClaims());
            cfg.set(path + ".claims", claims);

            if (f.getHome() != null) {
                Location h = f.getHome();
                String s = h.getWorld().getName() + "," + h.getX() + "," + h.getY() + "," + h.getZ() + "," + h.getYaw() + "," + h.getPitch();
                cfg.set(path + ".home", s);
            }
        }
        try {
            cfg.save(file);
        } catch (Exception e) {
            plugin.getLogger().severe("Impossible de sauvegarder factions.yml : " + e.getMessage());
        }
    }

    public boolean createFaction(String name, UUID owner) {
        if (factions.containsKey(name.toLowerCase())) return false;
        Faction f = new Faction(name.toLowerCase(), owner);
        factions.put(name.toLowerCase(), f);
        save();
        return true;
    }

    public Faction getFactionByName(String name) {
        return factions.get(name.toLowerCase());
    }

    public Faction getFactionByChunkKey(String chunkKey) {
        String fname = chunkToFaction.get(chunkKey);
        return fname == null ? null : factions.get(fname);
    }

    public void claimChunk(Faction f, String chunkKey) {
        f.addClaim(chunkKey);
        chunkToFaction.put(chunkKey, f.getName());
        save();
    }

    public void unclaimChunk(Faction f, String chunkKey) {
        f.removeClaim(chunkKey);
        chunkToFaction.remove(chunkKey);
        save();
    }

    public Collection<Faction> allFactions() { return factions.values(); }

    public static String chunkKeyFromCoords(String world, int chunkX, int chunkZ) {
        return world + ":" + chunkX + ":" + chunkZ;
    }

    public static String chunkKeyFromLocation(org.bukkit.Location loc) {
        return chunkKeyFromCoords(loc.getWorld().getName(), loc.getChunk().getX(), loc.getChunk().getZ());
    }
}
