package vn.cavoi.ultimateskills.model;

import org.bukkit.Material;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public enum SkillType {
    VAN_KIEM_QUY_TONG("van_kiem_quy_tong", "vankiem", "Vạn Kiếm Quy Tông", Material.DIAMOND_SWORD, "cavoi.skill.vankiem"),
    THIEN_DAO_GIANG_LAM("thien_dao_giang_lam", "thiendao", "Thiên Đạo Giáng Lâm", Material.GOLDEN_SWORD, "cavoi.skill.thiendao"),
    THUC_TU("thuc_tu", "thuctu", "Thức Tử", Material.AMETHYST_CLUSTER, "cavoi.skill.thuctu"),
    VO_LUONG_KHONG_SU("vo_luong_khong_su", "voluong", "Vô Lượng Không Sứ", Material.SCULK_CATALYST, "cavoi.skill.voluong"),
    PHUC_MA_NGU_TRU_TU("phuc_ma_ngu_tru_tu", "phucma", "Phục Ma Ngự Trù Tử", Material.NETHERITE_SWORD, "cavoi.skill.phucma"),
    TE_THIEN("te_thien", "tethien", "Tề Thiên", Material.GOLD_BLOCK, "cavoi.skill.tethien"),
    TE_THIEN_2("te_thien_2", "tethien2", "Tề Thiên 2", Material.RAW_GOLD_BLOCK, "cavoi.skill.tethien2"),
    THIEN_THACH_GIOI("thien_thach_gioi", "thienthach", "Thiên Thạch Giới", Material.MAGMA_BLOCK, "cavoi.skill.thienthach"),
    HO_DEN("ho_den", "hoden", "Hố Đen", Material.OBSIDIAN, "cavoi.skill.hoden"),
    SA_MAC_THAN_THU("sa_mac_than_thu", "bijan", "Sa Mạc Thần Thú", Material.CHISELED_SANDSTONE, "cavoi.skill.bijan"),
    HAO_HOA("hao_hoa", "flo", "Hào Hoa", Material.PINK_TULIP, "cavoi.skill.flo"),
    QUY_CAO("quy_cao", "kon", "Quỷ Cáo", Material.BONE_BLOCK, "cavoi.skill.kon"),
    LONG_KICH("long_kich", "longkich", "Long Kích", Material.TRIDENT, "cavoi.skill.longkich"),
    MUA_SAO_BANG("mua_sao_bang", "saobang", "Mưa Sao Băng", Material.NETHER_STAR, "cavoi.skill.saobang"),
    RE_CAY_TROI_BUOC("re_cay_troi_buoc", "recay", "Mộc Độn: Rễ Cây Trói Buộc", Material.MANGROVE_ROOTS, "cavoi.skill.recay"),
    RASENSHURIKEN("rasenshuriken", "rasen", "Phong Độn: Rasenshuriken", Material.WIND_CHARGE, "cavoi.skill.rasen"),
    THUY_LONG_QUYEN("thuy_long_quyen", "thuylong", "Thủy Long Quyền", Material.HEART_OF_THE_SEA, "cavoi.skill.thuylong"),
    THIEN_THU_QUAN_AM("thien_thu_quan_am", "thienthu", "Thiên Thủ Quan Âm", Material.TOTEM_OF_UNDYING, "cavoi.skill.thienthu"),
    SONG_THAN("song_than", "songthan", "Hải Thần: Sóng Thần", Material.PRISMARINE_CRYSTALS, "cavoi.skill.songthan"),
    AO_ANH_PHAN_THAN("ao_anh_phan_than", "aoanh", "Ảo Ảnh Phân Thân", Material.NETHERITE_SWORD, "cavoi.skill.aoanh"),
    LOI_PHAT("loi_phat", "loiphat", "Lôi Phạt", Material.LIGHTNING_ROD, "cavoi.skill.loiphat");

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
            case "tethien", "tethiendaithanh", "nhuy", "kimcobong", "wukong", "monkey", "gay", "gaytethien", "bong" -> TE_THIEN;
            case "tethien2", "tt2", "tethienv2", "gay2", "gaylon", "khonglo", "ruyi2", "kimcobong2" -> TE_THIEN_2;
            case "thienthach", "thienthachgioi", "meteor", "magma", "macma", "ttg" -> THIEN_THACH_GIOI;
            case "hoden", "blackhole", "hole", "hd", "vutru", "hacdien", "hohacdien", "singular" -> HO_DEN;
            case "bijan", "samac", "samacthanthu", "xebuyt", "bus", "smtt", "camel", "lacda" -> SA_MAC_THAN_THU;
            case "flo", "florentino", "haohoa", "nemhoa", "hoa", "flower", "muaflo" -> HAO_HOA;
            case "kon", "fox", "quycao", "kitsune", "aki", "chainsaw", "cao", "soi", "quysoi" -> QUY_CAO;
            case "longkich", "trieuvan", "zhaoyun", "lk", "nhaythuong", "cuoitrieuvan", "dragonthrust" -> LONG_KICH;
            case "saobang", "muasaobang", "starfall", "starshower", "msb", "sao", "comet" -> MUA_SAO_BANG;
            case "recay", "mocdon", "moc", "troibuoc", "troichat", "cothu", "root", "vine", "rc" -> RE_CAY_TROI_BUOC;
            case "rasen", "rasenshuriken", "naruto", "cuuvi", "phongdon", "rs" -> RASENSHURIKEN;
            case "thuylong", "nolong", "thuylongquyen", "rongnuoc", "tlq" -> THUY_LONG_QUYEN;
            case "thienthu", "vanchuong", "thienthuquanam", "quanam", "budda", "ttqa" -> THIEN_THU_QUAN_AM;
            case "songthan", "haithan", "tamxoa", "tsunami", "wave", "st" -> SONG_THAN;
            case "aoanh", "phanthan", "murad", "zoro", "chemnhanh", "aapt" -> AO_ANH_PHAN_THAN;
            case "loiphat", "thor", "enel", "samset", "set", "lp" -> LOI_PHAT;
            default -> null;
        };
    }
}
