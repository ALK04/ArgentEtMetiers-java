package org.example;

import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class ArgentEtMetiers extends JavaPlugin {

    private static ArgentEtMetiers instance;
    private final HashMap<UUID, PlayerData> players = new HashMap<>();
    private File playerDataFile;
    private FileConfiguration playerDataConfig;

    // --- Ajout pour la gestion des prix journaliers ---
    private final Map<String, Integer> dailySellPrices = new HashMap<>();
    private String lastGeneratedDate = "";

    // --- Pour la gestion des faction et claim ---
    private FactionManager factionManager;

    public static ArgentEtMetiers getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        saveDefaultConfig();
        getLogger().info("DEBUG: prix config keys = " + getConfig().getConfigurationSection("prices").getKeys(false));

        // Initialisation fichier joueur
        playerDataFile = new File(getDataFolder(), "players.yml");
        if (!playerDataFile.exists()) {
            saveResource("players.yml", false);
        }
        playerDataConfig = YamlConfiguration.loadConfiguration(playerDataFile);

        Bukkit.getScheduler().runTaskTimerAsynchronously(this, this::savePlayerData, 6000L, 6000L);

        // Commandes
        getCommand("bank").setExecutor(new EconomyManager(this));
        getCommand("paid").setExecutor(new EconomyManager(this));
        getCommand("setjob").setExecutor(new JobManager(this));
        getCommand("leavejob").setExecutor(new JobManager(this));
        getCommand("jobs").setExecutor(new JobsGUI(this));
        getCommand("skill").setExecutor(new JobManager(this));
        getCommand("givemoney").setExecutor(new GiveCommand(this));
        getCommand("spawnvendor").setExecutor(new VendorCommand());

        factionManager = new FactionManager(this);
        getCommand("f").setExecutor(new FactionCommand(this, factionManager));
        getServer().getPluginManager().registerEvents(new ClaimProtectionListener(factionManager), this);

        // Listeners
        getServer().getPluginManager().registerEvents(new VendorListener(), this);
        getServer().getPluginManager().registerEvents(new VendorBuyListener(), this);
        getServer().getPluginManager().registerEvents(new JobManager(this), this);
        getServer().getPluginManager().registerEvents(new JobsGUI(this), this);

        loadPlayerData();
        generateDailyPrices(); // prix journaliers au démarrage

        getLogger().info("Plugin Argent & Métiers activé !");

        for (Player player : Bukkit.getOnlinePlayers()) {
            new TablistManager(this).setupSidebarForPlayer(player);
        }

        getLogger().info("DEBUG config.yml: " + getConfig().getKeys(true));

    }

    @Override
    public void onDisable() {
        savePlayerData();
        backupPlayerData();
        getLogger().info("Plugin Argent & Métiers désactivé !");
    }

    public PlayerData getPlayerData(UUID uuid) {
        return players.computeIfAbsent(uuid, k -> new PlayerData());
    }

    // -------------------
    // Gestion prix dynamiques
    // -------------------

    public int getBuyPrice(String itemKey) {
        return getConfig().getInt("prices." + itemKey + ".buy", 64);
    }

    public int getSellPrice(String itemKey) {
        refreshDailyPricesIfNeeded();
        int price = dailySellPrices.getOrDefault(itemKey, 0);
        getLogger().info("Prix vente pour " + itemKey + " = " + price);
        return price;
    }

    public FactionManager getFactionManager() { return factionManager; }

    public void generateDailyPrices() {
        dailySellPrices.clear();
        if (getConfig().getConfigurationSection("prices") == null) {
            getLogger().severe("La section 'prices' est introuvable dans config.yml !");
            return;
        }
        getLogger().info("DEBUG prix config: " + getConfig().getConfigurationSection("prices").getKeys(false));

        for (String key : getConfig().getConfigurationSection("prices").getKeys(false)) {
            int min = getConfig().getInt("prices." + key + ".sell-min", 28);
            int max = getConfig().getInt("prices." + key + ".sell-max", 55);
            int value = ThreadLocalRandom.current().nextInt(min, max + 1);
            dailySellPrices.put(key, value);
        }
        lastGeneratedDate = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
        getLogger().info("Prix quotidiens générés : " + dailySellPrices);
    }


    private void refreshDailyPricesIfNeeded() {
        String today = new SimpleDateFormat("yyyy-MM-dd").format(new Date());
        if (!today.equals(lastGeneratedDate)) {
            generateDailyPrices();
        }
    }

    // -------------------
    // Sauvegarde et chargement
    // -------------------

    public void savePlayerData() {
        for (UUID uuid : players.keySet()) {
            PlayerData data = players.get(uuid);
            String path = uuid.toString();
            playerDataConfig.set(path + ".balance", data.getBalance());
            if (data.getJob() != null) playerDataConfig.set(path + ".job", data.getJob().name());

            for (Job job : Job.values()) {
                playerDataConfig.set(path + ".jobs." + job.name() + ".xp", data.getXp(job));
                playerDataConfig.set(path + ".jobs." + job.name() + ".level", data.getLevel(job));
            }
        }
        try {
            playerDataConfig.save(playerDataFile);
        } catch (IOException e) {
            e.printStackTrace();
            getLogger().severe("Impossible de sauvegarder players.yml !");
        }
    }

    public void loadPlayerData() {
        if (!playerDataFile.exists()) return;

        for (String key : playerDataConfig.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                PlayerData data = new PlayerData();
                data.addBalance(playerDataConfig.getDouble(key + ".balance"));
                String jobStr = playerDataConfig.getString(key + ".job", null);
                if (jobStr != null) {
                    try {
                        data.setJob(Job.valueOf(jobStr));
                    } catch (IllegalArgumentException ignored) {}
                }

                if (playerDataConfig.contains(key + ".jobs")) {
                    for (String jobKey : playerDataConfig.getConfigurationSection(key + ".jobs").getKeys(false)) {
                        try {
                            Job job = Job.valueOf(jobKey);
                            int xp = playerDataConfig.getInt(key + ".jobs." + jobKey + ".xp", 0);
                            int level = playerDataConfig.getInt(key + ".jobs." + jobKey + ".level", 1);

                            data.addXp(job, xp);
                            for (int i = 1; i < level; i++) {
                                data.levelUp(job);
                            }
                        } catch (IllegalArgumentException ignored) {}
                    }
                }

                players.put(uuid, data);
            } catch (IllegalArgumentException ex) {
                getLogger().warning("Clé non-UUID ignorée dans players.yml: " + key);
            }
        }
    }

    // -------------------
    // Backup automatique
    // -------------------
    public void backupPlayerData() {
        File backupDir = new File(getDataFolder(), "backups");
        if (!backupDir.exists()) backupDir.mkdirs();

        String timestamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss").format(new Date());
        File backupFile = new File(backupDir, "players_backup_" + timestamp + ".yml");

        try {
            playerDataConfig.save(playerDataFile);

            YamlConfiguration configCopy = YamlConfiguration.loadConfiguration(playerDataFile);
            configCopy.save(backupFile);

            getLogger().info("Backup des données joueurs effectué : " + backupFile.getName());
        } catch (IOException e) {
            e.printStackTrace();
            getLogger().severe("Impossible de créer le backup !");
        }
    }
}
