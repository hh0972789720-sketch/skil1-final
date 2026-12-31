package dev.daynightguard;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;

public class SpecialDropCommand implements CommandExecutor, TabCompleter {

    private final DayNightGuardPlugin plugin;
    private final SpecialDropManager manager;
    private final SpecialDropGUI gui;

    public SpecialDropCommand(DayNightGuardPlugin plugin, SpecialDropManager manager, SpecialDropGUI gui) {
        this.plugin = plugin;
        this.manager = manager;
        this.gui = gui;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("daynight.admin")) {
            sender.sendMessage(ColorUtil.color("&cBạn không có quyền sử dụng lệnh /" + label + "!"));
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("gui")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ColorUtil.color("&cLệnh /" + label + " gui chỉ dùng được trong game!"));
                return true;
            }
            gui.open(player);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "soa", "xoa", "delete", "remove" -> {
                if (args.length < 2) {
                    sender.sendMessage(ColorUtil.color("&cDùng: /" + label + " soa <id>"));
                    return true;
                }
                boolean removed = manager.removeEntry(args[1]);
                if (removed) {
                    sender.sendMessage(ColorUtil.color("&aĐã xóa vật phẩm đặc biệt ID: &e" + args[1].toLowerCase()));
                } else {
                    sender.sendMessage(ColorUtil.color("&cKhông tìm thấy vật phẩm đặc biệt có ID: &f" + args[1]));
                }
            }
            case "list" -> {
                var items = manager.getAllEntries();
                sender.sendMessage(ColorUtil.color("&6Danh sách vật phẩm đặc biệt (" + items.size() + "):"));
                if (items.isEmpty()) {
                    sender.sendMessage(ColorUtil.color(" &7Trống. Cầm đồ và dùng &e/themvatphamdacbiet set <x> <y> <z> <id>&7."));
                    return true;
                }
                for (var entry : items) {
                    sender.sendMessage(ColorUtil.color(" &8• &e" + entry.id()
                            + " &f" + entry.item().getType().name() + " x" + entry.item().getAmount()
                            + " &7@ &c(" + manager.formatCoord(entry.x())
                            + ", " + manager.formatCoord(entry.y())
                            + ", " + manager.formatCoord(entry.z()) + ")"
                            + " &7| Mỗi &b" + manager.formatDuration(entry.intervalSeconds())
                            + " &7(còn &e" + manager.formatTime(manager.getRemainingSeconds(entry.id())) + "&7)"));
                }
            }
            case "clear" -> {
                manager.clearAll();
                sender.sendMessage(ColorUtil.color("&eĐã xóa toàn bộ danh sách vật phẩm đặc biệt."));
            }
            case "spawn" -> {
                if (args.length >= 2) {
                    boolean ok = manager.spawnById(args[1]);
                    sender.sendMessage(ColorUtil.color(ok
                            ? "&aĐã thả rơi vật phẩm ID &e" + args[1] + "&a!"
                            : "&cKhông tìm thấy ID: &f" + args[1]));
                } else {
                    int count = manager.spawnScheduledDrops();
                    sender.sendMessage(ColorUtil.color(count > 0
                            ? "&aĐã thả rơi &e" + count + " &avật phẩm đặc biệt!"
                            : "&cDanh sách trống! Hãy dùng &e/themvatphamdacbiet set <x> <y> <z> <id> [thời-gian]&c trước."));
                }
            }
            case "time" -> {
                var items = manager.getAllEntries();
                if (items.isEmpty()) {
                    sender.sendMessage(ColorUtil.color("&eChưa có vật phẩm đặc biệt nào được đặt."));
                    return true;
                }
                sender.sendMessage(ColorUtil.color("&eThời gian xuất hiện tiếp theo:"));
                for (var entry : items) {
                    sender.sendMessage(ColorUtil.color(" &8• &e" + entry.id() + "&7: còn &f"
                            + manager.formatTime(manager.getRemainingSeconds(entry.id()))
                            + " &7/ mỗi &b" + manager.formatDuration(entry.intervalSeconds())));
                }
            }
            default -> {
                sender.sendMessage(ColorUtil.color("&6Hướng dẫn lệnh vật phẩm đặc biệt:"));
                sender.sendMessage(ColorUtil.color(" &e/themvatphamdacbiet set <x> <y> <z> <id> [thời-gian] &7(bắt buộc cầm vật phẩm)"));
                sender.sendMessage(ColorUtil.color(" &e/" + label + " gui &7— Mở GUI xem toàn bộ vật phẩm"));
                sender.sendMessage(ColorUtil.color(" &e/" + label + " soa <id> &7— Xóa vật phẩm theo ID"));
                sender.sendMessage(ColorUtil.color(" &e/" + label + " spawn [id] &7— Thả rơi ngay lập tức"));
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("gui", "soa", "xoa", "list", "spawn", "time", "clear");
        }
        if (args.length == 2 && List.of("soa", "xoa", "delete", "remove", "spawn").contains(args[0].toLowerCase(Locale.ROOT))) {
            return manager.getIds();
        }
        return List.of();
    }
}
