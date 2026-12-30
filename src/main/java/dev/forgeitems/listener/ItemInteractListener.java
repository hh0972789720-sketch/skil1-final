package dev.forgeitems.listener;

import dev.forgeitems.ForgeItemsPlugin;
import dev.forgeitems.ability.AbilityEntry;
import dev.forgeitems.ability.AbilityTrigger;
import dev.forgeitems.api.ItemType;
import dev.forgeitems.api.MMOItemTemplate;
import dev.forgeitems.util.ColorUtil;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.ItemStack;

public class ItemInteractListener implements Listener {

    private final ForgeItemsPlugin plugin;

    public ItemInteractListener(ForgeItemsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Player p = event.getPlayer();
        ItemStack item = p.getInventory().getItemInMainHand();
        MMOItemTemplate tpl = plugin.getItemManager().fromItemStack(item);
        if (tpl == null) return;

        // Consumable handling
        if (tpl.getType() == ItemType.CONSUMABLE && (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK)) {
            event.setCancelled(true);
            var data = plugin.getPlayerDataManager().get(p);
            String cdKey = "consume_" + tpl.getId();
            if (data.isOnCooldown(cdKey)) {
                p.sendActionBar(ColorUtil.color("&cChờ &f" + String.format("%.1fs", data.getCooldownLeft(cdKey)) + " &cđể dùng lại!"));
                return;
            }
            if (tpl.getRestoreHealth() > 0) {
                var attr = p.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH);
                if (attr != null) p.setHealth(Math.min(attr.getValue(), p.getHealth() + tpl.getRestoreHealth()));
            }
            if (tpl.getRestoreMana() > 0) data.setMana(data.getMana() + tpl.getRestoreMana());
            if (tpl.getRestoreStamina() > 0) data.setStamina(data.getStamina() + tpl.getRestoreStamina());
            if (tpl.getItemCooldown() > 0) data.setCooldown(cdKey, tpl.getItemCooldown());
            item.setAmount(item.getAmount() - 1);
            p.sendActionBar(ColorUtil.color("&aĐã sử dụng " + tpl.getName()));
            return;
        }

        AbilityTrigger trigger;
        if (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK) {
            trigger = p.isSneaking() ? AbilityTrigger.SHIFT_RIGHT_CLICK : AbilityTrigger.RIGHT_CLICK;
        } else if (event.getAction() == Action.LEFT_CLICK_AIR || event.getAction() == Action.LEFT_CLICK_BLOCK) {
            trigger = p.isSneaking() ? AbilityTrigger.SHIFT_LEFT_CLICK : AbilityTrigger.LEFT_CLICK;
        } else {
            return;
        }

        for (AbilityEntry ab : tpl.getAbilities()) {
            if (ab.trigger() == trigger) {
                plugin.getAbilityManager().cast(p, ab, null);
            }
        }
    }

    @EventHandler
    public void onSneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) return;
        Player p = event.getPlayer();
        MMOItemTemplate tpl = plugin.getItemManager().fromItemStack(p.getInventory().getItemInMainHand());
        if (tpl == null) return;
        for (AbilityEntry ab : tpl.getAbilities()) {
            if (ab.trigger() == AbilityTrigger.SNEAK) {
                plugin.getAbilityManager().cast(p, ab, null);
            }
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        MMOItemTemplate tpl = plugin.getItemManager().fromItemStack(event.getItemDrop().getItemStack());
        if (tpl == null) return;
        if (tpl.isSoulbound()) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(ColorUtil.color("&cVật phẩm đã gắn linh hồn không thể vứt bỏ!"));
        }
    }
}
