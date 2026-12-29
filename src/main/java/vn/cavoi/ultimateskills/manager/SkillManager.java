package vn.cavoi.ultimateskills.manager;

import vn.cavoi.ultimateskills.CaVoiUltimateSkills;
import vn.cavoi.ultimateskills.model.SkillTrigger;
import vn.cavoi.ultimateskills.model.SkillType;
import vn.cavoi.ultimateskills.skills.AoAnhPhanThanSkill;
import vn.cavoi.ultimateskills.skills.HaoHoaSkill;
import vn.cavoi.ultimateskills.skills.HoDenSkill;
import vn.cavoi.ultimateskills.skills.LoiPhatSkill;
import vn.cavoi.ultimateskills.skills.LongKichSkill;
import vn.cavoi.ultimateskills.skills.MuaSaoBangSkill;
import vn.cavoi.ultimateskills.skills.PhucMaNguTruTuSkill;
import vn.cavoi.ultimateskills.skills.QuyCaoSkill;
import vn.cavoi.ultimateskills.skills.RasenshurikenSkill;
import vn.cavoi.ultimateskills.skills.ReCayTroiBuocSkill;
import vn.cavoi.ultimateskills.skills.SaMacThanThuSkill;
import vn.cavoi.ultimateskills.skills.SongThanSkill;
import vn.cavoi.ultimateskills.skills.TeThien2Skill;
import vn.cavoi.ultimateskills.skills.TeThienSkill;
import vn.cavoi.ultimateskills.skills.ThienDaoGiangLamSkill;
import vn.cavoi.ultimateskills.skills.ThienThachGioiSkill;
import vn.cavoi.ultimateskills.skills.ThienThuQuanAmSkill;
import vn.cavoi.ultimateskills.skills.ThucTuSkill;
import vn.cavoi.ultimateskills.skills.ThuyLongQuyenSkill;
import vn.cavoi.ultimateskills.skills.VanKiemQuyTongSkill;
import vn.cavoi.ultimateskills.skills.VoLuongKhongSuSkill;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class SkillManager {
    private static final String LORE_MARKER = "[Cá Voi Skill]";
    private static final String CARD_MARKER = "〚 CHỦ ĐỘNG 〛";

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final CooldownManager cooldowns;
    private final ProtectionManager protection;
    private final NamespacedKey skillItemKey;
    private final NamespacedKey skillStarKey;
    private final NamespacedKey skillLoreLinesKey;

    private final List<Entity> trackedDisplays = new ArrayList<>();
    private final VanKiemQuyTongSkill vanKiemSkill;
    private final ThienDaoGiangLamSkill thienDaoSkill;
    private final ThucTuSkill thucTuSkill;
    private final VoLuongKhongSuSkill voLuongSkill;
    private final PhucMaNguTruTuSkill phucMaSkill;
    private final TeThienSkill teThienSkill;
    private final TeThien2Skill teThien2Skill;
    private final ThienThachGioiSkill thienThachSkill;
    private final HoDenSkill hoDenSkill;
    private final SaMacThanThuSkill saMacSkill;
    private final HaoHoaSkill haoHoaSkill;
    private final QuyCaoSkill quyCaoSkill;
    private final LongKichSkill longKichSkill;
    private final MuaSaoBangSkill muaSaoBangSkill;
    private final ReCayTroiBuocSkill reCayTroiBuocSkill;
    private final RasenshurikenSkill rasenshurikenSkill;
    private final ThuyLongQuyenSkill thuyLongQuyenSkill;
    private final ThienThuQuanAmSkill thienThuQuanAmSkill;
    private final SongThanSkill songThanSkill;
    private final AoAnhPhanThanSkill aoAnhPhanThanSkill;
    private final LoiPhatSkill loiPhatSkill;

    public SkillManager(
            CaVoiUltimateSkills plugin,
            ConfigManager config,
            CooldownManager cooldowns,
            ProtectionManager protection
    ) {
        this.plugin = plugin;
        this.config = config;
        this.cooldowns = cooldowns;
        this.protection = protection;
        this.skillItemKey = new NamespacedKey(plugin, "cavoi_skill_id");
        this.skillStarKey = new NamespacedKey(plugin, "cavoi_skill_star");
        this.skillLoreLinesKey = new NamespacedKey(plugin, "cavoi_skill_lore_lines");

        this.vanKiemSkill = new VanKiemQuyTongSkill(plugin, config, protection);
        this.thienDaoSkill = new ThienDaoGiangLamSkill(plugin, config, protection);
        this.thucTuSkill = new ThucTuSkill(plugin, config, protection);
        this.voLuongSkill = new VoLuongKhongSuSkill(plugin, config, protection);
        this.phucMaSkill = new PhucMaNguTruTuSkill(plugin, config, protection);
        this.teThienSkill = new TeThienSkill(plugin, config, protection);
        this.teThien2Skill = new TeThien2Skill(plugin, config, protection);
        this.thienThachSkill = new ThienThachGioiSkill(plugin, config, protection);
        this.hoDenSkill = new HoDenSkill(plugin, config, protection);
        this.saMacSkill = new SaMacThanThuSkill(plugin, config, protection);
        this.haoHoaSkill = new HaoHoaSkill(plugin, config, cooldowns, protection);
        this.quyCaoSkill = new QuyCaoSkill(plugin, config, protection);
        this.longKichSkill = new LongKichSkill(plugin, config, protection);
        this.muaSaoBangSkill = new MuaSaoBangSkill(plugin, config, protection);
        this.reCayTroiBuocSkill = new ReCayTroiBuocSkill(plugin, config, protection);
        this.rasenshurikenSkill = new RasenshurikenSkill(plugin, config, protection);
        this.thuyLongQuyenSkill = new ThuyLongQuyenSkill(plugin, config, protection);
        this.thienThuQuanAmSkill = new ThienThuQuanAmSkill(plugin, config, protection);
        this.songThanSkill = new SongThanSkill(plugin, config, protection);
        this.aoAnhPhanThanSkill = new AoAnhPhanThanSkill(plugin, config, protection);
        this.loiPhatSkill = new LoiPhatSkill(plugin, config, protection);
    }

    public boolean bindSkillToHeldWeapon(Player player, SkillType type) {
        return bindSkillToHeldWeapon(player, type, 1, SkillTrigger.RIGHT_CLICK);
    }

    public boolean bindSkillToHeldWeapon(Player player, SkillType type, int stars) {
        return bindSkillToHeldWeapon(player, type, stars, SkillTrigger.RIGHT_CLICK);
    }

    /**
     * Gan skill (1-5 sao) theo dung kieu kich hoat (chuot phai, chuot trai, ngoi+chuot phai, ngoi+chuot trai).
     * Co the gan toi da 4 skill khac nhau len cung 1 vat pham!
     */
    public boolean bindSkillToHeldWeapon(Player player, SkillType type, int stars, SkillTrigger trigger) {
        SkillTrigger safeTrigger = trigger == null ? SkillTrigger.RIGHT_CLICK : trigger;
        int clampedStars = config.clampStars(stars);
        String name = config.getSkillName(type);
        if (!config.isSkillEnabled(type)) {
            player.sendMessage(config.formatMessage("skill-disabled", Map.of("skill", name)));
            return false;
        }

        if (!player.hasPermission(config.getSkillPermission(type))) {
            player.sendMessage(config.formatMessage("no-permission", Map.of()));
            return false;
        }

        ItemStack held = player.getInventory().getItemInMainHand();
        if (config.isRequireWeaponInHand() && !isWeapon(held)) {
            player.sendMessage(config.formatMessage("must-hold-weapon", Map.of()));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.9f, 1.0f);
            return false;
        }

        if (held.getType().isAir()) {
            player.sendMessage(config.formatMessage("must-hold-weapon", Map.of()));
            return false;
        }

        SkillType existing = getSkillFromItem(held, safeTrigger);
        if (existing != null && !config.isAllowReplaceBoundSkill()) {
            player.sendMessage(config.formatMessage("already-bound", Map.of()));
            return false;
        }

        ItemMeta meta = held.getItemMeta();
        if (meta == null) {
            player.sendMessage(config.formatMessage("must-hold-weapon", Map.of()));
            return false;
        }

        // Giu nguyen lore goc & cac trigger khac tren cung vat pham, chi thay the dung trigger nay
        List<Component> newLore = stripSkillLoreForTrigger(meta.lore(), safeTrigger);
        List<String> cardLines = config.buildSkillLoreCardRaw(type, clampedStars, safeTrigger);

        // Luu theo khoa rieng cua tung trigger
        NamespacedKey triggerIdKey = new NamespacedKey(plugin, safeTrigger.getPdcIdKey());
        NamespacedKey triggerStarKey = new NamespacedKey(plugin, safeTrigger.getPdcStarKey());
        meta.getPersistentDataContainer().set(triggerIdKey, PersistentDataType.STRING, type.getConfigKey());
        meta.getPersistentDataContainer().set(triggerStarKey, PersistentDataType.INTEGER, clampedStars);

        // Dong bo khoa legacy cho RIGHT_CLICK de tuong thich nguoc
        if (safeTrigger == SkillTrigger.RIGHT_CLICK) {
            meta.getPersistentDataContainer().set(skillItemKey, PersistentDataType.STRING, type.getConfigKey());
            meta.getPersistentDataContainer().set(skillStarKey, PersistentDataType.INTEGER, clampedStars);
            meta.getPersistentDataContainer().set(skillLoreLinesKey, PersistentDataType.INTEGER, cardLines.size());
        }

        for (String line : cardLines) {
            newLore.add(config.formatCardLine(line));
        }
        meta.lore(newLore);

        held.setItemMeta(meta);
        player.getInventory().setItemInMainHand(held);
        player.playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.25f);
        player.sendMessage(config.formatMessage("bound-success", Map.of("skill", name + " (" + clampedStars + "★ · " + safeTrigger.getDisplayLabel() + ")")));
        return true;
    }

    public boolean unbindSkillFromHeldWeapon(Player player) {
        return unbindSkillFromHeldWeapon(player, null);
    }

    public boolean unbindSkillFromHeldWeapon(Player player, SkillTrigger trigger) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType().isAir()) {
            player.sendMessage(config.formatMessage("no-bound-skill", Map.of()));
            return false;
        }
        ItemMeta meta = held.getItemMeta();
        if (meta == null) {
            return false;
        }

        boolean removedAny = false;
        if (trigger == null) {
            for (SkillTrigger t : SkillTrigger.values()) {
                NamespacedKey idKey = new NamespacedKey(plugin, t.getPdcIdKey());
                NamespacedKey starKey = new NamespacedKey(plugin, t.getPdcStarKey());
                if (meta.getPersistentDataContainer().has(idKey, PersistentDataType.STRING)) {
                    removedAny = true;
                }
                meta.getPersistentDataContainer().remove(idKey);
                meta.getPersistentDataContainer().remove(starKey);
            }
            if (meta.getPersistentDataContainer().has(skillItemKey, PersistentDataType.STRING)) {
                removedAny = true;
            }
            meta.getPersistentDataContainer().remove(skillItemKey);
            meta.getPersistentDataContainer().remove(skillStarKey);
            meta.getPersistentDataContainer().remove(skillLoreLinesKey);
            meta.lore(stripSkillLoreForTrigger(meta.lore(), null));
        } else {
            NamespacedKey idKey = new NamespacedKey(plugin, trigger.getPdcIdKey());
            NamespacedKey starKey = new NamespacedKey(plugin, trigger.getPdcStarKey());
            if (meta.getPersistentDataContainer().has(idKey, PersistentDataType.STRING)) {
                removedAny = true;
            }
            meta.getPersistentDataContainer().remove(idKey);
            meta.getPersistentDataContainer().remove(starKey);
            if (trigger == SkillTrigger.RIGHT_CLICK) {
                if (meta.getPersistentDataContainer().has(skillItemKey, PersistentDataType.STRING)) {
                    removedAny = true;
                }
                meta.getPersistentDataContainer().remove(skillItemKey);
                meta.getPersistentDataContainer().remove(skillStarKey);
                meta.getPersistentDataContainer().remove(skillLoreLinesKey);
            }
            meta.lore(stripSkillLoreForTrigger(meta.lore(), trigger));
        }

        if (!removedAny) {
            player.sendMessage(config.formatMessage("no-bound-skill", Map.of()));
            return false;
        }

        held.setItemMeta(meta);
        player.getInventory().setItemInMainHand(held);
        player.playSound(player.getLocation(), Sound.BLOCK_GRINDSTONE_USE, 0.9f, 1.1f);
        player.sendMessage(config.formatMessage("unbound-success", Map.of()));
        return true;
    }

    private List<Component> stripSkillLoreForTrigger(List<Component> existingLore, SkillTrigger targetTrigger) {
        List<Component> clean = new ArrayList<>();
        if (existingLore == null) {
            return clean;
        }
        PlainTextComponentSerializer plain = PlainTextComponentSerializer.plainText();
        boolean skippingLegacy = false;
        boolean skippingCard = false;
        int cardSkipLeft = 0;
        for (Component line : existingLore) {
            String text = plain.serialize(line);
            boolean removeAll = (targetTrigger == null);

            if (text.contains(LORE_MARKER) && (removeAll || targetTrigger == SkillTrigger.RIGHT_CLICK)) {
                skippingLegacy = true;
                skippingCard = false;
                continue;
            }
            if (skippingLegacy && (text.startsWith("Kỹ năng:") || text.startsWith("Cooldown:"))) {
                continue;
            }
            skippingLegacy = false;

            boolean matchesCardHeader = false;
            if (removeAll) {
                if (text.contains(CARD_MARKER)) {
                    matchesCardHeader = true;
                } else {
                    for (SkillTrigger t : SkillTrigger.values()) {
                        if (text.contains(t.getBadge())) {
                            matchesCardHeader = true;
                            break;
                        }
                    }
                }
            } else {
                if (text.contains(targetTrigger.getBadge())
                        || (targetTrigger == SkillTrigger.RIGHT_CLICK && text.contains(CARD_MARKER))) {
                    matchesCardHeader = true;
                }
            }

            if (matchesCardHeader) {
                skippingCard = true;
                cardSkipLeft = 4;
                continue;
            }
            if (skippingCard && cardSkipLeft > 0) {
                if (text.startsWith("◈") || text.startsWith("---") || text.startsWith("▸")) {
                    cardSkipLeft--;
                    continue;
                }
                skippingCard = false;
                cardSkipLeft = 0;
            } else if (skippingCard) {
                skippingCard = false;
            }

            clean.add(line);
        }
        return clean;
    }

    public boolean isWeapon(ItemStack item) {
        if (item == null || item.getType().isAir()) {
            return false;
        }
        String matName = item.getType().name();
        for (String pattern : config.getAllowedWeaponPatterns()) {
            if (pattern.startsWith("_")) {
                if (matName.endsWith(pattern)) return true;
            } else if (matName.equalsIgnoreCase(pattern)) {
                return true;
            }
        }
        return false;
    }

    public boolean tryCastBoundSkill(Player player, SkillType type) {
        return tryCastBoundSkill(player, type, 1);
    }

    public boolean tryCastBoundSkill(Player player, SkillType type, int stars) {
        int clampedStars = config.clampStars(stars);
        String name = config.getSkillName(type);
        if (!config.isSkillEnabled(type)) {
            player.sendMessage(config.formatMessage("skill-disabled", Map.of("skill", name)));
            return false;
        }

        if (!player.hasPermission(config.getSkillPermission(type))) {
            player.sendMessage(config.formatMessage("no-permission", Map.of()));
            return false;
        }

        if (!protection.canUseSkillAt(player, player.getLocation())) {
            player.sendMessage(config.formatMessage("protected-area", Map.of()));
            return false;
        }

        if (cooldowns.isOnCooldown(player.getUniqueId(), type)) {
            double remaining = cooldowns.getRemainingSeconds(player.getUniqueId(), type);
            player.sendMessage(config.formatMessage("cooldown", Map.of(
                    "skill", name,
                    "time", String.valueOf(remaining)
            )));
            return false;
        }

        // Luu cap sao dang kich hoat cho nguoi choi truoc khi goi cast (skill tu doc 1 lan thanh bien final)
        config.setActiveCastStars(player.getUniqueId(), clampedStars);

        boolean success = switch (type) {
            case VAN_KIEM_QUY_TONG -> vanKiemSkill.cast(player, trackedDisplays);
            case THIEN_DAO_GIANG_LAM -> thienDaoSkill.cast(player, trackedDisplays);
            case THUC_TU -> thucTuSkill.cast(player, trackedDisplays);
            case VO_LUONG_KHONG_SU -> voLuongSkill.cast(player, trackedDisplays);
            case PHUC_MA_NGU_TRU_TU -> phucMaSkill.cast(player, trackedDisplays);
            case TE_THIEN -> teThienSkill.cast(player, trackedDisplays);
            case TE_THIEN_2 -> teThien2Skill.cast(player, trackedDisplays);
            case THIEN_THACH_GIOI -> thienThachSkill.cast(player, trackedDisplays);
            case HO_DEN -> hoDenSkill.cast(player, trackedDisplays);
            case SA_MAC_THAN_THU -> saMacSkill.cast(player, trackedDisplays);
            case HAO_HOA -> haoHoaSkill.cast(player, trackedDisplays);
            case QUY_CAO -> quyCaoSkill.cast(player, trackedDisplays);
            case LONG_KICH -> longKichSkill.cast(player, trackedDisplays);
            case MUA_SAO_BANG -> muaSaoBangSkill.cast(player, trackedDisplays);
            case RE_CAY_TROI_BUOC -> reCayTroiBuocSkill.cast(player, trackedDisplays);
            case RASENSHURIKEN -> rasenshurikenSkill.cast(player, trackedDisplays);
            case THUY_LONG_QUYEN -> thuyLongQuyenSkill.cast(player, trackedDisplays);
            case THIEN_THU_QUAN_AM -> thienThuQuanAmSkill.cast(player, trackedDisplays);
            case SONG_THAN -> songThanSkill.cast(player, trackedDisplays);
            case AO_ANH_PHAN_THAN -> aoAnhPhanThanSkill.cast(player, trackedDisplays);
            case LOI_PHAT -> loiPhatSkill.cast(player, trackedDisplays);
        };

        if (success) {
            double cd = config.getDouble(type, "cooldown", 30.0);
            cooldowns.setCooldown(player.getUniqueId(), type, cd);
            player.sendMessage(config.formatMessage("skill-cast", Map.of("skill", name + " (" + clampedStars + "★)")));
        }
        return success;
    }

    public SkillType getSkillFromItem(ItemStack item) {
        return getSkillFromItem(item, SkillTrigger.RIGHT_CLICK);
    }

    public SkillType getSkillFromItem(ItemStack item, SkillTrigger trigger) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return null;
        }
        SkillTrigger safeTrigger = trigger == null ? SkillTrigger.RIGHT_CLICK : trigger;
        NamespacedKey idKey = new NamespacedKey(plugin, safeTrigger.getPdcIdKey());
        String key = item.getItemMeta().getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
        if (key == null && safeTrigger == SkillTrigger.RIGHT_CLICK) {
            key = item.getItemMeta().getPersistentDataContainer().get(skillItemKey, PersistentDataType.STRING);
        }
        return key == null ? null : SkillType.fromInput(key);
    }

    public int getStarsFromItem(ItemStack item) {
        return getStarsFromItem(item, SkillTrigger.RIGHT_CLICK);
    }

    public int getStarsFromItem(ItemStack item, SkillTrigger trigger) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return 1;
        }
        SkillTrigger safeTrigger = trigger == null ? SkillTrigger.RIGHT_CLICK : trigger;
        NamespacedKey starKey = new NamespacedKey(plugin, safeTrigger.getPdcStarKey());
        Integer stars = item.getItemMeta().getPersistentDataContainer().get(starKey, PersistentDataType.INTEGER);
        if (stars == null && safeTrigger == SkillTrigger.RIGHT_CLICK) {
            stars = item.getItemMeta().getPersistentDataContainer().get(skillStarKey, PersistentDataType.INTEGER);
        }
        return stars == null ? 1 : config.clampStars(stars);
    }

    public void cleanupAll() {
        for (Entity entity : new ArrayList<>(trackedDisplays)) {
            if (entity != null && entity.isValid()) {
                entity.remove();
            }
        }
        trackedDisplays.clear();
        voLuongSkill.restoreAllActiveDomains();
        phucMaSkill.restoreAllActiveDomains();
    }
}
