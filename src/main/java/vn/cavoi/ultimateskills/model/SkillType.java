package vn.cavoi.ultimateskills.model;

import org.bukkit.Material;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public enum SkillType {
    VAN_KIEM_QUY_TONG("van_kiem_quy_tong", "vankiem", "Vạn Kiếm Quy Tông", Material.DIAMOND_SWORD, "cavoi.skill.vankiem"),
    THIEN_DAO_GIANG_LAM("thien_dao_giang_lam", "thiendao", "Thiên Đạo Giáng Lâm", Material.GOLDEN_SWORD, "cavoi.skill.thiendao"),
    THUC_TU("thuc_tu", "thuctu", "Thức Tử", Material.AMETHYST_CLUSTER, "cavoi.skill.thuctu"),
    VO_LUONG_KHONG_SU("vo_luong_khong_su", "voluong", "Vô Lượng Không Sứ", Material.SCULK_CATALYST, "cavoi.skill.voluong"),
    PHUC_MA_NGU_TRU_TU("phuc_ma_ngu_tru_tu", "phucma", "Phục Ma Ngự Trù Tử", Material.NETHERITE_SWORD, "cavoi.skill.phucma");

    private final String configKey;
    private final String commandAlias;
    private final String defaultDisplayName;
    private final Material defaultIcon;
    private final String defaultPermission;

    SkillType(String configKey, String commandAlias, String defaultDisplayName, Material defaultIcon, String defaultPermission) {
        this.configKey = configKey;
        this.commandAlias = commandAlias;
        this.defaultDisplayName = defaultDisplayName;
        this.defaultIcon = defaultIcon;
        this.defaultPermission = defaultPermission;
    }

    public String getConfigKey() {
        return configKey;
    }

    public String getCommandAlias() {
        return commandAlias;
    }

    public String getDefaultDisplayName() {
        return defaultDisplayName;
    }

    public Material getDefaultIcon() {
        return defaultIcon;
    }

    public String getDefaultPermission() {
        return defaultPermission;
    }

    @Nullable
    public static SkillType fromInput(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        String normalized = input.toLowerCase(Locale.ROOT).replace('-', '_').replace(" ", "");
        for (SkillType type : values()) {
            if (type.configKey.equals(normalized)
                    || type.commandAlias.equals(normalized)
                    || type.name().toLowerCase(Locale.ROOT).equals(normalized)) {
                return type;
            }
        }
        return switch (normalized) {
            case "vankiemquytong", "vk", "sword" -> VAN_KIEM_QUY_TONG;
            case "thiendaogianglam", "td", "gold" -> THIEN_DAO_GIANG_LAM;
            case "thuctu", "tt", "purple" -> THUC_TU;
            case "voluongkhongsu", "voluong", "khongsu", "quabong", "cau", "vl", "sculk", "domain", "void" -> VO_LUONG_KHONG_SU;
            case "phucmangutrutu", "phucma", "ngutrutu", "trutu", "shrine", "malevolent", "sukuna", "pm", "diemma", "enmaten" -> PHUC_MA_NGU_TRU_TU;
            default -> null;
        };
    }
}
