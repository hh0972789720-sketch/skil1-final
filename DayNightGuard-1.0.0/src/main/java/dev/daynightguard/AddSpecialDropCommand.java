package dev.daynightguard;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class AddSpecialDropCommand implements CommandExecutor, TabCompleter {

    private final DayNightGuardPlugin plugin;
    private final SpecialDropManager manager;

    public AddSpecialDropCommand(DayNightGuardPlugin plugin, SpecialDropManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("daynight.admin")) {
            sender.sendMessage(ColorUtil.color("&cBạn không có quyền sử dụng lệnh /" + label + "!"));
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ColorUtil.color("&cLệnh này phải dùng trong game và bắt buộc cầm vật phẩm trên tay!"));
            return true;
        }

        // Bắt buộc phải cầm vật phẩm trên tay chính
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand == null || hand.getType().isAir()) {
            player.sendMessage(ColorUtil.color("&cBạn BẮT BUỘC phải cầm vật phẩm trên tay chính khi dùng /" + label + "!"));
            return true;
        }

        if (args.length < 2 || !args[0].equalsIgnoreCase("set")) {
            player.sendMessage(ColorUtil.color("&eDùng: &f/" + label + " set <x> <y> <z> <id> [thời-gian]"));
            player.sendMessage(ColorUtil.color("&7Ví dụ: &f/" + label + " set 111 111 111 kiem_ca_voi 40p"));
            player.sendMessage(ColorUtil.color("&7Hoặc:  &f/" + label + " set 111.111.111 kiem_ca_voi 40"));
            player.sendMessage(ColorUtil.color("&7Thời gian hỗ trợ: &e40 &7(40 phút), &e40p&7, &e30s&7, &e1h"));
            return true;
        }

        double x, y, z;
        String id;
        long intervalSec = manager.getDefaultIntervalSeconds();
        String timeArg = null;
        try {
            if (args.length >= 5) {
                // Dạng: /themvatphamdacbiet set 111 111 111 <id> [thời-gian]
                x = Double.parseDouble(args[1]);
                y = Double.parseDouble(args[2]);
                z = Double.parseDouble(args[3]);
                id = args[4];
                if (args.length >= 6) timeArg = args[5];
            } else if ((args.length == 3 || args.length == 4) && (args[1].contains(".") || args[1].contains(","))) {
                // Dạng: /themvatphamdacbiet set 111.111.111 <id> [thời-gian] hoặc 111,111,111
                String[] parts = args[1].split("[.,]");
                if (parts.length != 3) {
                    player.sendMessage(ColorUtil.color("&cTọa độ không hợp lệ! Dùng: /" + label + " set <x> <y> <z> <id> [thời-gian]"));
                    return true;
                }
                x = Double.parseDouble(parts[0].trim());
                y = Double.parseDouble(parts[1].trim());
                z = Double.parseDouble(parts[2].trim());
                id = args[2];
                if (args.length >= 4) timeArg = args[3];
            } else {
                player.sendMessage(ColorUtil.color("&eDùng: &f/" + label + " set <x> <y> <z> <id> [thời-gian]"));
                return true;
            }
        } catch (NumberFormatException e) {
            player.sendMessage(ColorUtil.color("&cTọa độ phải là số! Ví dụ: /" + label + " set 111 111 111 kiem_ca_voi 40p"));
            return true;
        }

        if (id.isBlank() || !id.matches("[a-zA-Z0-9_-]{1,32}")) {
            player.sendMessage(ColorUtil.color("&cID chỉ được chứa chữ, số, dấu gạch dưới hoặc gạch ngang (tối đa 32 ký tự)!"));
            return true;
        }

        if (timeArg != null) {
            long parsed = manager.parseDurationSeconds(timeArg);
            if (parsed <= 0L) {
                player.sendMessage(ColorUtil.color("&cThời gian không hợp lệ: &f" + timeArg + " &7(vd: 40, 40p, 30s, 1h)"));
                return true;
            }
            intervalSec = parsed;
        }

        String world = player.getWorld().getName();
        manager.setEntry(id, world, x, y, z, intervalSec, hand);
        player.sendMessage(ColorUtil.color("&aĐã thêm vật phẩm đặc biệt ID &e" + id.toLowerCase() + "&a!"));
        player.sendMessage(ColorUtil.color("&7Vật phẩm: &f" + hand.getType().name() + " x" + hand.getAmount()
                + " &7| Tọa độ: &c(" + manager.formatCoord(x) + ", " + manager.formatCoord(y) + ", " + manager.formatCoord(z) + ")"
                + " &7| Chu kì: &e" + manager.formatDuration(intervalSec)
                + " &7| Thế giới: &f" + world));
        player.sendMessage(ColorUtil.color("&7Dùng &e/vatphamdacbiet gui &7để xem hoặc &e/vatphamdacbiet soa " + id.toLowerCase() + " &7để xóa."));
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return List.of("set");
        if (args.length == 2 && sender instanceof Player p) return List.of(String.valueOf(p.getLocation().getBlockX()));
        if (args.length == 3 && sender instanceof Player p) return List.of(String.valueOf(p.getLocation().getBlockY()));
        if (args.length == 4 && sender instanceof Player p) return List.of(String.valueOf(p.getLocation().getBlockZ()));
        if (args.length == 6) return List.of("40p", "20p", "10p", "30s", "1h");
        return List.of();
    }
}
