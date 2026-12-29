package vn.cavoi.ultimateskills.gui;

import vn.cavoi.ultimateskills.manager.ConfigManager;
import vn.cavoi.ultimateskills.model.SkinItemType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class SkinGuiManager {
    private static final String SKIN_LORE_PREFIX = "✦ Ngoại hình:";
    private static final String SKIN_NAMESPACE = "cavoi";
    private static final int[] SKIN_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    private final ConfigManager config;
    private final NamespacedKey skinIdKey;

    public SkinGuiManager(JavaPlugin plugin, ConfigManager config) {
        this.config = config;
        this.skinIdKey = new NamespacedKey(plugin, "cavoi_skin_id");
    }

    public int getTotalPages() {
        return Math.max(1, (SkinItemType.values().length + SKIN_SLOTS.length - 1) / SKIN_SLOTS.length);
    }

    private boolean requireHeldItem(Player player) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType().isAir()) {
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 0.8f, 1.0f);
            player.sendMessage(config.formatRaw("&cBạn phải cầm một vật phẩm trên tay chính trước rồi mới gắn được skin!"));
            return false;
        }
        return true;
    }

    public void openGui(Player player, int requestedPage) {
        if (!requireHeldItem(player)) {
            return;
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        String heldLabel = held.getType().name().toLowerCase().replace('_', ' ');

        SkinItemType[] all = SkinItemType.values();
        int totalPages = getTotalPages();
        int page = Math.min(Math.max(1, requestedPage), totalPages);
        int start = (page - 1) * SKIN_SLOTS.length;

        SkinGuiHolder holder = new SkinGuiHolder(page);
        Inventory inv = Bukkit.createInventory(
                holder,
                54,
                config.formatRaw("&#2DD4BF&lKho Skin 3D &8(&eTrang " + page + "&7/&e" + totalPages + "&8)")
        );
        holder.setInventory(inv);

        ItemStack border = createSimpleItem(Material.GRAY_STAINED_GLASS_PANE, "&8 ", List.of());
        for (int i = 0; i < 54; i++) {
            inv.setItem(i, border);
        }

        // Xác định skin hiện tại của vật phẩm trên tay để đánh dấu
        String currentSkinKey = getHeldSkinKey(player);

        for (int i = 0; i < SKIN_SLOTS.length; i++) {
            int idx = start + i;
            if (idx >= all.length) {
                inv.setItem(SKIN_SLOTS[i], null);
                continue;
            }
            SkinItemType skin = all[idx];
            boolean isEquipped = skin.getCommandKey().equals(currentSkinKey);
            inv.setItem(SKIN_SLOTS[i], createSkinIcon(skin, isEquipped));
        }

        if (page > 1) {
            inv.setItem(45, createSimpleItem(
                    Material.ARROW,
                    "&e← Trang trước",
                    List.of("&7Chuyển về trang &f" + (page - 1) + "&7/" + totalPages)
            ));
        }
        inv.setItem(48, createSimpleItem(
                Material.GRINDSTONE,
                "&c&lGỡ skin hiện tại",
                List.of(
                        "&7Trả vật phẩm đang cầm về ngoại hình gốc.",
                        "&a✓ Giữ nguyên toàn bộ skill đã gắn",
                        "",
                        "&eClick: &fGỡ skin ngay"
                )
        ));
        inv.setItem(49, createSimpleItem(
                Material.BARRIER,
                "&cĐóng menu",
                List.of("&7Click để đóng GUI Skin")
        ));
        inv.setItem(50, createSimpleItem(
                Material.BOOK,
                "&#FACC15&lThông tin Kho Skin",
                List.of(
                        "&7Đang cầm: &f" + heldLabel,
                        "&7Tổng số mẫu: &f" + all.length + " skin 3D",
                        "&7Trang hiện tại: &e" + page + "&7/&e" + totalPages,
                        "&7Tìm nhanh: &b/skin search <từ khóa>",
                        "&7Bấm chọn skin để gắn lên vật phẩm trên tay"
                )
        ));
        if (page < totalPages) {
            inv.setItem(53, createSimpleItem(
                    Material.ARROW,
                    "&aTrang sau →",
                    List.of("&7Chuyển sang trang &f" + (page + 1) + "&7/" + totalPages)
            ));
        }

        player.openInventory(inv);
    }

    public void handleClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof SkinGuiHolder holder)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        int slot = event.getRawSlot();
        int page = holder.getPage();
        int totalPages = getTotalPages();

        if (slot == 49) {
            player.closeInventory();
            return;
        }
        if (slot == 45 && page > 1) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.1f);
            openGui(player, page - 1);
            return;
        }
        if (slot == 53 && page < totalPages) {
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.7f, 1.1f);
            openGui(player, page + 1);
            return;
        }
        if (slot == 48) {
            player.closeInventory();
            removeSkinFromHeldItem(player);
            return;
        }

        SkinItemType[] all = SkinItemType.values();
        int start = (page - 1) * SKIN_SLOTS.length;
        for (int i = 0; i < SKIN_SLOTS.length; i++) {
            if (SKIN_SLOTS[i] != slot) continue;
            int idx = start + i;
            if (idx >= all.length) return;
            SkinItemType skin = all[idx];
            player.closeInventory();
            applySkinToHeldItem(player, skin);
            return;
        }
    }

    public void applySkinToHeldItem(Player player, SkinItemType skin) {
        if (!requireHeldItem(player)) {
            return;
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        ItemMeta meta = held.getItemMeta();
        if (meta == null) {
            player.sendMessage(config.formatRaw("&cKhông thể áp dụng skin cho vật phẩm này!"));
            return;
        }

        meta.getPersistentDataContainer().set(skinIdKey, PersistentDataType.STRING, skin.getCommandKey());
        meta.setItemModel(new NamespacedKey(SKIN_NAMESPACE, skin.getModelKey()));

        // Chèn dòng Ngoại hình lên đầu lore, giữ nguyên toàn bộ thẻ /skill & lore gốc
        List<Component> updatedLore = stripSkinLore(meta.lore());
        updatedLore.add(0, config.formatCardLine(skin.getAccentColor() + SKIN_LORE_PREFIX + " &f" + skin.getDisplayName()));
        meta.lore(updatedLore);

        held.setItemMeta(meta);
        player.getInventory().setItemInMainHand(held);
        player.playSound(player.getLocation(), Sound.BLOCK_SMITHING_TABLE_USE, 0.9f, 1.15f);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.55f, 1.55f);
        player.sendMessage(config.formatRaw("&a✓ Đã đổi ngoại hình vật phẩm thành "
                + skin.getAccentColor() + skin.getDisplayName() + "&a! &7(Giữ nguyên mọi skill đã gắn)"));
    }

    public void removeSkinFromHeldItem(Player player) {
        if (!requireHeldItem(player)) {
            return;
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        ItemMeta meta = held.getItemMeta();
        if (meta == null) {
            return;
        }

        boolean hadSkin = meta.getPersistentDataContainer().has(skinIdKey, PersistentDataType.STRING)
                || meta.hasItemModel();
        meta.getPersistentDataContainer().remove(skinIdKey);
        meta.setItemModel(null);

        List<Component> cleanedLore = stripSkinLore(meta.lore());
        meta.lore(cleanedLore.isEmpty() ? null : cleanedLore);

        held.setItemMeta(meta);
        player.getInventory().setItemInMainHand(held);

        if (hadSkin) {
            player.playSound(player.getLocation(), Sound.BLOCK_GRINDSTONE_USE, 0.9f, 1.15f);
            player.sendMessage(config.formatRaw("&a✓ Đã gỡ skin, trả về ngoại hình vật phẩm gốc! &7(Giữ nguyên mọi skill đã gắn)"));
        } else {
            player.sendMessage(config.formatRaw("&7Vật phẩm này hiện chưa gắn skin nào."));
        }
    }

    @Nullable
    private String getHeldSkinKey(Player player) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType().isAir()) return null;
        ItemMeta meta = held.getItemMeta();
        if (meta == null) return null;
        return meta.getPersistentDataContainer().get(skinIdKey, PersistentDataType.STRING);
    }

    private List<Component> stripSkinLore(@Nullable List<Component> existingLore) {
        List<Component> clean = new ArrayList<>();
        if (existingLore == null) {
            return clean;
        }
        PlainTextComponentSerializer plain = PlainTextComponentSerializer.plainText();
        for (Component line : existingLore) {
            String text = plain.serialize(line).trim();
            if (text.startsWith(SKIN_LORE_PREFIX)) {
                continue;
            }
            clean.add(line);
        }
        return clean;
    }

    private ItemStack createSkinIcon(SkinItemType skin, boolean isEquipped) {
        ItemStack item = new ItemStack(Material.DIAMOND_SWORD);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setItemModel(new NamespacedKey(SKIN_NAMESPACE, skin.getModelKey()));
            meta.displayName(config.formatCardLine(
                    skin.getAccentColor() + "&l" + skin.getDisplayName()
                            + (isEquipped ? " &a✔" : "")
            ));
            List<Component> lore = new ArrayList<>();
            lore.add(config.formatCardLine("&8▸ &7Lệnh nhanh: &b/skin " + skin.getCommandKey()));
            lore.add(config.formatCardLine("&8▸ &7Mã model: &f" + skin.getModelKey()));
            lore.add(config.formatCardLine(""));
            if (isEquipped) {
                lore.add(config.formatCardLine("&a✓ Đang gắn trên vật phẩm trên tay"));
            }
            lore.add(config.formatCardLine("&eClick trái: &fĐổi skin vật phẩm đang cầm"));
            meta.lore(lore);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createSimpleItem(Material material, String name, List<String> loreLines) {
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

    public static final class SkinGuiHolder implements InventoryHolder {
        private final int page;
        private Inventory inventory;

        public SkinGuiHolder(int page) {
            this.page = page;
        }

        public int getPage() {
            return page;
        }

        public void setInventory(Inventory inventory) {
            this.inventory = inventory;
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }
}
