package vn.cavoi.ultimateskills.manager;

import vn.cavoi.ultimateskills.CaVoiUltimateSkills;
import vn.cavoi.ultimateskills.model.SkillType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ConfigManager {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private final CaVoiUltimateSkills plugin;
    private FileConfiguration skillsConfig;
    private File skillsFile;

    public ConfigManager(CaVoiUltimateSkills plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();

        skillsFile = new File(plugin.getDataFolder(), "skills.yml");
        if (!skillsFile.exists()) {
            plugin.saveResource("skills.yml", false);
        }
        skillsConfig = YamlConfiguration.loadConfiguration(skillsFile);
    }

    public void saveSkillsConfig() {
        try {
            skillsConfig.save(skillsFile);
        } catch (Exception ex) {
            plugin.getLogger().warning("Khong the luu skills.yml: " + ex.getMessage());
        }
    }

    public FileConfiguration getSkillsConfig() {
        return skillsConfig;
    }

    @Nullable
    public ConfigurationSection getSkillSection(SkillType type) {
        return skillsConfig.getConfigurationSection("skills." + type.getConfigKey());
    }

    public boolean isSkillEnabled(SkillType type) {
        return skillsConfig.getBoolean("skills." + type.getConfigKey() + ".enabled", true);
    }

    public void setSkillEnabled(SkillType type, boolean enabled) {
        skillsConfig.set("skills." + type.getConfigKey() + ".enabled", enabled);
        saveSkillsConfig();
    }

    public String getSkillName(SkillType type) {
        return skillsConfig.getString("skills." + type.getConfigKey() + ".display-name", type.getDefaultDisplayName());
    }

    public String getSkillPermission(SkillType type) {
        return skillsConfig.getString("skills." + type.getConfigKey() + ".permission", type.getDefaultPermission());
    }

    public double getDouble(SkillType type, String key, double fallback) {
        return skillsConfig.getDouble("skills." + type.getConfigKey() + "." + key, fallback);
    }

    public int getInt(SkillType type, String key, int fallback) {
        return skillsConfig.getInt("skills." + type.getConfigKey() + "." + key, fallback);
    }

    public boolean getBoolean(SkillType type, String key, boolean fallback) {
        return skillsConfig.getBoolean("skills." + type.getConfigKey() + "." + key, fallback);
    }

    public String getString(SkillType type, String key, String fallback) {
        return skillsConfig.getString("skills." + type.getConfigKey() + "." + key, fallback);
    }

    public Material getMaterial(SkillType type, String key, Material fallback) {
        String raw = getString(type, key, fallback.name()).toUpperCase(Locale.ROOT);
        Material mat = Material.matchMaterial(raw);
        return mat != null ? mat : fallback;
    }

    public String getGuiTitle() {
        return plugin.getConfig().getString("gui.title", "Cá Voi Ultimate Skills");
    }

    public boolean isRequireWeaponInHand() {
        return plugin.getConfig().getBoolean("binding.require-weapon-in-hand", false);
    }

    public boolean isAllowReplaceBoundSkill() {
        return plugin.getConfig().getBoolean("binding.allow-replace-bound-skill", true);
    }

    public List<String> getAllowedWeaponPatterns() {
        List<String> patterns = plugin.getConfig().getStringList("binding.allowed-weapon-patterns");
        if (patterns.isEmpty()) {
            return List.of("_SWORD", "_AXE", "TRIDENT", "MACE", "BOW", "CROSSBOW");
        }
        return patterns;
    }

    public boolean isProtectSpawn() {
        return plugin.getConfig().getBoolean("protection.protect-spawn", true);
    }

    public int getSpawnProtectionRadius() {
        return plugin.getConfig().getInt("protection.spawn-protection-radius", 0);
    }

    public boolean isRespectWorldGuard() {
        return plugin.getConfig().getBoolean("protection.respect-worldguard", true);
    }

    public boolean isRespectGriefPrevention() {
        return plugin.getConfig().getBoolean("protection.respect-griefprevention", true);
    }

    public boolean isAllowPvP() {
        return plugin.getConfig().getBoolean("protection.allow-pvp", true);
    }

    public List<String> getBlockedWorlds() {
        return plugin.getConfig().getStringList("protection.blocked-worlds");
    }

    public Component formatMessage(String messageKey, Map<String, String> placeholders) {
        String prefix = plugin.getConfig().getString("prefix", "");
        String raw = plugin.getConfig().getString("messages." + messageKey, messageKey);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            raw = raw.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return LEGACY.deserialize(prefix + raw);
    }

    public Component formatRaw(String legacyText) {
        return LEGACY.deserialize(legacyText);
    }
}
