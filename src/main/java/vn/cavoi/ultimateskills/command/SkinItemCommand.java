package vn.cavoi.ultimateskills.command;

import vn.cavoi.ultimateskills.gui.SkinGuiManager;
import vn.cavoi.ultimateskills.manager.ConfigManager;
import vn.cavoi.ultimateskills.model.SkinItemType;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class SkinItemCommand implements CommandExecutor, TabCompleter {
    private final ConfigManager config;
    private final SkinGuiManager skinGui;

    public SkinItemCommand(ConfigManager config, SkinGuiManager skinGui) {
        this.config = config;
        this.skinGui = skinGui;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(config.formatRaw("&cLệnh /skin chỉ dùng được trong game!"));
            return true;
        }
        if (!player.hasPermission("cavoi.skinitem")) {
            player.sendMessage(config.formatRaw("&cBạn không có quyền dùng lệnh &f/skin&c!"));
            return true;
        }

        if (args.length == 0
                || args[0].equalsIgnoreCase("gui")
                || args[0].equalsIgnoreCase("menu")) {
            int page = 1;
            if (args.length >= 2) {
                try {
                    page = Math.max(1, Integer.parseInt(args[1]));
                } catch (NumberFormatException ignored) {
                    page = 1;
                }
            }
            skinGui.openGui(player, page);
            return true;
        }

        if (args[0].equalsIgnoreCase("list") || args[0].equalsIgnoreCase("ds")) {
            int page = 1;
            if (args.length >= 2) {
                try {
                    page = Math.max(1, Integer.parseInt(args[1]));
                } catch (NumberFormatException ignored) {
                    page = 1;
                }
            }
            sendSkinList(player, page);
            return true;
        }

        if (args[0].equalsIgnoreCase("search") || args[0].equalsIgnoreCase("tim") || args[0].equalsIgnoreCase("find")) {
            if (args.length < 2) {
                player.sendMessage(config.formatRaw("&eDùng: &f/skin search <từ khóa> &7(VD: /skin search scythe)"));
                return true;
            }
            String query = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
            sendSkinSearch(player, query);
            return true;
        }

        if (args[0].equalsIgnoreCase("remove") || args[0].equalsIgnoreCase("clear")
                || args[0].equalsIgnoreCase("reset") || args[0].equalsIgnoreCase("go")) {
            skinGui.removeSkinFromHeldItem(player);
            return true;
        }

        String joined = String.join(" ", args);
        SkinItemType skin = SkinItemType.fromInput(joined);
        if (skin == null) {
            player.sendMessage(config.formatRaw("&cKhông tìm thấy skin &f" + joined
                    + "&c! Dùng &e/skin gui&c, &e/skin list &choặc &e/skin search <từ khóa>&c."));
            return true;
        }

        skinGui.applySkinToHeldItem(player, skin);
        return true;
    }

    private void sendSkinList(Player player, int requestedPage) {
        SkinItemType[] all = SkinItemType.values();
        int perPage = 12;
        int totalPages = Math.max(1, (all.length + perPage - 1) / perPage);
        int page = Math.min(Math.max(1, requestedPage), totalPages);
        int start = (page - 1) * perPage;
        int end = Math.min(all.length, start + perPage);

        player.sendMessage(config.formatRaw("&8&m----------------------------------------"));
        player.sendMessage(config.formatRaw("&#2DD4BF&lDanh sách Skin &8(&f" + all.length + " mẫu &8· Trang &e" + page + "&7/&e" + totalPages + "&8)"));
        for (int i = start; i < end; i++) {
            SkinItemType skin = all[i];
            player.sendMessage(config.formatRaw("&8▸ &e/skin " + skin.getCommandKey()
                    + " &8— " + skin.getAccentColor() + skin.getDisplayName()));
        }
        player.sendMessage(config.formatRaw("&7Mở GUI: &f/skin gui &8| &7Trang tiếp: &f/skin list " + (page < totalPages ? page + 1 : 1)
                + " &8| &7Tìm: &f/skin search <tên>"));
        player.sendMessage(config.formatRaw("&8&m----------------------------------------"));
    }

    private void sendSkinSearch(Player player, String rawQuery) {
        String q = rawQuery.trim().toLowerCase(Locale.ROOT);
        List<SkinItemType> hits = new ArrayList<>();
        for (SkinItemType skin : SkinItemType.values()) {
            if (skin.getCommandKey().toLowerCase(Locale.ROOT).contains(q)
                    || skin.getModelKey().toLowerCase(Locale.ROOT).contains(q)
                    || skin.getDisplayName().toLowerCase(Locale.ROOT).contains(q)) {
                hits.add(skin);
            }
        }
        player.sendMessage(config.formatRaw("&8&m----------------------------------------"));
        if (hits.isEmpty()) {
            player.sendMessage(config.formatRaw("&cKhông có skin nào khớp với &f" + rawQuery + "&c."));
            player.sendMessage(config.formatRaw("&8&m----------------------------------------"));
            return;
        }
        int limit = Math.min(hits.size(), 15);
        player.sendMessage(config.formatRaw("&#2DD4BF&lKết quả tìm "&f" + rawQuery + "&#2DD4BF&l" &8(&f" + hits.size() + " mẫu&8)"));
        for (int i = 0; i < limit; i++) {
            SkinItemType skin = hits.get(i);
            player.sendMessage(config.formatRaw("&8▸ &e/skin " + skin.getCommandKey()
                    + " &8— " + skin.getAccentColor() + skin.getDisplayName()));
        }
        if (hits.size() > limit) {
            player.sendMessage(config.formatRaw("&7... còn &f" + (hits.size() - limit) + " &7mẫu khác, hãy gõ từ khóa cụ thể hơn."));
        }
        player.sendMessage(config.formatRaw("&8&m----------------------------------------"));
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission("cavoi.skinitem")) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> suggestions = new ArrayList<>(Arrays.asList("gui", "list", "search", "remove"));
            for (SkinItemType skin : SkinItemType.values()) {
                suggestions.add(skin.getCommandKey());
            }
            List<String> matches = new ArrayList<>();
            for (String s : suggestions) {
                if (s.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    matches.add(s);
                }
            }
            return matches;
        }
        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("gui") || args[0].equalsIgnoreCase("menu")) {
                int totalPages = skinGui.getTotalPages();
                List<String> pages = new ArrayList<>();
                for (int p = 1; p <= totalPages; p++) {
                    pages.add(String.valueOf(p));
                }
                return pages;
            }
            if (args[0].equalsIgnoreCase("list") || args[0].equalsIgnoreCase("ds")) {
                int totalPages = Math.max(1, (SkinItemType.values().length + 11) / 12);
                List<String> pages = new ArrayList<>();
                for (int p = 1; p <= totalPages; p++) {
                    pages.add(String.valueOf(p));
                }
                return pages;
            }
        }
        return Collections.emptyList();
    }
}
