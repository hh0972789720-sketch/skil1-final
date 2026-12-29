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
            "kimcobonghoangkim", "tethien", "gayvang", "kcb", "ngokhong"
    ),
    DARKIN_SCYTHE("darkinscythe", "darkin_scythe", "Darkin Scythe", "&#C084FC", 1002, "darkinscythe", "darkin_scythe"),
    CRUCIBLE_SWORD("cruciblesword", "crucible_sword", "Crucible Sword", "&#E2E8F0", 1003, "cruciblesword", "crucible_sword"),
    MOLTEN_EDGE("moltenedge", "molten_edge", "Molten Edge", "&#E2E8F0", 1004, "moltenedge", "molten_edge"),
    CAELESTIS("caelestis", "caelestis", "Caelestis", "&#E2E8F0", 1005, "caelestis"),
    WRAITHFANG("wraithfang", "wraithfang", "Wraithfang", "&#E2E8F0", 1006, "wraithfang"),
    STORMSCALE("stormscale", "stormscale", "Stormscale", "&#E2E8F0", 1007, "stormscale"),
    FROSTFALL("frostfall", "frostfall", "Frostfall", "&#E2E8F0", 1008, "frostfall"),
    DARKIN_BLADE("darkinblade", "darkin_blade", "Darkin Blade", "&#E2E8F0", 1009, "darkinblade", "darkin_blade"),
    SOULPYRE("soulpyre", "soulpyre", "Soul Pyre", "&#E2E8F0", 1010, "soulpyre"),
    DRAGONSLAYINGBLADE("dragonslayingblade", "dragonslayingblade", "Dragon Slayer", "&#E2E8F0", 1011, "dragonslayingblade"),
    DRAGONSLAYER_SWORDSPEAR("dragonslayerswordspear", "dragonslayer_swordspear", "Dragonslayer Swordspear", "&#2DD4BF", 1012, "dragonslayerswordspear", "dragonslayer_swordspear"),
    REQUIEM_OF_HELL("requiemofhell", "requiem_of_hell", "Requiem of the Ninth Abyss", "&#E2E8F0", 1013, "requiemofhell", "requiem_of_hell"),
    AWAKENED_LICHBLADE("awakenedlichblade", "awakened_lichblade", "Awakened Lichblade", "&#E2E8F0", 1014, "awakenedlichblade", "awakened_lichblade"),
    CREATIONSPLITTER("creationsplitter", "creationsplitter", "Creation Splitter", "&#E2E8F0", 1015, "creationsplitter"),
    EXCALIBUR("excalibur", "excalibur", "True Excalibur", "&#E2E8F0", 1016, "excalibur"),
    SOULRENDER("soulrender", "soulrender", "Soulrender", "&#E2E8F0", 1017, "soulrender"),
    MAGISCYTHE("magiscythe", "magiscythe", "Magi Scythe", "&#C084FC", 1018, "magiscythe"),
    STARS_EDGE("starsedge", "stars_edge", "Star's Edge", "&#E2E8F0", 1019, "starsedge", "stars_edge"),
    WHISPERWIND("whisperwind", "whisperwind", "Whisperwind", "&#E2E8F0", 1020, "whisperwind"),
    SCULKSCYTHE("sculkscythe", "sculkscythe", "Sculk Scythe", "&#C084FC", 1021, "sculkscythe"),
    SCULKCLEAVER("sculkcleaver", "sculkcleaver", "Sculk Cleaver", "&#FB923C", 1022, "sculkcleaver"),
    AQUANTICTRIDENT("aquantictrident", "aquantictrident", "Ocean's Rage", "&#2DD4BF", 1023, "aquantictrident"),
    DIVINE_REAPER("divinereaper", "divine_reaper", "Divine Reaper", "&#C084FC", 1024, "divinereaper", "divine_reaper"),
    SOUL_COLLECTOR("soulcollector", "soul_collector", "Soul Collector", "&#E2E8F0", 1025, "soulcollector", "soul_collector"),
    SOUL_DEVOURER("souldevourer", "soul_devourer", "Soul Devourer", "&#E2E8F0", 1026, "souldevourer", "soul_devourer"),
    PHEONIXGRACE("pheonixgrace", "pheonixgrace", "Pheonix Grace", "&#E2E8F0", 1027, "pheonixgrace"),
    FLORAL_SABRE("floralsabre", "floral_sabre", "Floral Sabre", "&#38BDF8", 1028, "floralsabre", "floral_sabre"),
    JADEHALBERD("jadehalberd", "jadehalberd", "Jade Halberd", "&#2DD4BF", 1029, "jadehalberd"),
    BLOODYDEATH("bloodydeath", "bloodydeath", "Bloody Death", "&#E2E8F0", 1030, "bloodydeath"),
    FROSTSCYTHE("frostscythe", "frostscythe", "Frost Scythe", "&#C084FC", 1031, "frostscythe"),
    AMETHYST_SHURIKEN("amethystshuriken", "amethyst_shuriken", "Amethyst Shuriken", "&#F472B6", 1032, "amethystshuriken", "amethyst_shuriken"),
    FALLENGODSWORD("fallengodsword", "fallengodsword", "Fallen God's Sword", "&#E2E8F0", 1033, "fallengodsword"),
    ABOMINABLESCYTHE("abominablescythe", "abominablescythe", "Abominable Scythe", "&#C084FC", 1034, "abominablescythe"),
    ABOMINABLEGREATSABER("abominablegreatsaber", "abominablegreatsaber", "Abominable Great Saber", "&#38BDF8", 1035, "abominablegreatsaber"),
    ANCIENT_ROYAL_GREAT_SWORD("ancientroyalgreatsword", "ancient_royal_great_sword", "Ancient Royal Great Sword", "&#E2E8F0", 1036, "ancientroyalgreatsword", "ancient_royal_great_sword"),
    GREENSCYTHE("greenscythe", "greenscythe", "Wraith Scythe", "&#C084FC", 1037, "greenscythe"),
    TENGENSBLADE("tengensblade", "tengensblade", "Tengen's Blade", "&#38BDF8", 1038, "tengensblade"),
    CRESCENTROSE("crescentrose", "crescentrose", "Crescent Rose", "&#E2E8F0", 1039, "crescentrose"),
    DIVINEAXERHITTA("divineaxerhitta", "divineaxerhitta", "Divine Axe Rhitta", "&#FB923C", 1040, "divineaxerhitta"),
    SABRE("sabre", "sabre", "Sabre", "&#38BDF8", 1041, "sabre");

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
