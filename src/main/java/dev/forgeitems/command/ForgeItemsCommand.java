package dev.forgeitems.command;

import dev.forgeitems.ForgeItemsPlugin;
import dev.forgeitems.api.ItemStat;
import dev.forgeitems.api.ItemType;
import dev.forgeitems.api.MMOItemTemplate;
import dev.forgeitems.gui.CraftingStationGUI;
import dev.forgeitems.gui.ItemBrowserGUI;
import dev.forgeitems.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;

public class ForgeItemsCommand implements CommandExecutor, TabCompleter {

    private final ForgeItemsPlugin plugin;
    private final ItemBrowserGUI browserGUI;
    private final CraftingStationGUI stationGUI;

    public ForgeItemsCommand(ForgeItemsPlugin plugin) {
        this.plugin = plugin;
        this.browserGUI = new ItemBrowserGUI(plugin);
        this.stationGUI = new CraftingStationGUI(plugin);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(ColorUtil.color("&6ForgeItems &7— /" + label + " <browse|give|stations|upgrade|list|debug|reload>"));
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "browse" -> {
                if (!(sender instanceof Player p)) return true;
                browserGUI.open(p);
                return true;
            }
            case "reload" -> {
                if (!sender.hasPermission("forgeitems.admin")) {
                    sender.sendMessage(ColorUtil.color("&cBạn không có quyền!"));
                    return true;
                }
                plugin.reloadAll();
                sender.sendMessage(ColorUtil.color("&aĐã tải lại " + plugin.getItemManager().getTotalItemCount() + " vật phẩm!"));
                return true;
            }
            case "list" -> {
                sender.sendMessage(ColorUtil.color("&6Danh sách vật phẩm (" + plugin.getItemManager().getTotalItemCount() + "):"));
                for (MMOItemTemplate tpl : plugin.getItemManager().getAll()) {
                    sender.sendMessage(ColorUtil.color(" &8• &e" + tpl.getType() + " &f" + tpl.getId() + " &8- " + tpl.getName()));
                }
                return true;
            }
            case "give" -> {
                if (!sender.hasPermission("forgeitems.give")) return true;
                if (args.length < 3) {
                    sender.sendMessage(ColorUtil.color("&cDùng: /" + label + " give <type> <id> [player] [amount]"));
                    return true;
                }
                ItemType type = ItemType.fromString(args[1]);
                MMOItemTemplate tpl = plugin.getItemManager().get(type, args[2]);
                if (tpl == null) {
                    sender.sendMessage(ColorUtil.color("&cKhông tìm thấy vật phẩm " + args[1] + ":" + args[2]));
                    return true;
                }
                Player target = args.length >= 4 ? Bukkit.getPlayer(args[3]) : (sender instanceof Player p ? p : null);
                int amount = args.length >= 5 ? parseInt(args[4], 1) : 1;
                if (target == null) {
                    sender.sendMessage(ColorUtil.color("&cKhông tìm thấy người chơi!"));
                    return true;
                }
                ItemStack stack = plugin.getItemManager().buildItem(tpl, 0, List.of());
                stack.setAmount(Math.max(1, amount));
                target.getInventory().addItem(stack);
                sender.sendMessage(ColorUtil.color("&aĐã trao " + amount + "x " + tpl.getName() + " &acho " + target.getName()));
                return true;
            }
            case "upgrade" -> {
                if (!(sender instanceof Player p)) return true;
                ItemStack hand = p.getInventory().getItemInMainHand();
                MMOItemTemplate tpl = plugin.getItemManager().fromItemStack(hand);
                if (tpl == null) {
                    p.sendMessage(ColorUtil.color("&cHãy cầm vật phẩm ForgeItems trên tay!"));
                    return true;
                }
                int nextLvl = args.length >= 2 ? parseInt(args[1], 1) : plugin.getItemManager().getUpgradeLevel(hand) + 1;
                List<String> gems = plugin.getItemManager().getSocketedGems(hand);
                p.getInventory().setItemInMainHand(plugin.getItemManager().buildItem(tpl, nextLvl, gems));
                p.sendMessage(ColorUtil.color("&aĐã nâng cấp " + tpl.getName() + " &alên &e+" + nextLvl + "&a!"));
                return true;
            }
            case "stations" -> {
                if (args.length >= 2 && args[1].equalsIgnoreCase("list")) {
                    sender.sendMessage(ColorUtil.color("&6Danh sách trạm chế tạo (" + plugin.getStationManager().getAll().size() + "):"));
                    for (var st : plugin.getStationManager().getAll()) {
                        sender.sendMessage(ColorUtil.color(" &8• &e" + st.id() + " &8(" + st.stationType() + ") &7- " + st.npcName()));
                    }
                    return true;
                }
                if (args.length < 3 || !args[1].equalsIgnoreCase("open")) {
                    sender.sendMessage(ColorUtil.color("&cDùng: /" + label + " stations <list | open <id> [player]>"));
                    return true;
                }
                var st = plugin.getStationManager().get(args[2]);
                if (st == null) {
                    sender.sendMessage(ColorUtil.color("&cKhông tìm thấy trạm chế tạo: " + args[2]));
                    return true;
                }
                Player target = args.length >= 4 ? Bukkit.getPlayer(args[3]) : (sender instanceof Player pl ? pl : null);
                if (target == null) {
                    sender.sendMessage(ColorUtil.color("&cKhông tìm thấy người chơi!"));
                    return true;
                }
                stationGUI.open(target, st);
                return true;
            }
            case "debug" -> {
                if (!(sender instanceof Player p)) return true;
                var data = plugin.getPlayerDataManager().get(p);
                p.sendMessage(ColorUtil.color("&6Chỉ số RPG hiện tại của bạn:"));
                for (var e : data.getAllStats().entrySet()) {
                    if (Math.abs(e.getValue()) > 0.001) {
                        p.sendMessage(ColorUtil.color(" &7" + e.getKey().name() + ": &f" + e.getValue()));
                    }
                }
                return true;
            }
            default -> {
                sender.sendMessage(ColorUtil.color("&cLệnh con không hợp lệ!"));
                return true;
            }
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            return List.of("browse", "give", "stations", "upgrade", "list", "debug", "reload");
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            return Arrays.stream(ItemType.values()).map(Enum::name).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            ItemType t = ItemType.fromString(args[1]);
            return plugin.getItemManager().getByType(t).stream().map(MMOItemTemplate::getId).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("stations")) {
            return plugin.getStationManager().getAll().stream().map(s -> s.id()).toList();
        }
        return List.of();
    }

    private int parseInt(String s, int fallback) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return fallback; }
    }
}
