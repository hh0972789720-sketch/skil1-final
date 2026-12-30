package dev.forgeitems.manager;

import dev.forgeitems.ForgeItemsPlugin;
import dev.forgeitems.api.ItemStat;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

public class UpgradeManager {

    public record UpgradeData(
            String id,
            String name,
            int maxLevel,
            boolean destroyOnFail,
            boolean downgradeOnFail,
            double baseSuccessRate,
            double decayPerLevel,
            String referenceConsumableId,
            Map<ItemStat, Double> scaling
    ) {}

    private final ForgeItemsPlugin plugin;
    private final Map<String, UpgradeData> templates = new HashMap<>();

    public UpgradeManager(ForgeItemsPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        templates.clear();
        File file = new File(plugin.getDataFolder(), "upgrade-templates.yml");
        if (!file.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        for (String id : cfg.getKeys(false)) {
            ConfigurationSection sec = cfg.getConfigurationSection(id);
            if (sec == null) continue;
            Map<ItemStat, Double> scaling = new EnumMap<>(ItemStat.class);
            ConfigurationSection sc = sec.getConfigurationSection("scaling");
            if (sc != null) {
                for (String k : sc.getKeys(false)) {
                    ItemStat stat = ItemStat.fromYamlKey(k);
                    if (stat != null) scaling.put(stat, sc.getDouble(k));
                }
            }
            templates.put(id.toUpperCase(), new UpgradeData(
                    id.toUpperCase(),
                    sec.getString("name", id),
                    sec.getInt("max-level", 10),
                    sec.getBoolean("destroy-on-fail", false),
                    sec.getBoolean("downgrade-on-fail", false),
                    sec.getDouble("base-success-rate", 90),
                    sec.getDouble("success-decay-per-level", 8),
                    sec.getString("reference", ""),
                    scaling
            ));
        }
    }

    public UpgradeData get(String id) {
        return id == null ? null : templates.get(id.toUpperCase());
    }
}
