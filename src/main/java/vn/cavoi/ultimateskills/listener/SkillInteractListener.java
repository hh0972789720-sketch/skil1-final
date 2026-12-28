package vn.cavoi.ultimateskills.listener;

import vn.cavoi.ultimateskills.gui.SkillGuiManager;
import vn.cavoi.ultimateskills.manager.ConfigManager;
import vn.cavoi.ultimateskills.manager.ProtectionManager;
import vn.cavoi.ultimateskills.manager.SkillManager;
import vn.cavoi.ultimateskills.model.SkillType;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

/**
 * 1. Chi kich hoat ky nang bang chuot phai (ca khong khi lan block) voi vat pham da gan qua /skill.
 *    Dung EventPriority.HIGH + ignoreCancelled = false de Dam bao Vo Luong Khong Su luon ban duoc.
 * 2. Ngan chan moi hanh vi pha block / dat block / no / piston / bucket ben trong khu vuc skill dang kich hoat.
 */
public final class SkillInteractListener implements Listener {
    private final ConfigManager config;
    private final ProtectionManager protection;
    private final SkillManager skills;
    private final SkillGuiManager gui;

    public SkillInteractListener(ConfigManager config, ProtectionManager protection, SkillManager skills, SkillGuiManager gui) {
        this.config = config;
        this.protection = protection;
        this.skills = skills;
        this.gui = gui;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = false)
    public void onRightClick(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack handItem = player.getInventory().getItemInMainHand();
        if (handItem.getType().isAir()) {
            return;
        }

        SkillType boundSkill = skills.getSkillFromItem(handItem);
        if (boundSkill == null) {
            return;
        }
        int boundStars = skills.getStarsFromItem(handItem);

        event.setCancelled(true);
        skills.tryCastBoundSkill(player, boundSkill, boundStars);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (protection.isProtectedByActiveSkill(event.getBlock().getLocation())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(config.formatMessage("cannot-break-active", Map.of()));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (protection.isProtectedByActiveSkill(event.getBlock().getLocation())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(config.formatMessage("cannot-break-active", Map.of()));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(block -> protection.isProtectedByActiveSkill(block.getLocation()));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        event.blockList().removeIf(block -> protection.isProtectedByActiveSkill(block.getLocation()));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        for (Block block : event.getBlocks()) {
            if (protection.isProtectedByActiveSkill(block.getLocation())) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        for (Block block : event.getBlocks()) {
            if (protection.isProtectedByActiveSkill(block.getLocation())) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        if (protection.isProtectedByActiveSkill(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        if (protection.isProtectedByActiveSkill(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onGuiClick(InventoryClickEvent event) {
        gui.handleClick(event);
    }
}
