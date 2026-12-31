package dev.daynightguard;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class SpecialDropGUI implements Listener {

    private final DayNightGuardPlugin plugin;
    private final SpecialDropManager manager;

    public SpecialDropGUI(DayNightGuardPlugin plugin, SpecialDropManager manager) {
        this.plugin = plugin;
        this.manager = manager;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void open(Player player) {
        Map<Integer, String> slotToId = new HashMap<>();
        Holder holder = new Holder(slotToId);
        Inventory inv = Bukkit.createInventory(holder, 54,
                ColorUtil.color("&8✦ &6Vật Phẩm Đặc Biệt &8(" + manager.getAllEntries().size() + ")"));

        int slot = 0;
        for (SpecialDropManager.SpecialDropEntry entry : manager.getAllEntries()) {
            if (slot >= 45) break;
            ItemStack icon = entry.item().clone();
            ItemMeta meta = icon.getItemMeta();
            if (meta != null) {
                List<Component> lore = meta.lore() != null ? new ArrayList<>(meta.lore()) : new ArrayList<>();
                lore.add(ColorUtil.color("&8&m────────────────"));
                lore.add(ColorUtil.color("&7ID: &e" + entry.id()));
                lore.add(ColorUtil.color("&7Thế giới: &f" + entry.world()));
                lore.add(ColorUtil.color("&7Tọa độ rơi: &c" + manager.formatCoord(entry.x())
                        + ", " + manager.formatCoord(entry.y())
                        + ", " + manager.formatCoord(entry.z())));
                lore.add(ColorUtil.color("&7Chu kì: &fMỗi " + manager.formatDuration(entry.intervalSeconds())));
                lore.add(ColorUtil.color("&7Còn lại: &e" + manager.formatTime(manager.getRemainingSeconds(entry.id()))));
                lore.add(ColorUtil.color("&8&m────────────────"));
                lore.add(ColorUtil.color("&aChuột trái: &7Dịch chuyển tới tọa độ"));
                lore.add(ColorUtil.color("&eChuột phải: &7Thả rơi ngay lập tức"));
                lore.add(ColorUtil.color("&cShift + Chuột phải: &7Xóa vật phẩm này"));
                meta.lore(lore);
                icon.setItemMeta(meta);
            }
            inv.setItem(slot, icon);
            slotToId.put(slot, entry.id());
            slot++;
        }

        // Thanh điều khiển phía dưới
        ItemStack glass = simpleIcon(Material.GRAY_STAINED_GLASS_PANE, "&8 ");
        for (int s = 45; s < 54; s++) inv.setItem(s, glass);

        inv.setItem(48, simpleIcon(Material.CLOCK, "&eĐợt rơi gần nhất: &f" + manager.formatTime(manager.getRemainingSeconds())));
        inv.setItem(49, simpleIcon(Material.BARRIER, "&c&lĐóng menu"));
        inv.setItem(50, simpleIcon(Material.PAPER, "&bHướng dẫn: &7/themvatphamdacbiet set <x> <y> <z> <id> [thoi-gian]"));

        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof Holder holder)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;

        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) return;
        if (slot == 49) {
            player.closeInventory();
            return;
        }

        String id = holder.slotToId.get(slot);
        if (id == null) return;
        SpecialDropManager.SpecialDropEntry entry = manager.getEntry(id);
        if (entry == null) {
            open(player);
            return;
        }

        if (event.getClick() == ClickType.SHIFT_RIGHT) {
            manager.removeEntry(id);
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.8f, 1.0f);
            player.sendMessage(ColorUtil.color("&aĐã xóa vật phẩm đặc biệt ID: &e" + id));
            open(player);
        } else if (event.getClick() == ClickType.RIGHT) {
            if (manager.spawnById(id)) {
                player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.9f, 1.2f);
                player.sendMessage(ColorUtil.color("&aĐã thả rơi vật phẩm ID &e" + id + " &angay lập tức!"));
            } else {
                player.sendMessage(ColorUtil.color("&cKhông thể thả vật phẩm! Hãy kiểm tra thế giới được lưu trong ID &e" + id + "&c có đang hoạt động không."));
            }
        } else if (event.getClick() == ClickType.LEFT) {
            World world = Bukkit.getWorld(entry.world());
            if (world != null) {
                player.teleport(new Location(world, Math.floor(entry.x()) + 0.5, entry.y(), Math.floor(entry.z()) + 0.5));
                player.sendMessage(ColorUtil.color("&eĐã dịch chuyển tới điểm rơi &c" + id));
                player.closeInventory();
            } else {
                player.sendMessage(ColorUtil.color("&cKhông tìm thấy thế giới " + entry.world()));
            }
        }
    }

    private ItemStack simpleIcon(Material mat, String name) {
        ItemStack s = new ItemStack(mat);
        ItemMeta m = s.getItemMeta();
        if (m != null) {
            m.displayName(ColorUtil.color(name));
            s.setItemMeta(m);
        }
        return s;
    }

    private static final class Holder implements InventoryHolder {
        final Map<Integer, String> slotToId;
        Holder(Map<Integer, String> slotToId) { this.slotToId = slotToId; }
        @Override
        public Inventory getInventory() { return null; }
    }
}
