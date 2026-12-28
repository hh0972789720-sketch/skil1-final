package vn.cavoi.ultimateskills.manager;

import vn.cavoi.ultimateskills.CaVoiUltimateSkills;
import vn.cavoi.ultimateskills.model.SkillType;
import vn.cavoi.ultimateskills.skills.HaoHoaSkill;
import vn.cavoi.ultimateskills.skills.HoDenSkill;
import vn.cavoi.ultimateskills.skills.PhucMaNguTruTuSkill;
import vn.cavoi.ultimateskills.skills.SaMacThanThuSkill;
import vn.cavoi.ultimateskills.skills.TeThien2Skill;
import vn.cavoi.ultimateskills.skills.TeThienSkill;
import vn.cavoi.ultimateskills.skills.ThienDaoGiangLamSkill;
import vn.cavoi.ultimateskills.skills.ThienThachGioiSkill;
import vn.cavoi.ultimateskills.skills.ThucTuSkill;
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
        this.haoHoaSkill = new HaoHoaSkill(plugin, config, protection);
    }

    public boolean bindSkillToHeldWeapon(Player player, SkillType type) {
        return bindSkillToHeldWeapon(player, type, 1);
    }

    /**
     * Gan skill (1-5 sao) vao vat pham bat ky dang cam tren tay chinh (mac dinh cho phep TAT CA vat pham, tru tay trong).
     * Neu admin bat binding.require-weapon-in-hand: true thi se chi cho phep vu khi.
     */
    public boolean bindSkillToHeldWeapon(Player player, SkillType type, int stars) {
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

        SkillType existing = getSkillFromItem(held);
        if (existing != null && !config.isAllowReplaceBoundSkill()) {
            player.sendMessage(config.formatMessage("already-bound", Map.of()));
            return false;
        }

        ItemMeta meta = held.getItemMeta();
        if (meta == null) {
            player.sendMessage(config.formatMessage("must-hold-weapon", Map.of()));
            return false;
        }

        // Giu nguyen lore goc cua vat pham va xoa card skill cu (neu co) truoc khi them moi
        List<Component> newLore = stripSkillLore(meta.lore());
        List<String> cardLines = config.buildSkillLoreCardRaw(type, clampedStars);

        // Luu ID ky nang, cap sao (1-5) va so dong lore card vao PersistentDataContainer
        meta.getPersistentDataContainer().set(skillItemKey, PersistentDataType.STRING, type.getConfigKey());
        meta.getPersistentDataContainer().set(skillStarKey, PersistentDataType.INTEGER, clampedStars);
        meta.getPersistentDataContainer().set(skillLoreLinesKey, PersistentDataType.INTEGER, cardLines.size());

        for (String line : cardLines) {
            newLore.add(config.formatCardLine(line));
        }
        meta.lore(newLore);

        held.setItemMeta(meta);
        player.getInventory().setItemInMainHand(held);
        player.playSound(player.getLocation(), Sound.BLOCK_ENCHANTMENT_TABLE_USE, 1.0f, 1.25f);
        player.sendMessage(config.formatMessage("bound-success", Map.of("skill", name + " (" + clampedStars + "★)")));
        return true;
    }

    public boolean unbindSkillFromHeldWeapon(Player player) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType().isAir() || getSkillFromItem(held) == null) {
            player.sendMessage(config.formatMessage("no-bound-skill", Map.of()));
            return false;
        }

        ItemMeta meta = held.getItemMeta();
        if (meta == null) {
            return false;
        }
        meta.getPersistentDataContainer().remove(skillItemKey);
        meta.getPersistentDataContainer().remove(skillStarKey);
        meta.getPersistentDataContainer().remove(skillLoreLinesKey);
        meta.lore(stripSkillLore(meta.lore()));
        held.setItemMeta(meta);
        player.getInventory().setItemInMainHand(held);
        player.playSound(player.getLocation(), Sound.BLOCK_GRINDSTONE_USE, 0.9f, 1.1f);
        player.sendMessage(config.formatMessage("unbound-success", Map.of()));
        return true;
    }

    private List<Component> stripSkillLore(List<Component> existingLore) {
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
            if (text.contains(LORE_MARKER)) {
                skippingLegacy = true;
                skippingCard = false;
                continue;
            }
            if (skippingLegacy && (text.startsWith("Kỹ năng:") || text.startsWith("Cooldown:"))) {
                continue;
            }
            skippingLegacy = false;

            if (text.contains(CARD_MARKER)) {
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
        };

        if (success) {
            double cd = config.getDouble(type, "cooldown", 30.0);
            cooldowns.setCooldown(player.getUniqueId(), type, cd);
            player.sendMessage(config.formatMessage("skill-cast", Map.of("skill", name + " (" + clampedStars + "★)")));
        }
        return success;
    }

    public SkillType getSkillFromItem(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return null;
        }
        String key = item.getItemMeta().getPersistentDataContainer().get(skillItemKey, PersistentDataType.STRING);
        return key == null ? null : SkillType.fromInput(key);
    }

    public int getStarsFromItem(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return 1;
        }
        Integer stars = item.getItemMeta().getPersistentDataContainer().get(skillStarKey, PersistentDataType.INTEGER);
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
