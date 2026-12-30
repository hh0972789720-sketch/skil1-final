package dev.forgeitems.manager;

import dev.forgeitems.ForgeItemsPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class TierManager {

    public record TierData(String id, String name, String prefix, String loreTag, double statMultiplier) {}

    private final ForgeItemsPlugin plugin;
    private final Map<String, TierData> tiers = new HashMap<>();

    public TierManager(ForgeItemsPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        tiers.clear();
        File file = new File(plugin.getDataFolder(), "item-tiers.yml");
        if (!file.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        for (String id : cfg.getKeys(false)) {
            ConfigurationSection sec = cfg.getConfigurationSection(id);
            if (sec == null) continue;
            tiers.put(id.toUpperCase(), new TierData(
                    id.toUpperCase(),
                    sec.getString("name", id),
                    sec.getString("prefix", "&7"),
                    sec.getString("lore-tag", "&7" + id),
                    sec.getDouble("stat-capacity-multiplier", 1.0)
            ));
        }
    }

    public TierData get(String id) {
        return id == null ? null : tiers.get(id.toUpperCase());
    }

    public Map<String, TierData> getAll() { return tiers; }
}
