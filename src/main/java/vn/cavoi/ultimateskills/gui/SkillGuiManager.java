package vn.cavoi.ultimateskills.gui;

import vn.cavoi.ultimateskills.manager.ConfigManager;
import vn.cavoi.ultimateskills.manager.CooldownManager;
import vn.cavoi.ultimateskills.manager.SkillManager;
import vn.cavoi.ultimateskills.model.SkillType;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public final class SkillGuiManager {
    private static final int[] SKILL_SLOTS = {9, 10, 11, 12, 13, 14, 15, 16, 17, 4, 5, 6, 3, 7, 2, 1, 0, 8, 18, 19, 20};

    private final ConfigManager config;
    private final CooldownManager cooldowns;
    private final SkillManager skills;

    public SkillGuiManager(ConfigManager config, CooldownManager cooldowns, SkillManager skills) {
        this.config = config;
        this.cooldowns = cooldowns;
        this.skills = skills;
    }

    public void openMainGui(Player player) {
        SkillGuiHolder holder = new SkillGuiHolder();
        Inventory inv = Bukkit.createInventory(holder, 27, config.formatRaw("&3&l" + config.getGuiTitle()));
        holder.setInventory(inv);

        ItemStack filler = createItem(Material.GRAY_STAINED_GLASS_PANE, "&8 ", List.of());
        for (int i = 0; i < 27; i++) {
            inv.setItem(i, filler);
        }

        SkillType[] values = SkillType.values();
        for (int i = 0; i < Math.min(values.length, SKILL_SLOTS.length); i++) {
            SkillType type = values[i];
            boolean enabled = config.isSkillEnabled(type);
            double cd = config.getDouble(type, "cooldown", 30.0);
            double remaining = cooldowns.getRemainingSeconds(player.getUniqueId(), type);

            List<String> card = config.buildSkillLoreCardRaw(type, 1);
            String titleLine = card.get(0);
            List<String> lore = new ArrayList<>();
            for (int l = 1; l < card.size(); l++) {
                lore.add(card.get(l));
            }
            lore.add("");
            lore.add("&7Trạng thái: " + (enabled ? "&aĐang bật" : "&cĐang tắt") + " &8| &7Hồi chiêu: &f" + cd + "s");
            if (remaining > 0) {
                lore.add("&7Đang hồi: &e" + remaining + "s");
            }
            lore.add("&7Lệnh gắn 1-5★: &b/skill " + type.getCommandAlias() + " <1-5> [kiểu]");
            lore.add("&eClick trái: &fGắn 1★ vào vật phẩm đang cầm");
            if (player.hasPermission("cavoi.admin")) {
                lore.add("&6Shift + Click: &fBật / Tắt kỹ năng");
            }

            inv.setItem(SKILL_SLOTS[i], createItem(type.getDefaultIcon(), titleLine, lore));
        }

        inv.setItem(22, createItem(Material.BARRIER, "&cĐóng menu", List.of("&7Click để đóng GUI")));
        player.openInventory(inv);
    }

    public void handleClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof SkillGuiHolder)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        int slot = event.getRawSlot();
        if (slot == 22) {
            player.closeInventory();
            return;
        }

        SkillType[] values = SkillType.values();
        for (int i = 0; i < SKILL_SLOTS.length; i++) {
            if (SKILL_SLOTS[i] != slot) continue;
            SkillType type = values[i];

            if (event.isShiftClick() && player.hasPermission("cavoi.admin")) {
                boolean next = !config.isSkillEnabled(type);
                config.setSkillEnabled(type, next);
                openMainGui(player);
            } else {
                // Chi gan vao vat pham dang cam tren tay, khong tu dong cast trong GUI
                player.closeInventory();
                skills.bindSkillToHeldWeapon(player, type, 1);
            }
            return;
        }
    }

    private ItemStack createItem(Material material, String name, List<String> loreLines) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(config.formatCardLine(name));
            List<Component> lore = new ArrayList<>();
            for (String line : loreLines) {
                lore.add(config.formatCardLine(line));
            }
            meta.lore(lore);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            item.setItemMeta(meta);
        }
        return item;
    }

    public static final class SkillGuiHolder implements InventoryHolder {
        private Inventory inventory;

        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }
}
