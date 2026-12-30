package dev.forgeitems.manager;

import dev.forgeitems.ForgeItemsPlugin;
import dev.forgeitems.api.ItemStat;
import dev.forgeitems.api.ItemType;
import dev.forgeitems.api.MMOItemTemplate;
import dev.forgeitems.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerDataManager {

    public static class PlayerStatsData {
        private final Map<ItemStat, Double> stats = new EnumMap<>(ItemStat.class);
        private final Map<String, Long> cooldowns = new ConcurrentHashMap<>();
        private double mana;
        private double stamina;

        public PlayerStatsData(double defaultMana, double defaultStamina) {
            this.mana = defaultMana;
            this.stamina = defaultStamina;
        }

        public double getStat(ItemStat stat) { return stats.getOrDefault(stat, 0.0); }
        public void addStat(ItemStat stat, double value) { stats.merge(stat, value, Double::sum); }
        public void clearStats() { stats.clear(); }

        public double getMana() { return mana; }
        public double getStamina() { return stamina; }
        public void setMana(double v) { this.mana = Math.max(0, v); }
        public void setStamina(double v) { this.stamina = Math.max(0, v); }
        public void consumeMana(double amt) { this.mana = Math.max(0, this.mana - amt); }
        public void consumeStamina(double amt) { this.stamina = Math.max(0, this.stamina - amt); }

        public boolean isOnCooldown(String key) {
            return cooldowns.getOrDefault(key, 0L) > System.currentTimeMillis();
        }
        public double getCooldownLeft(String key) {
            long rem = cooldowns.getOrDefault(key, 0L) - System.currentTimeMillis();
            return Math.max(0, rem / 1000.0);
        }
        public void setCooldown(String key, double seconds) {
            cooldowns.put(key, System.currentTimeMillis() + (long) (seconds * 1000));
        }
        public Map<ItemStat, Double> getAllStats() { return stats; }
    }

    private final ForgeItemsPlugin plugin;
    private final Map<UUID, PlayerStatsData> cache = new ConcurrentHashMap<>();
    private BukkitTask task;

    public PlayerDataManager(ForgeItemsPlugin plugin) {
        this.plugin = plugin;
    }

    public PlayerStatsData get(Player player) {
        return cache.computeIfAbsent(player.getUniqueId(), id -> new PlayerStatsData(
                plugin.getConfig().getDouble("resources.default-mana", 100),
                plugin.getConfig().getDouble("resources.default-stamina", 100)
        ));
    }

    public void recalculate(Player player) {
        PlayerStatsData data = get(player);
        data.clearStats();

        List<ItemStack> equipped = new ArrayList<>();
        equipped.add(player.getInventory().getItemInMainHand());
        equipped.add(player.getInventory().getItemInOffHand());
        equipped.addAll(Arrays.asList(player.getInventory().getArmorContents()));

        Map<String, Integer> setCounts = new HashMap<>();

        for (ItemStack stack : equipped) {
            if (stack == null || !stack.hasItemMeta()) continue;
            PersistentDataContainer pdc = stack.getItemMeta().getPersistentDataContainer();
            for (ItemStat stat : ItemStat.values()) {
                NamespacedKey key = new NamespacedKey(plugin, "stat_" + stat.name().toLowerCase());
                Double v = pdc.get(key, PersistentDataType.DOUBLE);
                if (v != null) data.addStat(stat, v);
            }

            MMOItemTemplate tpl = plugin.getItemManager().fromItemStack(stack);
            if (tpl != null) {
                if (!tpl.getSetId().isEmpty()) {
                    setCounts.merge(tpl.getSetId().toUpperCase(), 1, Integer::sum);
                }
                // Add stats from socketed gems
                for (String gemId : plugin.getItemManager().getSocketedGems(stack)) {
                    MMOItemTemplate gem = plugin.getItemManager().get(ItemType.GEM_STONE, gemId);
                    if (gem != null) {
                        gem.getStats().forEach((st, rv) -> data.addStat(st, rv.min()));
                    }
                }
            }
        }

        // Apply active Set Bonuses
        for (var e : setCounts.entrySet()) {
            var setData = plugin.getSetManager().get(e.getKey());
            if (setData == null) continue;
            for (var bonus : setData.bonuses().entrySet()) {
                if (e.getValue() >= bonus.getKey()) {
                    bonus.getValue().forEach(data::addStat);
                }
            }
        }

        // Sync vanilla attributes (Max Health & Speed)
        var hpAttr = player.getAttribute(Attribute.GENERIC_MAX_HEALTH);
        if (hpAttr != null) {
            double targetHp = Math.max(2.0, 20.0 + data.getStat(ItemStat.MAX_HEALTH));
            hpAttr.setBaseValue(targetHp);
        }
    }

    public void startTasks() {
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            double baseManaRegen = plugin.getConfig().getDouble("resources.mana-regen-per-second", 4.5);
            double baseStamRegen = plugin.getConfig().getDouble("resources.stamina-regen-per-second", 8.0);
            double defMana = plugin.getConfig().getDouble("resources.default-mana", 100);
            double defStam = plugin.getConfig().getDouble("resources.default-stamina", 100);
            boolean showBar = plugin.getConfig().getBoolean("action-bar-stats", true);

            for (Player p : Bukkit.getOnlinePlayers()) {
                recalculate(p);
                PlayerStatsData d = get(p);
                double maxMana = defMana + d.getStat(ItemStat.MAX_MANA);
                double maxStam = defStam + d.getStat(ItemStat.MAX_STAMINA);

                d.setMana(Math.min(maxMana, d.getMana() + baseManaRegen + d.getStat(ItemStat.MANA_REGENERATION)));
                d.setStamina(Math.min(maxStam, d.getStamina() + baseStamRegen + d.getStat(ItemStat.STAMINA_REGENERATION)));

                double hpRegen = d.getStat(ItemStat.HEALTH_REGENERATION);
                if (hpRegen > 0 && !p.isDead()) {
                    var attr = p.getAttribute(Attribute.GENERIC_MAX_HEALTH);
                    if (attr != null) p.setHealth(Math.min(attr.getValue(), p.getHealth() + hpRegen));
                }

                if (showBar) {
                    p.sendActionBar(ColorUtil.color(
                            "&c❤ " + (int) p.getHealth() + " &8| &bMana " + (int) d.getMana() + "/" + (int) maxMana
                                    + " &8| &eThể lực " + (int) d.getStamina() + "/" + (int) maxStam
                    ));
                }
            }
        }, 20L, 20L);
    }

    public void shutdown() {
        if (task != null) task.cancel();
        cache.clear();
    }
}
