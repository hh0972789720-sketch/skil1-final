package vn.cavoi.ultimateskills;

import vn.cavoi.ultimateskills.command.SkillCommand;
import vn.cavoi.ultimateskills.command.SkinItemCommand;
import vn.cavoi.ultimateskills.gui.SkillGuiManager;
import vn.cavoi.ultimateskills.gui.SkinGuiManager;
import vn.cavoi.ultimateskills.listener.SkillInteractListener;
import vn.cavoi.ultimateskills.manager.ConfigManager;
import vn.cavoi.ultimateskills.manager.CooldownManager;
import vn.cavoi.ultimateskills.manager.ProtectionManager;
import vn.cavoi.ultimateskills.manager.SkillManager;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class CaVoiUltimateSkills extends JavaPlugin {
    private ConfigManager configManager;
    private CooldownManager cooldownManager;
    private ProtectionManager protectionManager;
    private SkillManager skillManager;
    private SkillGuiManager guiManager;
    private SkinGuiManager skinGuiManager;

    @Override
    public void onEnable() {
        this.configManager = new ConfigManager(this);
        this.cooldownManager = new CooldownManager();
        this.protectionManager = new ProtectionManager(configManager);
        this.skillManager = new SkillManager(this, configManager, cooldownManager, protectionManager);
        this.guiManager = new SkillGuiManager(configManager, cooldownManager, skillManager);
        this.skinGuiManager = new SkinGuiManager(this, configManager);

        SkillCommand skillCommand = new SkillCommand(configManager, cooldownManager, skillManager, guiManager);
        PluginCommand command = getCommand("skill");
        if (command != null) {
            command.setExecutor(skillCommand);
            command.setTabCompleter(skillCommand);
        }

        SkinItemCommand skinItemCommand = new SkinItemCommand(configManager, skinGuiManager);
        PluginCommand skinCmd = getCommand("skinitem");
        if (skinCmd != null) {
            skinCmd.setExecutor(skinItemCommand);
            skinCmd.setTabCompleter(skinItemCommand);
        }

        getServer().getPluginManager().registerEvents(
                new SkillInteractListener(configManager, protectionManager, skillManager, guiManager, skinGuiManager),
                this
        );

        getLogger().info("CaVoiUltimateSkills v1.0.0 da san sang! Dung /skill <ten skill> khi cam vat pham bat ky tren tay.");
    }

    @Override
    public void onDisable() {
        if (skillManager != null) {
            skillManager.cleanupAll();
        }
        if (cooldownManager != null) {
            cooldownManager.clearAll();
        }
        getLogger().info("CaVoiUltimateSkills da tat va don dep toan bo Display Entity & Sculk snapshot.");
    }
}
