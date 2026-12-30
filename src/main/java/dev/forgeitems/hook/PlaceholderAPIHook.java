package dev.forgeitems.hook;

import dev.forgeitems.ForgeItemsPlugin;
import dev.forgeitems.api.ItemStat;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class PlaceholderAPIHook extends PlaceholderExpansion {

    private final ForgeItemsPlugin plugin;

    public PlaceholderAPIHook(ForgeItemsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override public @NotNull String getIdentifier() { return "fi"; }
    @Override public @NotNull String getAuthor() { return "ForgeItemsDev"; }
    @Override public @NotNull String getVersion() { return "1.0.0"; }
    @Override public boolean persist() { return true; }

    @Override
    public String onPlaceholderRequest(Player player, @NotNull String params) {
        if (player == null) return "0";
        var data = plugin.getPlayerDataManager().get(player);
        if (params.equalsIgnoreCase("mana")) return String.valueOf((int) data.getMana());
        if (params.equalsIgnoreCase("stamina")) return String.valueOf((int) data.getStamina());
        if (params.toLowerCase().startsWith("stat_")) {
            String key = params.substring(5);
            ItemStat st = ItemStat.fromYamlKey(key);
            if (st != null) return String.format("%.1f", data.getStat(st));
        }
        return null;
    }
}
