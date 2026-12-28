package vn.cavoi.ultimateskills.command;

import vn.cavoi.ultimateskills.gui.SkillGuiManager;
import vn.cavoi.ultimateskills.manager.ConfigManager;
import vn.cavoi.ultimateskills.manager.CooldownManager;
import vn.cavoi.ultimateskills.manager.SkillManager;
import vn.cavoi.ultimateskills.model.SkillType;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Lenh chinh: /skill <ten skill> [1-5]
 * - Gan skill (1-5 sao, sao cang cao damage cang manh) vao bat ky vat pham nao dang cam tren tay chinh (tru tay trong).
 * - Chi dung chuot phai voi vat pham da gan skill de kich hoat.
 */
public final class SkillCommand implements CommandExecutor, TabCompleter {
    private final ConfigManager config;
    private final CooldownManager cooldowns;
    private final SkillManager skills;
    private final SkillGuiManager gui;

    public SkillCommand(ConfigManager config, CooldownManager cooldowns, SkillManager skills, SkillGuiManager gui) {
        this.config = config;
        this.cooldowns = cooldowns;
        this.skills = skills;
        this.gui = gui;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("gui")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Chi nguoi choi moi co the mo GUI!");
                return true;
            }
            gui.openMainGui(player);
            return true;
        }

        String sub = args[0].toLowerCase();

        // /skill remove -> go ky nang khoi vat pham dang cam tren tay
        if (sub.equals("remove") || sub.equals("clear") || sub.equals("unbind")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Chi nguoi choi moi co the go skill khoi vat pham!");
                return true;
            }
            skills.unbindSkillFromHeldWeapon(player);
            return true;
        }

        // /skill <ten skill> [1-5] -> gan ky nang vao bat ky vat pham nao dang cam tren tay
        SkillType directSkill = SkillType.fromInput(sub);
        if (directSkill != null) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Chi nguoi choi moi co the dung /skill <ten skill> [1-5] de gan vao vat pham!");
                return true;
            }
            int stars = 1;
            if (args.length >= 2) {
                try {
                    stars = Integer.parseInt(args[1]);
                } catch (NumberFormatException ex) {
                    sender.sendMessage(config.formatRaw("&cCấp sao không hợp lệ! Dùng: &f/skill " + directSkill.getCommandAlias() + " <1-5>"));
                    return true;
                }
                if (stars < 1 || stars > 5) {
                    sender.sendMessage(config.formatRaw("&cCấp sao chỉ từ &e1&c đến &e5&c! Dùng: &f/skill " + directSkill.getCommandAlias() + " <1-5>"));
                    return true;
                }
            }
            skills.bindSkillToHeldWeapon(player, directSkill, stars);
            return true;
        }

        // Cac lenh quan tri
        if (!sender.hasPermission("cavoi.admin")) {
            sender.sendMessage(config.formatRaw("&cSai ten ky nang! Dung: &f/skill <vankiem|thiendao|thuctu|voluong|phucma|tethien|tethien2|thienthach|hoden|bijan|flo> [1-5]"));
            return true;
        }

        switch (sub) {
            case "reload" -> {
                config.reload();
                sender.sendMessage(config.formatMessage("reloaded", Map.of()));
                return true;
            }
            case "resetcd" -> {
                Player target = args.length >= 2 ? Bukkit.getPlayerExact(args[1]) : (sender instanceof Player p ? p : null);
                if (target == null) {
                    sender.sendMessage("Khong tim thay nguoi choi!");
                    return true;
                }
                cooldowns.clearPlayer(target.getUniqueId());
                sender.sendMessage(config.formatMessage("reset-cd", Map.of("player", target.getName())));
                return true;
            }
            case "toggle" -> {
                if (args.length < 2) {
                    sender.sendMessage("Dung: /skill toggle <vankiem|thiendao|thuctu|voluong|phucma|tethien|tethien2|thienthach|hoden|bijan|flo>");
                    return true;
                }
                SkillType type = SkillType.fromInput(args[1]);
                if (type == null) {
                    sender.sendMessage("Ky nang khong hop le!");
                    return true;
                }
                boolean next = !config.isSkillEnabled(type);
                config.setSkillEnabled(type, next);
                sender.sendMessage(config.formatRaw("&aDa " + (next ? "BAT" : "TAT") + " ky nang &f" + config.getSkillName(type)));
                return true;
            }
            default -> {
                sender.sendMessage(config.formatRaw("&eDung: &f/skill <vankiem|thiendao|thuctu|voluong|phucma|tethien|tethien2|thienthach|hoden|bijan|flo> [1-5] &7| remove | gui | reload | toggle | resetcd"));
                return true;
            }
        }
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 1) {
            List<String> suggestions = new ArrayList<>();
            for (SkillType type : SkillType.values()) {
                suggestions.add(type.getCommandAlias());
            }
            suggestions.add("remove");
            suggestions.add("gui");
            if (sender.hasPermission("cavoi.admin")) {
                suggestions.add("reload");
                suggestions.add("toggle");
                suggestions.add("resetcd");
            }
            return suggestions;
        }
        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("toggle")) {
                List<String> list = new ArrayList<>();
                for (SkillType type : SkillType.values()) {
                    list.add(type.getCommandAlias());
                }
                return list;
            }
            if (SkillType.fromInput(args[0]) != null) {
                return List.of("1", "2", "3", "4", "5");
            }
        }
        return List.of();
    }
}
