package dev.forgeitems.api;

import org.bukkit.Material;

public enum ItemType {
    SWORD(Material.DIAMOND_SWORD, "Kiếm"),
    AXE(Material.NETHERITE_AXE, "Rìu"),
    SPEAR(Material.TRIDENT, "Giáo"),
    DAGGER(Material.IRON_SWORD, "Dao găm"),
    HAMMER(Material.IRON_AXE, "Búa chiến"),
    BOW(Material.BOW, "Cung"),
    CROSSBOW(Material.CROSSBOW, "Nỏ"),
    STAFF(Material.BLAZE_ROD, "Trượng phép"),
    TOME(Material.ENCHANTED_BOOK, "Sách phép"),
    ARMOR(Material.NETHERITE_CHESTPLATE, "Giáp"),
    SHIELD(Material.SHIELD, "Khiên"),
    RING(Material.GOLD_NUGGET, "Nhẫn"),
    AMULET(Material.EMERALD, "Dây chuyền"),
    ACCESSORY(Material.TOTEM_OF_UNDYING, "Phụ kiện"),
    GEM_STONE(Material.AMETHYST_SHARD, "Ngọc khảm"),
    CONSUMABLE(Material.GOLDEN_APPLE, "Tiêu hao"),
    MATERIAL(Material.NETHER_STAR, "Nguyên liệu"),
    CATALYST(Material.ECHO_SHARD, "Chất xúc tác"),
    TOOL(Material.NETHERITE_PICKAXE, "Công cụ"),
    ORNAMENT(Material.FEATHER, "Trang trí");

    private final Material icon;
    private final String displayName;

    ItemType(Material icon, String displayName) {
        this.icon = icon;
        this.displayName = displayName;
    }

    public Material getIcon() { return icon; }
    public String getDisplayName() { return displayName; }

    public static ItemType fromString(String s) {
        if (s == null) return null;
        try {
            return ItemType.valueOf(s.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
