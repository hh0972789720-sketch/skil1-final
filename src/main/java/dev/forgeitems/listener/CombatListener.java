package dev.forgeitems.listener;

import dev.forgeitems.ForgeItemsPlugin;
import dev.forgeitems.ability.AbilityEntry;
import dev.forgeitems.ability.AbilityTrigger;
import dev.forgeitems.api.ItemStat;
import dev.forgeitems.api.MMOItemTemplate;
import dev.forgeitems.util.ColorUtil;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;

import java.util.concurrent.ThreadLocalRandom;

public class CombatListener implements Listener {

    private final ForgeItemsPlugin plugin;

    public CombatListener(ForgeItemsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        double damage = event.getDamage();

        if (event.getDamager() instanceof Player attacker) {
            var data = plugin.getPlayerDataManager().get(attacker);
            damage += data.getStat(ItemStat.ATTACK_DAMAGE);
            damage *= (1.0 + data.getStat(ItemStat.WEAPON_DAMAGE) / 100.0);

            if (event.getEntity() instanceof Player) {
                damage *= (1.0 + data.getStat(ItemStat.PVP_DAMAGE) / 100.0);
            } else {
                damage *= (1.0 + data.getStat(ItemStat.PVE_DAMAGE) / 100.0);
            }

            // Critical strike roll
            double critChance = data.getStat(ItemStat.CRITICAL_STRIKE_CHANCE);
            if (critChance > 0 && ThreadLocalRandom.current().nextDouble(100) < critChance) {
                double critMult = (plugin.getConfig().getDouble("combat.default-crit-multiplier", 150)
                        + data.getStat(ItemStat.CRITICAL_STRIKE_POWER)) / 100.0;
                damage *= critMult;
                attacker.sendActionBar(ColorUtil.color("&6&lCHÍ MẠNG! &c" + String.format("%.1f", damage)));
            }

            // Lifesteal
            double lifesteal = data.getStat(ItemStat.LIFESTEAL);
            if (lifesteal > 0) {
                double heal = damage * (lifesteal / 100.0);
                var maxAttr = attacker.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH);
                if (maxAttr != null) attacker.setHealth(Math.min(maxAttr.getValue(), attacker.getHealth() + heal));
            }

            // Trigger ATTACK abilities
            if (event.getEntity() instanceof LivingEntity target) {
                MMOItemTemplate tpl = plugin.getItemManager().fromItemStack(attacker.getInventory().getItemInMainHand());
                if (tpl != null) {
                    for (AbilityEntry ab : tpl.getAbilities()) {
                        if (ab.trigger() == AbilityTrigger.ATTACK) {
                            plugin.getAbilityManager().cast(attacker, ab, target);
                        }
                    }
                }
            }
        }

        if (event.getEntity() instanceof Player defender) {
            var data = plugin.getPlayerDataManager().get(defender);
            double dodge = data.getStat(ItemStat.DODGE_RATING);
            if (dodge > 0 && ThreadLocalRandom.current().nextDouble(100) < dodge) {
                event.setCancelled(true);
                defender.sendActionBar(ColorUtil.color("&aNé tránh thành công!"));
                return;
            }
            double block = data.getStat(ItemStat.BLOCK_RATING);
            if (block > 0 && ThreadLocalRandom.current().nextDouble(100) < block) {
                double blockPower = Math.min(80, data.getStat(ItemStat.BLOCK_POWER));
                damage *= (1.0 - blockPower / 100.0);
                defender.sendActionBar(ColorUtil.color("&9Đỡ đòn (-" + (int) blockPower + "%)"));
            }
            double dr = Math.min(80, data.getStat(ItemStat.DAMAGE_REDUCTION));
            damage *= (1.0 - dr / 100.0);
        }

        event.setDamage(Math.max(0.5, damage));
    }

    @EventHandler
    public void onKill(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer == null) return;
        MMOItemTemplate tpl = plugin.getItemManager().fromItemStack(killer.getInventory().getItemInMainHand());
        if (tpl == null) return;
        for (AbilityEntry ab : tpl.getAbilities()) {
            if (ab.trigger() == AbilityTrigger.KILL) {
                plugin.getAbilityManager().cast(killer, ab, event.getEntity());
            }
        }
    }
}
