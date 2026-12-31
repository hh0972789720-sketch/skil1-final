package dev.daynightguard;

import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class DayNightGuardPlugin extends JavaPlugin {

    private CycleManager cycleManager;
    private SpecialDropManager specialDropManager;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.cycleManager = new CycleManager(this);
        this.cycleManager.loadConfigAndStart();

        this.specialDropManager = new SpecialDropManager(this);
        this.specialDropManager.loadAndStart();

        Bukkit.getPluginManager().registerEvents(new DeathListener(this, cycleManager), this);
        Bukkit.getPluginManager().registerEvents(cycleManager, this);

        PluginCommand cmd = getCommand("daynight");
        if (cmd != null) {
            DayNightCommand handler = new DayNightCommand(this, cycleManager);
            cmd.setExecutor(handler);
            cmd.setTabCompleter(handler);
        }

        SpecialDropGUI specialDropGUI = new SpecialDropGUI(this, specialDropManager);

        PluginCommand vpCmd = getCommand("vatphamdacbiet");
        if (vpCmd != null) {
            SpecialDropCommand vpHandler = new SpecialDropCommand(this, specialDropManager, specialDropGUI);
            vpCmd.setExecutor(vpHandler);
            vpCmd.setTabCompleter(vpHandler);
        }

        PluginCommand addVpCmd = getCommand("themvatphamdacbiet");
        if (addVpCmd != null) {
            AddSpecialDropCommand addVpHandler = new AddSpecialDropCommand(this, specialDropManager);
            addVpCmd.setExecutor(addVpHandler);
            addVpCmd.setTabCompleter(addVpHandler);
        }

        getLogger().info("DayNightGuard v" + getDescription().getVersion()
                + " da khoi dong! Chu ki: Sang " + cycleManager.getDayMinutes()
                + "p / Toi " + cycleManager.getNightMinutes()
                + "p | Vat pham dac biet moi " + specialDropManager.getIntervalMinutes() + "p.");
    }

    @Override
    public void onDisable() {
        if (cycleManager != null) {
            cycleManager.shutdown();
        }
        if (specialDropManager != null) {
            specialDropManager.shutdown();
        }
    }

    public CycleManager getCycleManager() {
        return cycleManager;
    }

    public SpecialDropManager getSpecialDropManager() {
        return specialDropManager;
    }
}
