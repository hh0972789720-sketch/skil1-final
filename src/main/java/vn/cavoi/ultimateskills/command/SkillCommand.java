package vn.cavoi.ultimateskills.command;

import vn.cavoi.ultimateskills.gui.SkillGuiManager;
import vn.cavoi.ultimateskills.manager.ConfigManager;
import vn.cavoi.ultimateskills.manager.CooldownManager;
import vn.cavoi.ultimateskills.manager.SkillManager;
import vn.cavoi.ultimateskills.model.SkillTrigger;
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
 * Lenh chinh: /skill <ten skill> [1-5] [chuotphai|chuottrai|ngoichuotphai|ngoichuottrai]
 * - Gan toi da 4 skill khac nhau len cung 1 vat pham theo 4 kieu kich hoat!
 * - Sao cang cao (1-5), sat thuong cang manh.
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

        // /skill remove [chuotphai|chuottrai|ngoichuotphai|ngoichuottrai]
        if (sub.equals("remove") || sub.equals("clear") || sub.equals("unbind")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Chi nguoi choi moi co the go skill khoi vat pham!");
                return true;
            }
            SkillTrigger targetTrigger = null;
            if (args.length >= 2) {
                targetTrigger = SkillTrigger.fromInput(args[1]);
                if (targetTrigger == null) {
                    sender.sendMessage(config.formatRaw("&cKiểu kích hoạt không hợp lệ! Dùng: &fchuotphai | chuottrai | ngoichuotphai | ngoichuottrai"));
                    return true;
                }
            }
            skills.unbindSkillFromHeldWeapon(player, targetTrigger);
            return true;
        }

        // /skill <ten skill> [1-5] [chuotphai|chuottrai|ngoichuotphai|ngoichuottrai]
        SkillType directSkill = SkillType.fromInput(sub);
        if (directSkill != null) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("Chi nguoi choi moi co the dung /skill <ten skill> [1-5] [kieu] de gan vao vat pham!");
                return true;
            }
            int stars = 1;
            SkillTrigger trigger = SkillTrigger.RIGHT_CLICK;

            if (args.length >= 2) {
                SkillTrigger secondAsTrigger = SkillTrigger.fromInput(args[1]);
                if (secondAsTrigger != null) {
                    trigger = secondAsTrigger;
                } else {
                    try {
                        stars = Integer.parseInt(args[1]);
                    } catch (NumberFormatException ex) {
                        sender.sendMessage(config.formatRaw("&cCấp sao không hợp lệ! Dùng: &f/skill " + directSkill.getCommandAlias() + " <1-5> [chuotphai|chuottrai|ngoichuotphai|ngoichuottrai]"));
                        return true;
                    }
                    if (stars < 1 || stars > 5) {
                        sender.sendMessage(config.formatRaw("&cCấp sao chỉ từ &e1&c đến &e5&c! Dùng: &f/skill " + directSkill.getCommandAlias() + " <1-5> [chuotphai|chuottrai|ngoichuotphai|ngoichuottrai]"));
                        return true;
                    }
                }
            }

            if (args.length >= 3) {
                StringBuilder joinTrigger = new StringBuilder();
                for (int i = 2; i < args.length; i++) {
                    joinTrigger.append(args[i]);
                }
                SkillTrigger parsedTrigger = SkillTrigger.fromInput(joinTrigger.toString());
                if (parsedTrigger == null) {
                    sender.sendMessage(config.formatRaw("&cKiểu kích hoạt không hợp lệ! Chọn: &fchuotphai | chuottrai | ngoichuotphai | ngoichuottrai"));
                    return true;
                }
                trigger = parsedTrigger;
            }

            skills.bindSkillToHeldWeapon(player, directSkill, stars, trigger);
            return true;
        }

        // Cac lenh quan tri
        if (!sender.hasPermission("cavoi.admin")) {
            sender.sendMessage(config.formatRaw("&cSai ten ky nang! Dung: &f/skill <vankiem|thiendao|thuctu|voluong|phucma|tethien|tethien2|thienthach|hoden|bijan|flo|kon> [1-5] [chuotphai|chuottrai|ngoichuotphai|ngoichuottrai]"));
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
                    sender.sendMessage("Dung: /skill toggle <vankiem|thiendao|thuctu|voluong|phucma|tethien|tethien2|thienthach|hoden|bijan|flo|kon>");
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
                sender.sendMessage(config.formatRaw("&eDung: &f/skill <ten> [1-5] [chuotphai|chuottrai|ngoichuotphai|ngoichuottrai] &7| remove [kieu] | gui | reload | toggle | resetcd"));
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
            if (args[0].equalsIgnoreCase("remove") || args[0].equalsIgnoreCase("clear") || args[0].equalsIgnoreCase("unbind")) {
                return List.of("chuotphai", "chuottrai", "ngoichuotphai", "ngoichuottrai");
            }
            if (SkillType.fromInput(args[0]) != null) {
                return List.of("1", "2", "3", "4", "5", "chuotphai", "chuottrai", "ngoichuotphai", "ngoichuottrai");
            }
        }
        if (args.length == 3 && SkillType.fromInput(args[0]) != null) {
            return List.of("chuotphai", "chuottrai", "ngoichuotphai", "ngoichuottrai");
        }
        return List.of();
    }
}
