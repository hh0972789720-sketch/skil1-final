package dev.forgeitems.gui;

import dev.forgeitems.ForgeItemsPlugin;
import dev.forgeitems.api.MMOItemTemplate;
import dev.forgeitems.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;

import java.util.List;

public class ItemBrowserGUI implements Listener {

    private static final String TITLE_PREFIX = "ForgeItems — Kho vật phẩm";
    private final ForgeItemsPlugin plugin;

    public ItemBrowserGUI(ForgeItemsPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void open(Player player) {
        List<MMOItemTemplate> items = plugin.getItemManager().getAll();
        int size = Math.min(54, Math.max(9, ((items.size() + 8) / 9) * 9));
        Inventory inv = Bukkit.createInventory(null, size, ColorUtil.color("&8" + TITLE_PREFIX));
        for (int i = 0; i < Math.min(items.size(), size); i++) {
            inv.setItem(i, plugin.getItemManager().buildItem(items.get(i), 0, List.of()));
        }
        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        String title = ColorUtil.legacyString("&8" + TITLE_PREFIX);
        if (!event.getView().getTitle().equals(title)) return;
        event.setCancelled(true);
        if (event.getCurrentItem() == null) return;
        if (event.getWhoClicked() instanceof Player p) {
            MMOItemTemplate tpl = plugin.getItemManager().fromItemStack(event.getCurrentItem());
            if (tpl != null) {
                p.getInventory().addItem(plugin.getItemManager().buildItem(tpl, 0, List.of()));
                p.sendMessage(ColorUtil.color("&aĐã nhận " + tpl.getName()));
            }
        }
    }
}
