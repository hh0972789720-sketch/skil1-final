package vn.cavoi.ultimateskills.command;

import vn.cavoi.ultimateskills.manager.ConfigManager;
import vn.cavoi.ultimateskills.model.SkinItemType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class SkinItemCommand implements CommandExecutor, TabCompleter {
    private static final String SKIN_LORE_PREFIX = "✦ Ngoại hình:";
    private static final String SKIN_NAMESPACE = "cavoi";

    private final JavaPlugin plugin;
    private final ConfigManager config;
    private final NamespacedKey skinIdKey;

    public SkinItemCommand(JavaPlugin plugin, ConfigManager config) {
        this.plugin = plugin;
        this.config = config;
        this.skinIdKey = new NamespacedKey(plugin, "cavoi_skin_id");
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command,
                             @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(config.formatRaw("&cLệnh /skinitem chỉ dùng được trong game!"));
            return true;
        }
        if (!player.hasPermission("cavoi.skinitem")) {
            player.sendMessage(config.formatRaw("&cBạn không có quyền dùng lệnh &f/skinitem&c!"));
            return true;
        }

        if (args.length == 0 || args[0].equalsIgnoreCase("list") || args[0].equalsIgnoreCase("ds")) {
            sendSkinList(player);
            return true;
        }

        if (args[0].equalsIgnoreCase("remove") || args[0].equalsIgnoreCase("clear")
                || args[0].equalsIgnoreCase("reset") || args[0].equalsIgnoreCase("go")) {
            removeSkinFromHeldItem(player);
            return true;
        }

        String joined = String.join(" ", args);
        SkinItemType skin = SkinItemType.fromInput(joined);
        if (skin == null) {
            player.sendMessage(config.formatRaw("&cKhông tìm thấy skin &f" + joined
                    + "&c! Dùng &e/skinitem list &cđể xem danh sách."));
            return true;
        }

        applySkinToHeldItem(player, skin);
        return true;
    }

    private void sendSkinList(Player player) {
        player.sendMessage(config.formatRaw("&8&m----------------------------------------"));
        player.sendMessage(config.formatRaw("&#2DD4BF&lDanh sách Skin Vật Phẩm &8(&f/skinitem <tên>&8)"));
        for (SkinItemType skin : SkinItemType.values()) {
            player.sendMessage(config.formatRaw("&8▸ &e/skinitem " + skin.getCommandKey()
                    + " &8— " + skin.getAccentColor() + skin.getDisplayName()));
        }
        player.sendMessage(config.formatRaw("&8▸ &7/skinitem remove &8— &7Gỡ skin về ngoại hình gốc"));
        player.sendMessage(config.formatRaw("&8&m----------------------------------------"));
    }

    private void applySkinToHeldItem(Player player, SkinItemType skin) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType().isAir()) {
            player.sendMessage(config.formatRaw("&cBạn cần cầm một vật phẩm trên tay chính trước!"));
            return;
        }
        ItemMeta meta = held.getItemMeta();
        if (meta == null) {
            player.sendMessage(config.formatRaw("&cKhông thể áp dụng skin cho vật phẩm này!"));
            return;
        }

        meta.getPersistentDataContainer().set(skinIdKey, PersistentDataType.STRING, skin.getCommandKey());
        meta.setItemModel(new NamespacedKey(SKIN_NAMESPACE, skin.getModelKey()));

        // Chèn dòng Ngoại hình lên đầu lore, giữ nguyên toàn bộ thẻ /skill & lore gốc
        List<Component> updatedLore = stripSkinLore(meta.lore());
        updatedLore.add(0, config.formatCardLine(skin.getAccentColor() + SKIN_LORE_PREFIX + " &f" + skin.getDisplayName()));
        meta.lore(updatedLore);

        held.setItemMeta(meta);
        player.getInventory().setItemInMainHand(held);
        player.playSound(player.getLocation(), Sound.BLOCK_SMITHING_TABLE_USE, 0.9f, 1.15f);
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.55f, 1.55f);
        player.sendMessage(config.formatRaw("&a✓ Đã đổi ngoại hình vật phẩm thành "
                + skin.getAccentColor() + skin.getDisplayName() + "&a! &7(Giữ nguyên mọi skill đã gắn)"));
    }

    private void removeSkinFromHeldItem(Player player) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (held.getType().isAir()) {
            player.sendMessage(config.formatRaw("&cBạn cần cầm vật phẩm trên tay chính!"));
            return;
        }
        ItemMeta meta = held.getItemMeta();
        if (meta == null) {
            return;
        }

        boolean hadSkin = meta.getPersistentDataContainer().has(skinIdKey, PersistentDataType.STRING)
                || meta.hasItemModel();
        meta.getPersistentDataContainer().remove(skinIdKey);
        meta.setItemModel(null);

        List<Component> cleanedLore = stripSkinLore(meta.lore());
        meta.lore(cleanedLore.isEmpty() ? null : cleanedLore);

        held.setItemMeta(meta);
        player.getInventory().setItemInMainHand(held);

        if (hadSkin) {
            player.playSound(player.getLocation(), Sound.BLOCK_GRINDSTONE_USE, 0.9f, 1.15f);
            player.sendMessage(config.formatRaw("&a✓ Đã gỡ skin, trả về ngoại hình vật phẩm gốc! &7(Giữ nguyên mọi skill đã gắn)"));
        } else {
            player.sendMessage(config.formatRaw("&7Vật phẩm này hiện chưa gắn skin nào."));
        }
    }

    private List<Component> stripSkinLore(@Nullable List<Component> existingLore) {
        List<Component> clean = new ArrayList<>();
        if (existingLore == null) {
            return clean;
        }
        PlainTextComponentSerializer plain = PlainTextComponentSerializer.plainText();
        for (Component line : existingLore) {
            String text = plain.serialize(line).trim();
            if (text.startsWith(SKIN_LORE_PREFIX)) {
                continue;
            }
            clean.add(line);
        }
        return clean;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
                                                @NotNull String alias, @NotNull String[] args) {
        if (!sender.hasPermission("cavoi.skinitem")) {
            return Collections.emptyList();
        }
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> suggestions = new ArrayList<>(Arrays.asList("list", "remove"));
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
        return Collections.emptyList();
    }
}
