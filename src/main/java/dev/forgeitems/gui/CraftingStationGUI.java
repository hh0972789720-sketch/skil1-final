package dev.forgeitems.gui;

import dev.forgeitems.ForgeItemsPlugin;
import dev.forgeitems.api.ItemType;
import dev.forgeitems.api.MMOItemTemplate;
import dev.forgeitems.manager.CraftingStationManager.IngredientData;
import dev.forgeitems.manager.CraftingStationManager.RecipeData;
import dev.forgeitems.manager.CraftingStationManager.StationData;
import dev.forgeitems.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class CraftingStationGUI implements Listener {

    private final ForgeItemsPlugin plugin;

    public CraftingStationGUI(ForgeItemsPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public void open(Player player, StationData station) {
        if (!station.permission().isEmpty() && !player.hasPermission(station.permission())) {
            player.sendMessage(ColorUtil.color("&cBạn không có quyền mở trạm &f" + station.npcName() + "&c!"));
            return;
        }
        Inventory inv = Bukkit.createInventory(null, station.maxSlots(), ColorUtil.color(station.title()));
        for (int i = 0; i < Math.min(station.recipes().size(), station.maxSlots()); i++) {
            RecipeData r = station.recipes().get(i);
            ItemType t = ItemType.fromString(r.outputType());
            MMOItemTemplate tpl = plugin.getItemManager().get(t, r.outputId());
            if (tpl == null) continue;
            ItemStack preview = plugin.getItemManager().buildItem(tpl, 0, List.of());
            preview.setAmount(r.outputAmount());
            ItemMeta meta = preview.getItemMeta();
            if (meta != null) {
                List<net.kyori.adventure.text.Component> lore = meta.lore() != null
                        ? new ArrayList<>(meta.lore()) : new ArrayList<>();
                lore.add(ColorUtil.color("&8&m                         "));
                lore.add(ColorUtil.color(r.mode().equals("UPGRADING") ? "&6▲ Chế độ: Nâng cấp" : "&b⚒ Chế độ: Chế tạo"));
                if (r.requiredLevel() > 0) {
                    boolean okLvl = player.getLevel() >= r.requiredLevel();
                    lore.add(ColorUtil.color((okLvl ? "&a✓" : "&c✗") + " &7Cấp độ yêu cầu: &f" + r.requiredLevel()));
                }
                if (r.moneyCost() > 0) {
                    boolean okMoney = plugin.getEconomy() == null || plugin.getEconomy().has(player, r.moneyCost());
                    lore.add(ColorUtil.color((okMoney ? "&a✓" : "&c✗") + " &eChi phí: &f$" + r.moneyCost()));
                }
                if (r.craftingTime() > 0) {
                    lore.add(ColorUtil.color("&7Thời gian: &f" + r.craftingTime() + "s"));
                }
                if (r.mode().equals("UPGRADING")) {
                    lore.add(ColorUtil.color("&7Tỉ lệ thành công: &e" + (int) r.successRate() + "%"));
                }
                lore.add(ColorUtil.color("&7Nguyên liệu cần:"));
                for (IngredientData ing : r.ingredients()) {
                    int have = countIngredient(player, ing);
                    boolean ok = have >= ing.amount();
                    lore.add(ColorUtil.color((ok ? "  &a✓ " : "  &c✗ ") + "&f" + ing.id() + " &7" + have + "/" + ing.amount()));
                }
                lore.add(ColorUtil.color("&8&m                         "));
                lore.add(ColorUtil.color(r.mode().equals("UPGRADING") ? "&eNhấn để nâng cấp" : "&aNhấn để chế tạo"));
                meta.lore(lore);
                preview.setItemMeta(meta);
            }
            inv.setItem(i, preview);
        }
        player.openInventory(inv);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        for (StationData st : plugin.getStationManager().getAll()) {
            if (!event.getView().getTitle().equals(ColorUtil.legacyString(st.title()))) continue;
            event.setCancelled(true);
            int slot = event.getRawSlot();
            if (slot < 0 || slot >= st.recipes().size()) return;
            RecipeData r = st.recipes().get(slot);

            if (!r.permission().isEmpty() && !player.hasPermission(r.permission())) {
                player.sendMessage(ColorUtil.color("&cBạn thiếu quyền &f" + r.permission()));
                return;
            }
            if (r.requiredLevel() > 0 && player.getLevel() < r.requiredLevel()) {
                player.sendMessage(ColorUtil.color("&cBạn cần đạt cấp &f" + r.requiredLevel() + " &cđể thực hiện!"));
                return;
            }
            for (IngredientData ing : r.ingredients()) {
                if (countIngredient(player, ing) < ing.amount()) {
                    player.sendMessage(ColorUtil.color("&cThiếu nguyên liệu: &f" + ing.id() + " x" + ing.amount()));
                    return;
                }
            }
            if (r.moneyCost() > 0 && plugin.getEconomy() != null && !plugin.getEconomy().has(player, r.moneyCost())) {
                player.sendMessage(ColorUtil.color("&cBạn không đủ tiền ($" + r.moneyCost() + ")!"));
                return;
            }

            MMOItemTemplate out = plugin.getItemManager().get(ItemType.fromString(r.outputType()), r.outputId());
            if (out == null) return;

            ItemStack targetUpgradeStack = null;
            int targetSlot = -1;
            if (r.mode().equals("UPGRADING")) {
                for (int i = 0; i < player.getInventory().getSize(); i++) {
                    ItemStack cur = player.getInventory().getItem(i);
                    MMOItemTemplate curTpl = plugin.getItemManager().fromItemStack(cur);
                    if (curTpl != null && curTpl.getId().equalsIgnoreCase(out.getId()) && curTpl.getType() == out.getType()) {
                        targetUpgradeStack = cur;
                        targetSlot = i;
                        break;
                    }
                }
                if (targetUpgradeStack == null) {
                    player.sendMessage(ColorUtil.color("&cBạn cần có " + out.getName() + " &ctrong túi đồ để nâng cấp!"));
                    return;
                }
            }

            // Consume ingredients & money
            for (IngredientData ing : r.ingredients()) {
                consumeIngredient(player, ing);
            }
            if (r.moneyCost() > 0 && plugin.getEconomy() != null) {
                plugin.getEconomy().withdrawPlayer(player, r.moneyCost());
            }

            player.closeInventory();
            final int upgradeSlotFinal = targetSlot;
            final ItemStack upgradeItemFinal = targetUpgradeStack;

            Runnable finish = () -> {
                if (r.mode().equals("UPGRADING") && upgradeItemFinal != null && upgradeSlotFinal >= 0) {
                    if (ThreadLocalRandom.current().nextDouble(100) <= r.successRate()) {
                        int lvl = plugin.getItemManager().getUpgradeLevel(upgradeItemFinal) + 1;
                        List<String> gems = plugin.getItemManager().getSocketedGems(upgradeItemFinal);
                        player.getInventory().setItem(upgradeSlotFinal, plugin.getItemManager().buildItem(out, lvl, gems));
                        player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 1f, 1.3f);
                        player.sendMessage(ColorUtil.color("&aNâng cấp thành công " + out.getName() + " &elên +" + lvl + "&a!"));
                    } else {
                        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 0.8f);
                        player.sendMessage(ColorUtil.color("&cNâng cấp thất bại! Nguyên liệu đã bị tiêu hao."));
                    }
                } else {
                    ItemStack crafted = plugin.getItemManager().buildItem(out, 0, List.of());
                    crafted.setAmount(r.outputAmount());
                    player.getInventory().addItem(crafted);
                    player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_USE, 1f, 1.2f);
                    player.sendMessage(ColorUtil.color("&aChế tạo thành công " + out.getName() + "&a!"));
                }
            };

            if (r.craftingTime() <= 0) {
                finish.run();
            } else {
                new BukkitRunnable() {
                    int left = r.craftingTime();
                    @Override public void run() {
                        if (!player.isOnline()) { cancel(); return; }
                        if (left <= 0) {
                            finish.run();
                            cancel();
                            return;
                        }
                        player.sendActionBar(ColorUtil.color("&eĐang rèn... còn &f" + left + "s"));
                        left--;
                    }
                }.runTaskTimer(plugin, 0L, 20L);
            }
            return;
        }
    }

    private int countIngredient(Player p, IngredientData ing) {
        int total = 0;
        for (ItemStack s : p.getInventory().getContents()) {
            if (s == null) continue;
            if (ing.kind().equals("VANILLA")) {
                Material mat = Material.matchMaterial(ing.id());
                if (mat != null && s.getType() == mat && plugin.getItemManager().fromItemStack(s) == null) {
                    total += s.getAmount();
                }
            } else {
                MMOItemTemplate tpl = plugin.getItemManager().fromItemStack(s);
                if (tpl != null && tpl.getId().equalsIgnoreCase(ing.id())) {
                    total += s.getAmount();
                }
            }
        }
        return total;
    }

    private void consumeIngredient(Player p, IngredientData ing) {
        int rem = ing.amount();
        ItemStack[] contents = p.getInventory().getContents();
        for (int i = 0; i < contents.length && rem > 0; i++) {
            ItemStack s = contents[i];
            if (s == null) continue;
            boolean match = false;
            if (ing.kind().equals("VANILLA")) {
                Material mat = Material.matchMaterial(ing.id());
                match = mat != null && s.getType() == mat && plugin.getItemManager().fromItemStack(s) == null;
            } else {
                MMOItemTemplate tpl = plugin.getItemManager().fromItemStack(s);
                match = tpl != null && tpl.getId().equalsIgnoreCase(ing.id());
            }
            if (!match) continue;
            int take = Math.min(rem, s.getAmount());
            if (s.getAmount() <= take) p.getInventory().setItem(i, null);
            else s.setAmount(s.getAmount() - take);
            rem -= take;
        }
    }
}
