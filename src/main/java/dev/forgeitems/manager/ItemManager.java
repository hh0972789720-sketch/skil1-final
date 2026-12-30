package dev.forgeitems.manager;

import dev.forgeitems.ForgeItemsPlugin;
import dev.forgeitems.ability.AbilityEntry;
import dev.forgeitems.ability.AbilityTrigger;
import dev.forgeitems.api.ItemStat;
import dev.forgeitems.api.ItemType;
import dev.forgeitems.api.MMOItemTemplate;
import dev.forgeitems.util.ColorUtil;
import dev.forgeitems.util.RangeValue;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.io.File;
import java.util.*;

public class ItemManager {

    private final ForgeItemsPlugin plugin;
    private final Map<ItemType, Map<String, MMOItemTemplate>> registry = new EnumMap<>(ItemType.class);

    public final NamespacedKey KEY_TYPE;
    public final NamespacedKey KEY_ID;
    public final NamespacedKey KEY_UPGRADE;
    public final NamespacedKey KEY_SOCKETS;
    public final NamespacedKey KEY_SOULBOUND;

    public ItemManager(ForgeItemsPlugin plugin) {
        this.plugin = plugin;
        this.KEY_TYPE = new NamespacedKey(plugin, "item_type");
        this.KEY_ID = new NamespacedKey(plugin, "item_id");
        this.KEY_UPGRADE = new NamespacedKey(plugin, "upgrade_level");
        this.KEY_SOCKETS = new NamespacedKey(plugin, "socketed_gems");
        this.KEY_SOULBOUND = new NamespacedKey(plugin, "soulbound_owner");
    }

    public void load() {
        registry.clear();
        File itemDir = new File(plugin.getDataFolder(), "item");
        if (!itemDir.exists()) return;

        File[] files = itemDir.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return;

        for (File f : files) {
            String typeName = f.getName().replace(".yml", "").toUpperCase();
            ItemType type = ItemType.fromString(typeName);
            if (type == null) continue;

            YamlConfiguration cfg = YamlConfiguration.loadConfiguration(f);
            Map<String, MMOItemTemplate> map = new LinkedHashMap<>();

            for (String itemId : cfg.getKeys(false)) {
                ConfigurationSection base = cfg.getConfigurationSection(itemId + ".base");
                if (base == null) continue;
                MMOItemTemplate tpl = parseTemplate(type, itemId, base);
                map.put(itemId.toUpperCase(), tpl);
            }
            registry.put(type, map);
        }
    }

    private MMOItemTemplate parseTemplate(ItemType type, String id, ConfigurationSection base) {
        MMOItemTemplate tpl = new MMOItemTemplate(type, id);
        Material mat = Material.matchMaterial(base.getString("material", "STONE"));
        tpl.setMaterial(mat != null ? mat : type.getIcon());
        tpl.setCustomModelData(base.getInt("custom-model-data", 0));
        tpl.setName(base.getString("name", "&f" + id));
        tpl.setTierId(base.getString("tier", ""));
        tpl.setSetId(base.getString("set", ""));
        tpl.setLore(base.getStringList("lore"));
        tpl.setRequiredLevel(base.getInt("required-level", 0));
        tpl.setRequiredClass(base.getString("required-class", ""));
        tpl.setPermission(base.getString("permission", ""));
        tpl.setMaxDurability(base.getInt("max-durability", 0));
        tpl.setUnbreakable(base.getBoolean("unbreakable", false));
        tpl.setHideEnchants(base.getBoolean("hide-enchants", false));
        tpl.setHideAttributes(base.getBoolean("hide-attributes", false));
        tpl.setSoulbound(base.getBoolean("soulbound", false));
        tpl.setTwoHanded(base.getBoolean("two-handed", false));
        tpl.setDisableCrafting(base.getBoolean("disable-crafting", false));
        tpl.setDisableSmelting(base.getBoolean("disable-smelting", false));
        tpl.setDisableRepairing(base.getBoolean("disable-repairing", false));
        tpl.setDisableEnchanting(base.getBoolean("disable-enchanting", false));
        tpl.setDisableInteraction(base.getBoolean("disable-interaction", false));

        // Stats
        for (ItemStat stat : ItemStat.values()) {
            if (base.contains(stat.getYamlKey())) {
                tpl.getStats().put(stat, RangeValue.parse(String.valueOf(base.get(stat.getYamlKey()))));
            }
        }

        // Gem sockets
        tpl.getGemSockets().addAll(base.getStringList("gem-sockets"));
        if (type == ItemType.GEM_STONE) {
            tpl.setGemColor(base.getString("gem-color", "Uncolored"));
            tpl.setGemSuccessRate(base.getDouble("success-rate", 100.0));
            tpl.setDestroyOnFail(base.getString("destroy-on-fail", "NONE"));
        }

        // Consumable
        tpl.setRestoreHealth(base.getDouble("restore-health", 0));
        tpl.setRestoreMana(base.getDouble("restore-mana", 0));
        tpl.setRestoreStamina(base.getDouble("restore-stamina", 0));
        tpl.setItemCooldown(base.getDouble("item-cooldown", 0));

        // Upgrade
        ConfigurationSection up = base.getConfigurationSection("upgrade");
        if (up != null) {
            tpl.setUpgradeTemplateId(up.getString("template", ""));
            tpl.setUpgradeMaxLevel(up.getInt("max", 0));
        }

        // Abilities
        ConfigurationSection abSec = base.getConfigurationSection("ability");
        if (abSec != null) {
            for (String k : abSec.getKeys(false)) {
                ConfigurationSection sub = abSec.getConfigurationSection(k);
                if (sub == null) continue;
                String abType = sub.getString("type", "CIRCULAR_SLASH");
                AbilityTrigger trigger = AbilityTrigger.fromString(sub.getString("mode", "RIGHT_CLICK"));
                Map<String, Double> mods = new HashMap<>();
                for (String mk : sub.getKeys(false)) {
                    if (!mk.equals("type") && !mk.equals("mode")) {
                        mods.put(mk, sub.getDouble(mk));
                    }
                }
                tpl.getAbilities().add(new AbilityEntry(abType, trigger, mods));
            }
        }

        // Enchants
        ConfigurationSection enSec = base.getConfigurationSection("enchants");
        if (enSec != null) {
            for (String ek : enSec.getKeys(false)) {
                Enchantment ench = Enchantment.getByKey(NamespacedKey.minecraft(ek.toLowerCase()));
                if (ench != null) tpl.getEnchants().put(ench, enSec.getInt(ek, 1));
            }
        }
        return tpl;
    }

    public ItemStack buildItem(MMOItemTemplate tpl, int upgradeLevel, List<String> socketedGemIds) {
        ItemStack stack = new ItemStack(tpl.getMaterial());
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) return stack;

        String name = tpl.getName();
        if (upgradeLevel > 0) {
            name = name + " &e+" + upgradeLevel;
        }
        meta.displayName(ColorUtil.color(name));

        if (tpl.getCustomModelData() > 0) {
            meta.setCustomModelData(tpl.getCustomModelData());
        }
        meta.setUnbreakable(tpl.isUnbreakable());
        if (tpl.isHideEnchants()) meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        if (tpl.isHideAttributes()) meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(KEY_TYPE, PersistentDataType.STRING, tpl.getType().name());
        pdc.set(KEY_ID, PersistentDataType.STRING, tpl.getId());
        pdc.set(KEY_UPGRADE, PersistentDataType.INTEGER, upgradeLevel);
        if (socketedGemIds != null && !socketedGemIds.isEmpty()) {
            pdc.set(KEY_SOCKETS, PersistentDataType.STRING, String.join(",", socketedGemIds));
        }

        // Upgrade scaling
        var upData = plugin.getUpgradeManager().get(tpl.getUpgradeTemplateId());

        // Roll & store stats into PDC
        List<Component> lore = new ArrayList<>();
        var tier = plugin.getTierManager().get(tpl.getTierId());
        if (tier != null) {
            lore.add(ColorUtil.color(tier.loreTag() + " &8· &7" + tpl.getType().getDisplayName()));
        } else {
            lore.add(ColorUtil.color("&7" + tpl.getType().getDisplayName()));
        }

        if (!tpl.getLore().isEmpty()) {
            lore.add(Component.empty());
            for (String line : tpl.getLore()) {
                lore.add(ColorUtil.color(line));
            }
        }

        if (!tpl.getStats().isEmpty()) {
            lore.add(Component.empty());
            for (var entry : tpl.getStats().entrySet()) {
                double val = entry.getValue().roll();
                if (upData != null && upgradeLevel > 0) {
                    val += upData.scaling().getOrDefault(entry.getKey(), 0.0) * upgradeLevel;
                }
                val = Math.round(val * 10.0) / 10.0;
                pdc.set(new NamespacedKey(plugin, "stat_" + entry.getKey().name().toLowerCase()),
                        PersistentDataType.DOUBLE, val);
                String formatted = entry.getKey().getDefaultFormat()
                        .replace("{value}", val == (int) val ? String.valueOf((int) val) : String.valueOf(val));
                lore.add(ColorUtil.color(formatted));
            }
        }

        // Abilities lore
        if (!tpl.getAbilities().isEmpty()) {
            lore.add(Component.empty());
            for (AbilityEntry ab : tpl.getAbilities()) {
                lore.add(ColorUtil.color("&6⚡ " + ab.abilityId() + " &8(" + ab.trigger().getLabel() + ")"));
                StringBuilder metaLine = new StringBuilder("  &7");
                if (ab.modifiers().containsKey("cooldown"))
                    metaLine.append("Hồi: &f").append(ab.get("cooldown", 0)).append("s ");
                if (ab.modifiers().containsKey("mana"))
                    metaLine.append("&bMana: &f").append((int) ab.get("mana", 0));
                lore.add(ColorUtil.color(metaLine.toString()));
            }
        }

        // Gem sockets lore
        if (!tpl.getGemSockets().isEmpty()) {
            lore.add(Component.empty());
            for (int i = 0; i < tpl.getGemSockets().size(); i++) {
                String gemId = (socketedGemIds != null && i < socketedGemIds.size()) ? socketedGemIds.get(i) : null;
                if (gemId != null && !gemId.isBlank()) {
                    MMOItemTemplate gemTpl = get(ItemType.GEM_STONE, gemId);
                    String gemName = gemTpl != null ? gemTpl.getName() : gemId;
                    lore.add(ColorUtil.color("&a◆ " + gemName));
                } else {
                    lore.add(ColorUtil.color("&8◆ Ô ngọc trống (" + tpl.getGemSockets().get(i) + ")"));
                }
            }
        }

        // Set lore
        var setData = plugin.getSetManager().get(tpl.getSetId());
        if (setData != null) {
            lore.add(Component.empty());
            lore.add(ColorUtil.color(setData.loreTag()));
        }

        // Requirements & Soulbound
        if (tpl.getRequiredLevel() > 0 || !tpl.getRequiredClass().isEmpty() || tpl.isSoulbound()) {
            lore.add(Component.empty());
            if (tpl.getRequiredLevel() > 0)
                lore.add(ColorUtil.color("&7Yêu cầu cấp: &f" + tpl.getRequiredLevel()));
            if (!tpl.getRequiredClass().isEmpty())
                lore.add(ColorUtil.color("&7Hệ phái: &f" + tpl.getRequiredClass()));
            if (tpl.isSoulbound())
                lore.add(ColorUtil.color("&5✦ Đã gắn linh hồn"));
        }

        meta.lore(lore);
        for (var ench : tpl.getEnchants().entrySet()) {
            meta.addEnchant(ench.getKey(), ench.getValue(), true);
        }

        stack.setItemMeta(meta);
        return stack;
    }

    public MMOItemTemplate get(ItemType type, String id) {
        if (type == null || id == null) return null;
        var map = registry.get(type);
        return map != null ? map.get(id.toUpperCase()) : null;
    }

    public MMOItemTemplate fromItemStack(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return null;
        PersistentDataContainer pdc = stack.getItemMeta().getPersistentDataContainer();
        String typeStr = pdc.get(KEY_TYPE, PersistentDataType.STRING);
        String id = pdc.get(KEY_ID, PersistentDataType.STRING);
        if (typeStr == null || id == null) return null;
        return get(ItemType.fromString(typeStr), id);
    }

    public List<String> getSocketedGems(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return new ArrayList<>();
        String raw = stack.getItemMeta().getPersistentDataContainer().get(KEY_SOCKETS, PersistentDataType.STRING);
        if (raw == null || raw.isBlank()) return new ArrayList<>();
        return new ArrayList<>(Arrays.asList(raw.split(",")));
    }

    public int getUpgradeLevel(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) return 0;
        Integer lvl = stack.getItemMeta().getPersistentDataContainer().get(KEY_UPGRADE, PersistentDataType.INTEGER);
        return lvl != null ? lvl : 0;
    }

    public Collection<MMOItemTemplate> getByType(ItemType type) {
        return registry.getOrDefault(type, Collections.emptyMap()).values();
    }

    public List<MMOItemTemplate> getAll() {
        List<MMOItemTemplate> out = new ArrayList<>();
        registry.values().forEach(m -> out.addAll(m.values()));
        return out;
    }

    public int getTotalItemCount() {
        return registry.values().stream().mapToInt(Map::size).sum();
    }
}
