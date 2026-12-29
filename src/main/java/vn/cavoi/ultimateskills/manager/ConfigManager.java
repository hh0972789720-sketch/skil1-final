package vn.cavoi.ultimateskills.manager;

import vn.cavoi.ultimateskills.CaVoiUltimateSkills;
import vn.cavoi.ultimateskills.model.SkillTrigger;
import vn.cavoi.ultimateskills.model.SkillType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ConfigManager {
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character('&')
            .hexColors()
            .build();

    private final CaVoiUltimateSkills plugin;
    private final Map<UUID, Integer> activeCastStars = new ConcurrentHashMap<>();
    private FileConfiguration skillsConfig;
    private File skillsFile;

    public ConfigManager(CaVoiUltimateSkills plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        plugin.saveDefaultConfig();
        plugin.reloadConfig();

        skillsFile = new File(plugin.getDataFolder(), "skills.yml");
        if (!skillsFile.exists()) {
            plugin.saveResource("skills.yml", false);
        }
        skillsConfig = YamlConfiguration.loadConfiguration(skillsFile);
    }

    public void saveSkillsConfig() {
        try {
            skillsConfig.save(skillsFile);
        } catch (Exception ex) {
            plugin.getLogger().warning("Khong the luu skills.yml: " + ex.getMessage());
        }
    }

    public FileConfiguration getSkillsConfig() {
        return skillsConfig;
    }

    @Nullable
    public ConfigurationSection getSkillSection(SkillType type) {
        return skillsConfig.getConfigurationSection("skills." + type.getConfigKey());
    }

    public boolean isSkillEnabled(SkillType type) {
        return skillsConfig.getBoolean("skills." + type.getConfigKey() + ".enabled", true);
    }

    public void setSkillEnabled(SkillType type, boolean enabled) {
        skillsConfig.set("skills." + type.getConfigKey() + ".enabled", enabled);
        saveSkillsConfig();
    }

    public String getSkillName(SkillType type) {
        return skillsConfig.getString("skills." + type.getConfigKey() + ".display-name", type.getDefaultDisplayName());
    }

    public String getSkillPermission(SkillType type) {
        return skillsConfig.getString("skills." + type.getConfigKey() + ".permission", type.getDefaultPermission());
    }

    public double getDouble(SkillType type, String key, double fallback) {
        return skillsConfig.getDouble("skills." + type.getConfigKey() + "." + key, fallback);
    }

    public int getInt(SkillType type, String key, int fallback) {
        return skillsConfig.getInt("skills." + type.getConfigKey() + "." + key, fallback);
    }

    public boolean getBoolean(SkillType type, String key, boolean fallback) {
        return skillsConfig.getBoolean("skills." + type.getConfigKey() + "." + key, fallback);
    }

    public String getString(SkillType type, String key, String fallback) {
        return skillsConfig.getString("skills." + type.getConfigKey() + "." + key, fallback);
    }

    public Material getMaterial(SkillType type, String key, Material fallback) {
        String raw = getString(type, key, fallback.name()).toUpperCase(Locale.ROOT);
        Material mat = Material.matchMaterial(raw);
        return mat != null ? mat : fallback;
    }

    public String getGuiTitle() {
        return plugin.getConfig().getString("gui.title", "Cá Voi Ultimate Skills");
    }

    public boolean isRequireWeaponInHand() {
        return plugin.getConfig().getBoolean("binding.require-weapon-in-hand", false);
    }

    public boolean isAllowReplaceBoundSkill() {
        return plugin.getConfig().getBoolean("binding.allow-replace-bound-skill", true);
    }

    public List<String> getAllowedWeaponPatterns() {
        List<String> patterns = plugin.getConfig().getStringList("binding.allowed-weapon-patterns");
        if (patterns.isEmpty()) {
            return List.of("_SWORD", "_AXE", "TRIDENT", "MACE", "BOW", "CROSSBOW");
        }
        return patterns;
    }

    public boolean isProtectSpawn() {
        return plugin.getConfig().getBoolean("protection.protect-spawn", true);
    }

    public int getSpawnProtectionRadius() {
        return plugin.getConfig().getInt("protection.spawn-protection-radius", 0);
    }

    public boolean isRespectWorldGuard() {
        return plugin.getConfig().getBoolean("protection.respect-worldguard", true);
    }

    public boolean isRespectGriefPrevention() {
        return plugin.getConfig().getBoolean("protection.respect-griefprevention", true);
    }

    public boolean isAllowPvP() {
        return plugin.getConfig().getBoolean("protection.allow-pvp", true);
    }

    public List<String> getBlockedWorlds() {
        return plugin.getConfig().getStringList("protection.blocked-worlds");
    }

    public int clampStars(int stars) {
        return Math.max(1, Math.min(5, stars));
    }

    public double getStarDamageMultiplier(int stars) {
        return switch (clampStars(stars)) {
            case 2 -> 1.35;
            case 3 -> 1.75;
            case 4 -> 2.20;
            case 5 -> 2.80;
            default -> 1.00;
        };
    }

    public double getStarDurationMultiplier(int stars) {
        return switch (clampStars(stars)) {
            case 2 -> 1.15;
            case 3 -> 1.30;
            case 4 -> 1.45;
            case 5 -> 1.65;
            default -> 1.00;
        };
    }

    public void setActiveCastStars(UUID playerId, int stars) {
        activeCastStars.put(playerId, clampStars(stars));
    }

    public int getActiveCastStars(UUID playerId) {
        return activeCastStars.getOrDefault(playerId, 1);
    }

    public double getActiveStarMultiplier(UUID playerId) {
        return getStarDamageMultiplier(getActiveCastStars(playerId));
    }

    public double getActiveStarDurationMultiplier(UUID playerId) {
        return getStarDurationMultiplier(getActiveCastStars(playerId));
    }

    public String getStarBar(int stars) {
        int s = clampStars(stars);
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i <= 5; i++) {
            sb.append(i <= s ? "★" : "☆");
        }
        return sb.toString();
    }

    public String getSkillAccentHex(SkillType type) {
        return switch (type) {
            case VAN_KIEM_QUY_TONG -> "#38BDF8";
            case THIEN_DAO_GIANG_LAM -> "#FACC15";
            case THUC_TU -> "#C084FC";
            case VO_LUONG_KHONG_SU -> "#2DD4BF";
            case PHUC_MA_NGU_TRU_TU -> "#F87171";
            case TE_THIEN -> "#FBBF24";
            case TE_THIEN_2 -> "#FB923C";
            case THIEN_THACH_GIOI -> "#F97316";
            case HO_DEN -> "#A855F7";
            case SA_MAC_THAN_THU -> "#EAB308";
            case HAO_HOA -> "#F472B6";
            case QUY_CAO -> "#FB7185";
            case LONG_KICH -> "#38BDF8";
            case MUA_SAO_BANG -> "#A5B4FC";
            case RE_CAY_TROI_BUOC -> "#22C55E";
            case RASENSHURIKEN -> "#06B6D4";
            case THUY_LONG_QUYEN -> "#0EA5E9";
            case THIEN_THU_QUAN_AM -> "#FBBF24";
            case SONG_THAN -> "#0284C7";
            case AO_ANH_PHAN_THAN -> "#F43F5E";
            case LOI_PHAT -> "#FDE047";
        };
    }

    public String getSkillClassTitle(SkillType type) {
        return switch (type) {
            case VAN_KIEM_QUY_TONG -> "Kiếm Tiên Vạn Kiếm";
            case THIEN_DAO_GIANG_LAM -> "Thiên Đạo Pháp Sư";
            case THUC_TU -> "Hư Không Thuật Sư";
            case VO_LUONG_KHONG_SU -> "Vô Lượng Đế Vương";
            case PHUC_MA_NGU_TRU_TU -> "Chú Thuật Vương";
            case TE_THIEN -> "Mỹ Hầu Vương";
            case TE_THIEN_2 -> "Đại Thánh Tề Thiên";
            case THIEN_THACH_GIOI -> "Hỏa Tinh Sư";
            case HO_DEN -> "Hắc Ám Pháp Sư";
            case SA_MAC_THAN_THU -> "Đấu Sĩ Sa Mạc";
            case HAO_HOA -> "Hào Hoa Kiếm Khách";
            case QUY_CAO -> "Thợ Săn Quỷ";
            case LONG_KICH -> "Long Thương Chiến Thần";
            case MUA_SAO_BANG -> "Tinh Hà Pháp Sư";
            case RE_CAY_TROI_BUOC -> "Mộc Độn Pháp Sư";
            case RASENSHURIKEN -> "Nhẫn Giả Phong Độn";
            case THUY_LONG_QUYEN -> "Thủy Long Pháp Sư";
            case THIEN_THU_QUAN_AM -> "Thiên Thủ La Hán";
            case SONG_THAN -> "Hải Thần Tam Xoa";
            case AO_ANH_PHAN_THAN -> "Kiếm Ảnh Phân Thân";
            case LOI_PHAT -> "Lôi Thần Giáng Thế";
        };
    }

    private String formatNumber(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.05) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format(Locale.US, "%.1f", value);
    }

    public List<String> buildSkillLoreCardRaw(SkillType type, int stars) {
        return buildSkillLoreCardRaw(type, stars, SkillTrigger.RIGHT_CLICK);
    }

    public List<String> buildSkillLoreCardRaw(SkillType type, int stars, SkillTrigger trigger) {
        int s = clampStars(stars);
        SkillTrigger safeTrigger = trigger == null ? SkillTrigger.RIGHT_CLICK : trigger;
        double mult = getStarDamageMultiplier(s);
        double durMult = getStarDurationMultiplier(s);
        String accent = "&" + getSkillAccentHex(type);
        String name = getSkillName(type);
        String classTitle = getSkillClassTitle(type);
        String starsStr = getStarBar(s);

        List<String> lines = new ArrayList<>();
        lines.add(accent + "● &l" + name + " &#FDBA74" + safeTrigger.getBadge());
        lines.add("&7◈ Cấp &#FACC15" + s + "&7/5 &#FACC15" + starsStr + " &8| " + accent + "✦ " + classTitle);
        lines.add(accent + "----------------------");

        switch (type) {
            case VAN_KIEM_QUY_TONG -> {
                int count = Math.max(4, getInt(type, "sword-count", 24));
                double range = getDouble(type, "target-range", 15.0);
                double dmg = getDouble(type, "damage-per-sword", 3.5) * mult;
                lines.add("&8▸ &fTriệu hồi " + accent + "phi kiếm &f(" + "&#FACC15" + count + "&f) khóa mục tiêu &#FACC15" + formatNumber(range) + " &fblock.");
                lines.add("&8▸ &fPhóng liên hoàn gây &#FB923C" + formatNumber(dmg) + " &fsát thương mỗi kiếm.");
            }
            case THIEN_DAO_GIANG_LAM -> {
                double radius = getDouble(type, "damage-radius", 5.0);
                double dmg = getDouble(type, "damage", 18.0) * mult;
                lines.add("&8▸ &fGiáng " + accent + "đại kiếm vàng &ftừ trời bán kính &#FACC15" + formatNumber(radius) + " &fblock.");
                lines.add("&8▸ &fNổ chấn động gây &#FB923C" + formatNumber(dmg) + " &fsát thương diện rộng.");
            }
            case THUC_TU -> {
                double range = getDouble(type, "beam-range", 30.0);
                double dmg = getDouble(type, "damage", 24.0) * mult;
                lines.add("&8▸ &fTụ " + accent + "24 kính tím + 8 nụ thạch anh &frồi bắn xoay tròn.");
                lines.add("&8▸ &fQuét qua &#FACC15" + formatNumber(range) + " &fblock gây &#FB923C" + formatNumber(dmg) + " &fsát thương.");
            }
            case VO_LUONG_KHONG_SU -> {
                int dur = Math.max(2, (int) Math.round(getInt(type, "duration-seconds", 8) * durMult));
                lines.add("&8▸ &fLãnh địa " + accent + "Sculk &f(1s): quá tải nhận thức &#FACC15" + dur + "s&f.");
                lines.add("&8▸ &fTê liệt địch & cấp &#FB923CNhìn bóng tối &fcho mọi người vào.");
            }
            case PHUC_MA_NGU_TRU_TU -> {
                int dur = Math.max(2, getInt(type, "duration-seconds", 8));
                double dmg = getDouble(type, "slash-damage", 3.0) * mult;
                lines.add("&8▸ &fKhai triển " + accent + "khám thờ &f(1s) chém trong &#FACC15" + dur + "s&f.");
                lines.add("&8▸ &fGây &#FB923C" + formatNumber(dmg) + " &fsát thương & Nhìn bóng tối cho mọi người.");
            }
            case TE_THIEN -> {
                double radius = getDouble(type, "damage-radius", 6.0);
                double dmg = getDouble(type, "damage", 22.0) * mult;
                lines.add("&8▸ &fGậy " + accent + "Như Ý 88 khối &fđâm chéo vùng &#FACC15" + formatNumber(radius) + " &fblock.");
                lines.add("&8▸ &fGây &#FB923C" + formatNumber(dmg) + " &fsát thương rồi thu nhỏ dần biến mất.");
            }
            case TE_THIEN_2 -> {
                double radius = getDouble(type, "damage-radius", 6.5);
                double dmg = getDouble(type, "damage", 25.0) * mult;
                lines.add("&8▸ &fGậy " + accent + "mọc trước mặt&f, lớn dần rồi đổ xuống mục tiêu.");
                lines.add("&8▸ &fChấn động &#FACC15" + formatNumber(radius) + " &fblock gây &#FB923C" + formatNumber(dmg) + " &fsát thương.");
            }
            case THIEN_THACH_GIOI -> {
                int count = Math.max(3, getInt(type, "meteor-count", 6));
                double radius = getDouble(type, "damage-radius", 8.0);
                double dmg = getDouble(type, "damage", 26.0) * mult;
                lines.add("&8▸ &fGọi &#FACC15" + count + " &f" + accent + "thiên thạch magma &fdội vùng &#FACC15" + formatNumber(radius) + " &fblock.");
                lines.add("&8▸ &fNổ núi lửa gây &#FB923C" + formatNumber(dmg) + " &fsát thương & thiêu đốt.");
            }
            case HO_DEN -> {
                double pull = getDouble(type, "pull-radius", 10.0);
                double dmg = getDouble(type, "damage", 34.0) * mult;
                lines.add("&8▸ &fTạo " + accent + "hố đen &fhút mọi sinh vật trong &#FACC15" + formatNumber(pull) + " &fblock.");
                lines.add("&8▸ &fHết giờ, hố đen phát nổ gây &#FB923C" + formatNumber(dmg) + " &fsát thương.");
            }
            case SA_MAC_THAN_THU -> {
                double dmg = getDouble(type, "damage", 28.0) * mult;
                double dur = getDouble(type, "duration-seconds", 7.0);
                lines.add("&8▸ &fTự cưỡi & lái " + accent + "thần thú &f(&#FACC15" + formatNumber(dur) + "s&f), đâm tường không nổ.");
                lines.add("&8▸ &fTông trúng sinh vật phát nổ gây &#FB923C" + formatNumber(dmg) + " &fsát thương.");
            }
            case HAO_HOA -> {
                double stun = getDouble(type, "stun-seconds", 1.2);
                double slashDmg = getDouble(type, "slash-damage", 12.0) * mult;
                double reduceCd = getDouble(type, "cooldown-reduce-on-full-combo", 3.0);
                lines.add("&8▸ &fNém " + accent + "Tulip Hồng &fchoáng &#FACC15" + formatNumber(stun) + "s&f, rơi 3 bông hoa.");
                lines.add("&8▸ &fNhặt chém &#FB923C" + formatNumber(slashDmg) + " &fsát thương (3/3 x1.5, &a-" + formatNumber(reduceCd) + "s&f hồi chiêu).");
            }
            case QUY_CAO -> {
                double dmg = getDouble(type, "damage", 30.0) * mult;
                double stun = getDouble(type, "stun-seconds", 1.5);
                double bleed = getDouble(type, "bleed-seconds", 4.0);
                lines.add("&8▸ &fHô "&#FB7185Kon!&f" gọi " + accent + "Quỷ Cáo &flao lên cắn xéo từ bên cạnh chân.");
                lines.add("&8▸ &fMáu bắn tung tóe gây &#FB923C" + formatNumber(dmg) + " &fsát thương, choáng &#FACC15" + formatNumber(stun) + "s &f& chảy máu &#FACC15" + formatNumber(bleed) + "s&f.");
            }
            case LONG_KICH -> {
                double jumpH = getDouble(type, "jump-height", 4.0);
                double dmg = getDouble(type, "damage", 14.0) * mult * 2.0;
                lines.add("&8▸ &fBay lên &#FACC15" + formatNumber(jumpH) + " khối &frồi lao xuống cắm " + accent + "Long Thương&f.");
                lines.add("&8▸ &fTrúng địch: &#FB923C" + formatNumber(dmg) + " (×2 vật lý) &f· Hụt: không hiệu ứng.");
            }
            case MUA_SAO_BANG -> {
                int count = Math.max(4, getInt(type, "star-count", 16));
                double radius = getDouble(type, "area-radius", 8.5);
                double dmg = getDouble(type, "damage", 16.0) * mult;
                lines.add("&8▸ &fGọi &#FACC15" + count + " &f" + accent + "sao băng &flao chéo vùng &#FACC15" + formatNumber(radius) + " &fblock.");
                lines.add("&8▸ &fNổ tinh tú gây &#FB923C" + formatNumber(dmg) + " &fsát thương diện rộng.");
            }
            case RE_CAY_TROI_BUOC -> {
                double size = getDouble(type, "area-size", 20.0);
                double dur = getDouble(type, "root-duration-seconds", 10.0);
                double dmg = getDouble(type, "damage", 2.5) * mult;
                double interval = getDouble(type, "tick-damage-interval", 1.0);
                lines.add("&8▸ &fVùng &#FACC15" + formatNumber(size) + "×" + formatNumber(size) + " &fblock: " + accent + "rễ cây &fquấn chặt trói bất động &#FACC15" + formatNumber(dur) + "s&f.");
                lines.add("&8▸ &fSiết chặt gây &#FB923C" + formatNumber(dmg) + " &fsát thương mỗi &#FACC15" + formatNumber(interval) + "s&f.");
            }
            case RASENSHURIKEN -> {
                double range = getDouble(type, "throw-range", 26.0);
                double radius = getDouble(type, "vortex-radius", 7.0);
                double dmg = getDouble(type, "damage", 4.5) * mult;
                lines.add("&8▸ &fNén " + accent + "Rasenshuriken &fném &#FACC15" + formatNumber(range) + " &fblock nổ lốc xoáy hút.");
                lines.add("&8▸ &fXé địch bán kính &#FACC15" + formatNumber(radius) + " &fblock gây &#FB923C" + formatNumber(dmg) + " &fmỗi nhịp.");
            }
            case THUY_LONG_QUYEN -> {
                int seg = getInt(type, "segment-count", 18);
                double range = getDouble(type, "dragon-range", 24.0);
                double dmg = getDouble(type, "damage", 20.0) * mult;
                lines.add("&8▸ &fGọi " + accent + "rồng nước &f(&#FACC15" + seg + " đốt&f) lao xa &#FACC15" + formatNumber(range) + " &fblock.");
                lines.add("&8▸ &fCuốn bay & gây &#FB923C" + formatNumber(dmg) + " &fsát thương kèm làm chậm.");
            }
            case THIEN_THU_QUAN_AM -> {
                int hands = getInt(type, "hand-count", 12);
                double radius = getDouble(type, "area-radius", 6.5);
                double dmg = getDouble(type, "damage", 6.5) * mult;
                lines.add("&8▸ &fDựng &#FACC15" + hands + " &f" + accent + "bàn tay vàng &fsau lưng rồi đấm liên hoàn.");
                lines.add("&8▸ &fChưởng kích vùng &#FACC15" + formatNumber(radius) + " &fblock gây &#FB923C" + formatNumber(dmg) + "&f/chưởng.");
            }
            case SONG_THAN -> {
                double w = getDouble(type, "wave-width", 14.0);
                double h = getDouble(type, "wave-height", 6.0);
                double dmg = getDouble(type, "damage", 5.0) * mult;
                lines.add("&8▸ &fGọi " + accent + "sóng thần &frộng &#FACC15" + formatNumber(w) + " &fcao &#FACC15" + formatNumber(h) + " &fblock.");
                lines.add("&8▸ &fCuốn trôi, làm chậm & gây &#FB923C" + formatNumber(dmg) + "&f/đợt.");
            }
            case AO_ANH_PHAN_THAN -> {
                int count = getInt(type, "dash-count", 6);
                double sDmg = getDouble(type, "slash-damage", 5.0) * mult;
                double fDmg = getDouble(type, "finisher-damage", 18.0) * mult;
                lines.add("&8▸ &fLướt &#FACC15" + count + " &fnhát quanh địch để lại " + accent + "dư ảnh&f.");
                lines.add("&8▸ &fChém &#FB923C" + formatNumber(sDmg) + "&f/nhát & bùng nổ cuối &#FB923C" + formatNumber(fDmg) + "&f.");
            }
            case LOI_PHAT -> {
                double radius = getDouble(type, "strike-radius", 7.5);
                double stun = getDouble(type, "stun-seconds", 2.5);
                double dmg = getDouble(type, "damage", 28.0) * mult;
                lines.add("&8▸ &fTụ mây đen giáng 1 " + accent + "tia sét khổng lồ &fvùng &#FACC15" + formatNumber(radius) + "&f.");
                lines.add("&8▸ &fGây &#FB923C" + formatNumber(dmg) + " &fsát thương & choáng &#FACC15" + formatNumber(stun) + "s&f.");
            }
        }
        return lines;
    }

    public Component formatMessage(String messageKey, Map<String, String> placeholders) {
        String prefix = plugin.getConfig().getString("prefix", "");
        String raw = plugin.getConfig().getString("messages." + messageKey, messageKey);
        for (Map.Entry<String, String> entry : placeholders.entrySet()) {
            raw = raw.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return LEGACY.deserialize(prefix + raw);
    }

    public Component formatRaw(String legacyText) {
        return LEGACY.deserialize(legacyText);
    }

    public Component formatCardLine(String legacyText) {
        return LEGACY.deserialize(legacyText).decoration(TextDecoration.ITALIC, false);
    }
}
