package dev.forgeitems.api;

import dev.forgeitems.ability.AbilityEntry;
import dev.forgeitems.util.RangeValue;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;

import java.util.*;

public class MMOItemTemplate {

    private final ItemType type;
    private final String id;
    private Material material = Material.STONE;
    private int customModelData = 0;
    private String name = "&fItem";
    private String tierId = "";
    private String setId = "";
    private String upgradeTemplateId = "";
    private int upgradeMaxLevel = 0;
    private List<String> lore = new ArrayList<>();
    private Map<ItemStat, RangeValue> stats = new EnumMap<>(ItemStat.class);
    private List<String> gemSockets = new ArrayList<>();
    private List<AbilityEntry> abilities = new ArrayList<>();
    private Map<Enchantment, Integer> enchants = new LinkedHashMap<>();
    private Map<String, Double> elementDamage = new LinkedHashMap<>();
    private Map<String, Double> elementDefense = new LinkedHashMap<>();

    // Gem stone config
    private String gemColor = "Uncolored";
    private double gemSuccessRate = 100.0;
    private String destroyOnFail = "NONE";

    // Consumable config
    private double restoreHealth = 0;
    private double restoreMana = 0;
    private double restoreStamina = 0;
    private double itemCooldown = 0;

    // Flags & requirements
    private int requiredLevel = 0;
    private String requiredClass = "";
    private String permission = "";
    private int maxDurability = 0;
    private boolean unbreakable = false;
    private boolean hideEnchants = false;
    private boolean hideAttributes = false;
    private boolean soulbound = false;
    private boolean twoHanded = false;
    private boolean disableCrafting = false;
    private boolean disableSmelting = false;
    private boolean disableRepairing = false;
    private boolean disableEnchanting = false;
    private boolean disableInteraction = false;

    public MMOItemTemplate(ItemType type, String id) {
        this.type = type;
        this.id = id.toUpperCase();
    }

    public ItemType getType() { return type; }
    public String getId() { return id; }
    public Material getMaterial() { return material; }
    public void setMaterial(Material material) { this.material = material; }
    public int getCustomModelData() { return customModelData; }
    public void setCustomModelData(int customModelData) { this.customModelData = customModelData; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getTierId() { return tierId; }
    public void setTierId(String tierId) { this.tierId = tierId; }
    public String getSetId() { return setId; }
    public void setSetId(String setId) { this.setId = setId; }
    public String getUpgradeTemplateId() { return upgradeTemplateId; }
    public void setUpgradeTemplateId(String upgradeTemplateId) { this.upgradeTemplateId = upgradeTemplateId; }
    public int getUpgradeMaxLevel() { return upgradeMaxLevel; }
    public void setUpgradeMaxLevel(int upgradeMaxLevel) { this.upgradeMaxLevel = upgradeMaxLevel; }
    public List<String> getLore() { return lore; }
    public void setLore(List<String> lore) { this.lore = lore; }
    public Map<ItemStat, RangeValue> getStats() { return stats; }
    public List<String> getGemSockets() { return gemSockets; }
    public List<AbilityEntry> getAbilities() { return abilities; }
    public Map<Enchantment, Integer> getEnchants() { return enchants; }
    public Map<String, Double> getElementDamage() { return elementDamage; }
    public Map<String, Double> getElementDefense() { return elementDefense; }
    public String getGemColor() { return gemColor; }
    public void setGemColor(String gemColor) { this.gemColor = gemColor; }
    public double getGemSuccessRate() { return gemSuccessRate; }
    public void setGemSuccessRate(double gemSuccessRate) { this.gemSuccessRate = gemSuccessRate; }
    public String getDestroyOnFail() { return destroyOnFail; }
    public void setDestroyOnFail(String destroyOnFail) { this.destroyOnFail = destroyOnFail; }
    public double getRestoreHealth() { return restoreHealth; }
    public void setRestoreHealth(double restoreHealth) { this.restoreHealth = restoreHealth; }
    public double getRestoreMana() { return restoreMana; }
    public void setRestoreMana(double restoreMana) { this.restoreMana = restoreMana; }
    public double getRestoreStamina() { return restoreStamina; }
    public void setRestoreStamina(double restoreStamina) { this.restoreStamina = restoreStamina; }
    public double getItemCooldown() { return itemCooldown; }
    public void setItemCooldown(double itemCooldown) { this.itemCooldown = itemCooldown; }
    public int getRequiredLevel() { return requiredLevel; }
    public void setRequiredLevel(int requiredLevel) { this.requiredLevel = requiredLevel; }
    public String getRequiredClass() { return requiredClass; }
    public void setRequiredClass(String requiredClass) { this.requiredClass = requiredClass; }
    public String getPermission() { return permission; }
    public void setPermission(String permission) { this.permission = permission; }
    public int getMaxDurability() { return maxDurability; }
    public void setMaxDurability(int maxDurability) { this.maxDurability = maxDurability; }
    public boolean isUnbreakable() { return unbreakable; }
    public void setUnbreakable(boolean unbreakable) { this.unbreakable = unbreakable; }
    public boolean isHideEnchants() { return hideEnchants; }
    public void setHideEnchants(boolean hideEnchants) { this.hideEnchants = hideEnchants; }
    public boolean isHideAttributes() { return hideAttributes; }
    public void setHideAttributes(boolean hideAttributes) { this.hideAttributes = hideAttributes; }
    public boolean isSoulbound() { return soulbound; }
    public void setSoulbound(boolean soulbound) { this.soulbound = soulbound; }
    public boolean isTwoHanded() { return twoHanded; }
    public void setTwoHanded(boolean twoHanded) { this.twoHanded = twoHanded; }
    public boolean isDisableCrafting() { return disableCrafting; }
    public void setDisableCrafting(boolean disableCrafting) { this.disableCrafting = disableCrafting; }
    public boolean isDisableSmelting() { return disableSmelting; }
    public void setDisableSmelting(boolean disableSmelting) { this.disableSmelting = disableSmelting; }
    public boolean isDisableRepairing() { return disableRepairing; }
    public void setDisableRepairing(boolean disableRepairing) { this.disableRepairing = disableRepairing; }
    public boolean isDisableEnchanting() { return disableEnchanting; }
    public void setDisableEnchanting(boolean disableEnchanting) { this.disableEnchanting = disableEnchanting; }
    public boolean isDisableInteraction() { return disableInteraction; }
    public void setDisableInteraction(boolean disableInteraction) { this.disableInteraction = disableInteraction; }
}
