package dev.forgeitems.manager;

import dev.forgeitems.ForgeItemsPlugin;
import dev.forgeitems.api.ItemStat;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.*;

public class SetManager {

    public record SetData(String id, String name, String loreTag, Map<Integer, Map<ItemStat, Double>> bonuses) {}

    private final ForgeItemsPlugin plugin;
    private final Map<String, SetData> sets = new HashMap<>();

    public SetManager(ForgeItemsPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        sets.clear();
        File file = new File(plugin.getDataFolder(), "item-sets.yml");
        if (!file.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        for (String id : cfg.getKeys(false)) {
            ConfigurationSection sec = cfg.getConfigurationSection(id);
            if (sec == null) continue;
            Map<Integer, Map<ItemStat, Double>> bonusMap = new TreeMap<>();
            ConfigurationSection bonuses = sec.getConfigurationSection("bonuses");
            if (bonuses != null) {
                for (String countKey : bonuses.getKeys(false)) {
                    try {
                        int pieces = Integer.parseInt(countKey);
                        ConfigurationSection bSec = bonuses.getConfigurationSection(countKey);
                        if (bSec == null) continue;
                        Map<ItemStat, Double> stats = new EnumMap<>(ItemStat.class);
                        for (String sk : bSec.getKeys(false)) {
                            ItemStat st = ItemStat.fromYamlKey(sk);
                            if (st != null && bSec.isDouble(sk) || st != null && bSec.isInt(sk)) {
                                stats.put(st, bSec.getDouble(sk));
                            }
                        }
                        bonusMap.put(pieces, stats);
                    } catch (NumberFormatException ignored) {}
                }
            }
            sets.put(id.toUpperCase(), new SetData(
                    id.toUpperCase(),
                    sec.getString("name", id),
                    sec.getString("lore-tag", "&6Bộ: " + id),
                    bonusMap
            ));
        }
    }

    public SetData get(String id) {
        return id == null ? null : sets.get(id.toUpperCase());
    }
}
