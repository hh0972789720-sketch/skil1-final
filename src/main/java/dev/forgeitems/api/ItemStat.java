package dev.forgeitems.api;

public enum ItemStat {
    ATTACK_DAMAGE("attack-damage", "&7Sát thương: &f+{value}"),
    ATTACK_SPEED("attack-speed", "&7Tốc độ đánh: &f{value}"),
    CRITICAL_STRIKE_CHANCE("critical-strike-chance", "&7Tỉ lệ chí mạng: &f+{value}%"),
    CRITICAL_STRIKE_POWER("critical-strike-power", "&7ST chí mạng: &f+{value}%"),
    WEAPON_DAMAGE("weapon-damage", "&7ST vũ khí: &f+{value}%"),
    SKILL_DAMAGE("skill-damage", "&7ST kỹ năng: &f+{value}%"),
    MAGIC_DAMAGE("magic-damage", "&7ST phép thuật: &f+{value}%"),
    PHYSICAL_DAMAGE("physical-damage", "&7ST vật lý: &f+{value}%"),
    PROJECTILE_DAMAGE("projectile-damage", "&7ST tầm xa: &f+{value}%"),
    PVE_DAMAGE("pve-damage", "&7ST PvE: &f+{value}%"),
    PVP_DAMAGE("pvp-damage", "&7ST PvP: &f+{value}%"),
    UNDEAD_DAMAGE("undead-damage", "&7ST Undead: &f+{value}%"),
    ARMOR_PENETRATION("armor-penetration", "&7Xuyên giáp: &f+{value}"),
    LIFESTEAL("lifesteal", "&7Hút máu: &c+{value}%"),
    SPELL_VAMPIRISM("spell-vampirism", "&7Hút máu phép: &d+{value}%"),
    RANGE("range", "&7Tầm đánh: &f{value}m"),
    ARMOR("armor", "&7Giáp: &9+{value}"),
    ARMOR_TOUGHNESS("armor-toughness", "&7Độ cứng giáp: &9+{value}"),
    MAX_HEALTH("max-health", "&7Máu tối đa: &a+{value} ❤"),
    MAX_MANA("max-mana", "&7Mana tối đa: &b+{value}"),
    MAX_STAMINA("max-stamina", "&7Thể lực tối đa: &e+{value}"),
    HEALTH_REGENERATION("health-regeneration", "&7Hồi máu: &a+{value}/s"),
    MANA_REGENERATION("mana-regeneration", "&7Hồi mana: &b+{value}/s"),
    STAMINA_REGENERATION("stamina-regeneration", "&7Hồi thể lực: &e+{value}/s"),
    BLOCK_RATING("block-rating", "&7Tỉ lệ đỡ: &f+{value}%"),
    BLOCK_POWER("block-power", "&7Giảm ST khi đỡ: &f+{value}%"),
    DODGE_RATING("dodge-rating", "&7Né tránh: &f+{value}%"),
    PARRY_RATING("parry-rating", "&7Phản đòn: &f+{value}%"),
    DAMAGE_REDUCTION("damage-reduction", "&7Giảm ST: &f+{value}%"),
    MAGIC_DAMAGE_REDUCTION("magic-damage-reduction", "&7Kháng phép: &f+{value}%"),
    FIRE_DAMAGE_REDUCTION("fire-damage-reduction", "&7Kháng lửa: &f+{value}%"),
    KNOCKBACK_RESISTANCE("knockback-resistance", "&7Kháng đẩy lùi: &f+{value}%"),
    MOVEMENT_SPEED("movement-speed", "&7Tốc độ chạy: &f+{value}"),
    KNOCKBACK("knockback", "&7Đẩy lùi: &f+{value}"),
    COOLDOWN_REDUCTION("cooldown-reduction", "&7Giảm hồi chiêu: &b+{value}%"),
    MANA_COST_REDUCTION("mana-cost-reduction", "&7Giảm Mana tốn: &b-{value}%"),
    MINING_SPEED("mining-speed", "&7Tốc độ đào: &f+{value}"),
    EXPERIENCE_BOOST("experience-boost", "&7EXP cộng thêm: &e+{value}%");

    private final String yamlKey;
    private final String defaultFormat;

    ItemStat(String yamlKey, String defaultFormat) {
        this.yamlKey = yamlKey;
        this.defaultFormat = defaultFormat;
    }

    public String getYamlKey() { return yamlKey; }
    public String getDefaultFormat() { return defaultFormat; }

    public static ItemStat fromYamlKey(String key) {
        for (ItemStat s : values()) {
            if (s.yamlKey.equalsIgnoreCase(key) || s.name().equalsIgnoreCase(key)) {
                return s;
            }
        }
        return null;
    }
}
