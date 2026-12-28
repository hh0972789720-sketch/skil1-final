package vn.cavoi.ultimateskills.model;

import org.jetbrains.annotations.Nullable;

import java.text.Normalizer;
import java.util.Locale;

public enum SkinItemType {
    KIM_CO_BONG(
            "kimcobong",
            "kim_co_bong_hoang_kim",
            "Kim Cô Bổng Hoàng Kim",
            "&#FACC15",
            1001,
            "kimcobong", "nhuy", "gay", "gaynhuy", "ruyi", "dragonstaff",
            "kimcobonghoangkim", "tethien", "gayvang", "kcb"
    ),
    KIEM_FIO(
            "kiemfio",
            "kiem_fio",
            "Kiếm Fio",
            "&#38BDF8",
            1002,
            "kiemfio", "kiemflo", "fio", "flo", "florentino", "haohoa",
            "kiemhoangkim", "hoakiem", "bangkem", "kiemfiohoangkim"
    ),
    LUOI_HAI_LINH_HON(
            "luoihai",
            "luoi_hai_linh_hon",
            "Lưỡi Hái Linh Hồn",
            "&#00E5B0",
            1003,
            "luoihai", "hai", "scythe", "soulscythe", "luoihailinhhon",
            "linhhon", "thanchet", "hachai", "haithanchet"
    ),
    HAC_KIM_DAO(
            "hackimdao",
            "hac_kim_dao",
            "Hắc Kim Đao",
            "&#FDE047",
            1004,
            "hackimdao", "hackim", "katana", "dao", "daoden", "daovang",
            "thunderbringer", "thunder", "samset", "kiemden", "hkd"
    ),
    CRUCIBLE_SWORD(
            "crucible",
            "crucible_sword",
            "Huyết Kiếm Crucible",
            "&#EF4444",
            1005,
            "crucible", "cruciblesword", "huyetkiem", "kiemdo", "lonung",
            "doom", "kiemlua", "huyet", "daikiemdo"
    ),
    HUYET_NGUYET_KIEM(
            "huyetnguyet",
            "huyet_nguyet_kiem",
            "Huyết Nguyệt Kiếm",
            "&#FF2626",
            1006,
            "huyetnguyet", "huyetnguyetkiem", "kiemmau", "bloodsabre",
            "bloodsword", "sabre", "huyetma", "dguard", "huyetdao"
    ),
    AWAKENED_LICHBLADE(
            "lichblade",
            "awakened_lichblade",
            "Băng Hồn Đại Kiếm",
            "&#5EEAD4",
            1007,
            "lichblade", "lich", "banghon", "awakened", "awakenedlichblade",
            "daikiembang", "kiembang", "kiemlinhhon"
    ),
    DAINSLEIF(
            "dainsleif",
            "dainsleif_sword",
            "Dainsleif",
            "&#F43F5E",
            1008,
            "dainsleif", "dain", "kiemdainsleif", "huyetthankiem",
            "thanhkiemdo", "crimsonblade", "kiemdomau"
    );

    private final String commandKey;
    private final String modelKey;
    private final String displayName;
    private final String accentColor;
    private final int customModelData;
    private final String[] aliases;

    SkinItemType(String commandKey, String modelKey, String displayName,
                 String accentColor, int customModelData, String... aliases) {
        this.commandKey = commandKey;
        this.modelKey = modelKey;
        this.displayName = displayName;
        this.accentColor = accentColor;
        this.customModelData = customModelData;
        this.aliases = aliases;
    }

    public String getCommandKey() {
        return commandKey;
    }

    public String getModelKey() {
        return modelKey;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getAccentColor() {
        return accentColor;
    }

    public int getCustomModelData() {
        return customModelData;
    }

    private static String normalize(String input) {
        if (input == null) {
            return "";
        }
        String lower = input.trim().toLowerCase(Locale.ROOT)
                .replace('đ', 'd')
                .replace('Đ', 'd');
        String decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}+", "")
                .replaceAll("[_\\s\\-]+", "");
    }

    @Nullable
    public static SkinItemType fromInput(String raw) {
        String key = normalize(raw);
        if (key.isEmpty()) {
            return null;
        }
        for (SkinItemType type : values()) {
            if (normalize(type.commandKey).equals(key)
                    || normalize(type.modelKey).equals(key)
                    || normalize(type.displayName).equals(key)) {
                return type;
            }
            for (String alias : type.aliases) {
                if (normalize(alias).equals(key)) {
                    return type;
                }
            }
        }
        return null;
    }
}
