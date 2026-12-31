package dev.daynightguard;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

public class DeathListener implements Listener {

    private final DayNightGuardPlugin plugin;
    private final CycleManager cycleManager;

    public DeathListener(DayNightGuardPlugin plugin, CycleManager cycleManager) {
        this.plugin = plugin;
        this.cycleManager = cycleManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (!cycleManager.isManagedWorld(player.getWorld())) {
            return;
        }

        if (cycleManager.getCurrentPhase() == CycleManager.Phase.NIGHT) {
            if (!cycleManager.isKeepInventoryNow()) {
                // Ban tối: bật rơi đồ khi chết
                event.setKeepInventory(false);
                event.setKeepLevel(false);
                player.sendMessage(ColorUtil.color("&cTrời đang tối! Vật phẩm của bạn đã bị rơi khi chết."));
            }
        } else {
            if (cycleManager.isKeepInventoryNow()) {
                // Ban sáng: tắt rơi đồ khi chết (giữ nguyên toàn bộ túi đồ)
                event.setKeepInventory(true);
                event.getDrops().clear();
                if (cycleManager.isKeepExpWithItems()) {
                    event.setKeepLevel(true);
                    event.setDroppedExp(0);
                }
                player.sendMessage(ColorUtil.color("&eTrời đang sáng (an toàn)! Bạn không bị rơi đồ khi chết."));
            }
        }
    }
}
