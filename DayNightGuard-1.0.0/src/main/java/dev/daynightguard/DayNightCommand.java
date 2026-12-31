package dev.daynightguard;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.List;
import java.util.Locale;

public class DayNightCommand implements CommandExecutor, TabCompleter {

    private final DayNightGuardPlugin plugin;
    private final CycleManager cycleManager;

    public DayNightCommand(DayNightGuardPlugin plugin, CycleManager cycleManager) {
        this.plugin = plugin;
        this.cycleManager = cycleManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
            String phaseText = cycleManager.getCurrentPhase() == CycleManager.Phase.NIGHT
                    ? "&cBan tối (Nguy hiểm)"
                    : "&eBan sáng (An toàn)";
            String dropText = cycleManager.isKeepInventoryNow()
                    ? "&aTắt rơi đồ khi chết"
                    : "&cBật rơi đồ khi chết";
            String pausedText = cycleManager.isPaused() ? " &8[ĐANG TẠM DỪNG]" : "";
            sender.sendMessage(ColorUtil.color("&8&m────────────────────"));
            sender.sendMessage(ColorUtil.color("&fPha hiện tại: " + phaseText + pausedText));
            sender.sendMessage(ColorUtil.color("&fThời gian còn lại: &b" + cycleManager.formatTime(cycleManager.getRemainingSeconds())));
            sender.sendMessage(ColorUtil.color("&fLuật hiện tại: " + dropText));
            sender.sendMessage(ColorUtil.color("&fChu kì: &eSáng " + cycleManager.getDayMinutes() + "p &7/ &cTối " + cycleManager.getNightMinutes() + "p"));
            sender.sendMessage(ColorUtil.color("&8&m────────────────────"));
            return true;
        }

        if (!sender.hasPermission("daynight.admin")) {
            sender.sendMessage(ColorUtil.color("&cBạn không có quyền sử dụng lệnh này!"));
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "day" -> {
                cycleManager.setPhase(CycleManager.Phase.DAY, true);
                sender.sendMessage(ColorUtil.color("&eĐã chuyển sang ban sáng &7(tắt rơi đồ khi chết)&e."));
            }
            case "night" -> {
                cycleManager.setPhase(CycleManager.Phase.NIGHT, true);
                sender.sendMessage(ColorUtil.color("&cĐã chuyển sang ban tối &7(bật rơi đồ khi chết)&c."));
            }
            case "pause" -> {
                cycleManager.setPaused(true);
                sender.sendMessage(ColorUtil.color("&eĐã tạm dừng chu kì Sáng/Tối."));
            }
            case "resume" -> {
                cycleManager.setPaused(false);
                sender.sendMessage(ColorUtil.color("&aĐã tiếp tục chu kì Sáng/Tối."));
            }
            case "reload" -> {
                cycleManager.reloadConfigOnly();
                plugin.getSpecialDropManager().reloadConfigOnly();
                sender.sendMessage(ColorUtil.color("&aĐã tải lại cấu hình DayNightGuard!"));
            }
            default -> sender.sendMessage(ColorUtil.color("&cDùng: /" + label + " <status|day|night|pause|resume|reload>"));
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("status", "day", "night", "pause", "resume", "reload");
        }
        return List.of();
    }
}
