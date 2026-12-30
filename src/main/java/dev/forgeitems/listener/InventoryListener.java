package dev.forgeitems.listener;

import dev.forgeitems.ForgeItemsPlugin;
import dev.forgeitems.api.ItemType;
import dev.forgeitems.api.MMOItemTemplate;
import dev.forgeitems.util.ColorUtil;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class InventoryListener implements Listener {

    private final ForgeItemsPlugin plugin;

    public InventoryListener(ForgeItemsPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Hỗ trợ kéo thả Ngọc khảm (GEM_STONE) trực tiếp lên trang bị có ô trống!
     */
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        ItemStack cursor = event.getCursor();
        ItemStack target = event.getCurrentItem();
        if (cursor == null || target == null) return;

        MMOItemTemplate gemTpl = plugin.getItemManager().fromItemStack(cursor);
        MMOItemTemplate targetTpl = plugin.getItemManager().fromItemStack(target);
        if (gemTpl == null || targetTpl == null) return;
        if (gemTpl.getType() != ItemType.GEM_STONE) return;
        if (targetTpl.getGemSockets().isEmpty()) return;

        List<String> currentGems = plugin.getItemManager().getSocketedGems(target);
        int freeSlot = -1;
        for (int i = 0; i < targetTpl.getGemSockets().size(); i++) {
            String socketColor = targetTpl.getGemSockets().get(i);
            boolean filled = i < currentGems.size() && currentGems.get(i) != null && !currentGems.get(i).isBlank();
            if (!filled && (socketColor.equalsIgnoreCase("Prismatic")
                    || socketColor.equalsIgnoreCase("Uncolored")
                    || socketColor.equalsIgnoreCase(gemTpl.getGemColor()))) {
                freeSlot = i;
                break;
            }
        }
        if (freeSlot == -1) return;

        event.setCancelled(true);
        double chance = gemTpl.getGemSuccessRate();
        if (ThreadLocalRandom.current().nextDouble(100) <= chance) {
            while (currentGems.size() <= freeSlot) currentGems.add("");
            currentGems.set(freeSlot, gemTpl.getId());
            int lvl = plugin.getItemManager().getUpgradeLevel(target);
            event.setCurrentItem(plugin.getItemManager().buildItem(targetTpl, lvl, currentGems));
            cursor.setAmount(cursor.getAmount() - 1);
            player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 0.9f, 1.4f);
            player.sendMessage(ColorUtil.color("&aKhảm thành công " + gemTpl.getName() + " &avào " + targetTpl.getName() + "&a!"));
        } else {
            cursor.setAmount(cursor.getAmount() - 1);
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1.0f, 0.8f);
            player.sendMessage(ColorUtil.color("&cKhảm ngọc thất bại! Ngọc đã vỡ."));
        }
    }
}
