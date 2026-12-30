package dev.forgeitems.manager;

import dev.forgeitems.ForgeItemsPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CraftingStationManager {

    private static final Pattern ING_VANILLA = Pattern.compile("vanilla\\{type=([^,\\}]+),amount=(\\d+)\\}");
    private static final Pattern ING_FORGE = Pattern.compile("forgeitem\\{type=([^,\\}]+),id=([^,\\}]+),amount=(\\d+)\\}");

    public record IngredientData(String kind, String type, String id, int amount) {}

    public record RecipeData(
            String id,
            String mode,
            String outputType,
            String outputId,
            int outputAmount,
            int craftingTime,
            double moneyCost,
            int requiredLevel,
            String permission,
            double successRate,
            List<String> rawIngredients,
            List<IngredientData> ingredients
    ) {}

    public record StationData(
            String id,
            String title,
            String stationType,
            String npcName,
            String permission,
            int maxSlots,
            List<RecipeData> recipes
    ) {}

    private final ForgeItemsPlugin plugin;
    private final Map<String, StationData> stations = new LinkedHashMap<>();

    public CraftingStationManager(ForgeItemsPlugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        stations.clear();
        File dir = new File(plugin.getDataFolder(), "crafting-stations");
        if (!dir.exists()) return;
        File[] files = dir.listFiles((d, n) -> n.endsWith(".yml"));
        if (files == null) return;

        for (File f : files) {
            String id = f.getName().replace(".yml", "").toLowerCase();
            YamlConfiguration cfg = YamlConfiguration.loadConfiguration(f);
            String stType = cfg.getString("station-type", "CRAFTING").toUpperCase();
            List<RecipeData> recipes = new ArrayList<>();
            ConfigurationSection rSec = cfg.getConfigurationSection("recipes");
            if (rSec != null) {
                for (String rid : rSec.getKeys(false)) {
                    ConfigurationSection r = rSec.getConfigurationSection(rid);
                    if (r == null) continue;
                    List<String> raw = r.getStringList("ingredients");
                    List<IngredientData> parsed = parseIngredients(raw);
                    recipes.add(new RecipeData(
                            rid,
                            r.getString("mode", stType).toUpperCase(),
                            r.getString("output.type", "MATERIAL"),
                            r.getString("output.id", "STONE"),
                            r.getInt("output.amount", 1),
                            r.getInt("crafting-time", 0),
                            r.getDouble("money-cost", 0),
                            r.getInt("required-level", 0),
                            r.getString("permission", ""),
                            r.getDouble("success-rate", 85.0),
                            raw,
                            parsed
                    ));
                }
            }
            stations.put(id, new StationData(
                    id,
                    cfg.getString("name", "&8Trạm chế tạo"),
                    stType,
                    cfg.getString("npc-name", id),
                    cfg.getString("permission", ""),
                    cfg.getInt("max-slots", 54),
                    recipes
            ));
        }
    }

    private List<IngredientData> parseIngredients(List<String> rawList) {
        List<IngredientData> out = new ArrayList<>();
        for (String line : rawList) {
            Matcher mv = ING_VANILLA.matcher(line);
            if (mv.find()) {
                out.add(new IngredientData("VANILLA", "", mv.group(1).trim().toUpperCase(), Integer.parseInt(mv.group(2))));
                continue;
            }
            Matcher mf = ING_FORGE.matcher(line);
            if (mf.find()) {
                out.add(new IngredientData("FORGEITEM", mf.group(1).trim().toUpperCase(), mf.group(2).trim().toUpperCase(), Integer.parseInt(mf.group(3))));
            }
        }
        return out;
    }

    public StationData get(String id) {
        return id == null ? null : stations.get(id.toLowerCase());
    }

    public Collection<StationData> getAll() { return stations.values(); }
}
