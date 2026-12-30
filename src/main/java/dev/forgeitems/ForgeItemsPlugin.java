package dev.forgeitems;

import dev.forgeitems.ability.AbilityManager;
import dev.forgeitems.command.ForgeItemsCommand;
import dev.forgeitems.hook.PlaceholderAPIHook;
import dev.forgeitems.listener.CombatListener;
import dev.forgeitems.listener.InventoryListener;
import dev.forgeitems.listener.ItemInteractListener;
import dev.forgeitems.manager.*;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.List;

public final class ForgeItemsPlugin extends JavaPlugin {

    private static ForgeItemsPlugin instance;
    private TierManager tierManager;
    private SetManager setManager;
    private UpgradeManager upgradeManager;
    private AbilityManager abilityManager;
    private ItemManager itemManager;
    private PlayerDataManager playerDataManager;
    private CraftingStationManager stationManager;
    private Economy economy;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        saveDefaultResourceFiles();

        this.tierManager = new TierManager(this);
        this.setManager = new SetManager(this);
        this.upgradeManager = new UpgradeManager(this);
        this.abilityManager = new AbilityManager(this);
        this.itemManager = new ItemManager(this);
        this.playerDataManager = new PlayerDataManager(this);
        this.stationManager = new CraftingStationManager(this);

        reloadAll();
        setupVault();
        setupPlaceholderAPI();

        var pm = Bukkit.getPluginManager();
        pm.registerEvents(new CombatListener(this), this);
        pm.registerEvents(new ItemInteractListener(this), this);
        pm.registerEvents(new InventoryListener(this), this);

        PluginCommand command = getCommand("fi");
        if (command != null) {
            ForgeItemsCommand executor = new ForgeItemsCommand(this);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }

        // Start regeneration & action bar loop (every 20 ticks = 1s)
        playerDataManager.startTasks();

        getLogger().info("ForgeItems v" + getDescription().getVersion() + " da khoi dong! Da tai "
                + itemManager.getTotalItemCount() + " vat pham.");
    }

    @Override
    public void onDisable() {
        if (playerDataManager != null) {
            playerDataManager.shutdown();
        }
        getLogger().info("ForgeItems da tat.");
    }

    public void reloadAll() {
        reloadConfig();
        tierManager.load();
        setManager.load();
        upgradeManager.load();
        itemManager.load();
        stationManager.load();
    }

    private void saveDefaultResourceFiles() {
        List<String> defaults = List.of(
                "item-tiers.yml",
                "item-sets.yml",
                "upgrade-templates.yml"
        );
        for (String name : defaults) {
            File target = new File(getDataFolder(), name);
            if (!target.exists()) saveResource(name, false);
        }
        File itemDir = new File(getDataFolder(), "item");
        if (!itemDir.exists()) {
            itemDir.mkdirs();
            saveResource("item/sword.yml", false);
            saveResource("item/staff.yml", false);
            saveResource("item/armor.yml", false);
            saveResource("item/gem_stone.yml", false);
            saveResource("item/consumable.yml", false);
            saveResource("item/material.yml", false);
        }
        File stationDir = new File(getDataFolder(), "crafting-stations");
        if (!stationDir.exists()) {
            stationDir.mkdirs();
            saveResource("crafting-stations/tho-ren-ca-voi.yml", false);
            saveResource("crafting-stations/tho-nang-cap.yml", false);
            saveResource("crafting-stations/nha-gia-kim.yml", false);
            saveResource("crafting-stations/tho-phu-phep.yml", false);
        }
    }

    private void setupVault() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) return;
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp != null) {
            economy = rsp.getProvider();
            getLogger().info("Da ket noi Vault Economy.");
        }
    }

    private void setupPlaceholderAPI() {
        if (getServer().getPluginManager().getPlugin("PlaceholderAPI") != null) {
            new PlaceholderAPIHook(this).register();
            getLogger().info("Da dang ky PlaceholderAPI hook.");
        }
    }

    public static ForgeItemsPlugin getInstance() { return instance; }
    public TierManager getTierManager() { return tierManager; }
    public SetManager getSetManager() { return setManager; }
    public UpgradeManager getUpgradeManager() { return upgradeManager; }
    public AbilityManager getAbilityManager() { return abilityManager; }
    public ItemManager getItemManager() { return itemManager; }
    public PlayerDataManager getPlayerDataManager() { return playerDataManager; }
    public CraftingStationManager getStationManager() { return stationManager; }
    public Economy getEconomy() { return economy; }
}
