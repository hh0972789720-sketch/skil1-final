package dev.forgeitems.ability;

import dev.forgeitems.ForgeItemsPlugin;
import dev.forgeitems.api.ItemStat;
import dev.forgeitems.util.ColorUtil;
import org.bukkit.*;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Fireball;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.Collection;

public class AbilityManager {

    private final ForgeItemsPlugin plugin;

    public AbilityManager(ForgeItemsPlugin plugin) {
        this.plugin = plugin;
    }

    public boolean cast(Player player, AbilityEntry entry, LivingEntity target) {
        var data = plugin.getPlayerDataManager().get(player);
        String cdKey = entry.abilityId() + ":" + entry.trigger().name();

        double cdr = Math.min(75.0, data.getStat(ItemStat.COOLDOWN_REDUCTION));
        double mcr = Math.min(75.0, data.getStat(ItemStat.MANA_COST_REDUCTION));
        double skillBonus = 1.0 + (data.getStat(ItemStat.SKILL_DAMAGE) / 100.0);

        double baseCooldown = entry.get("cooldown", 5.0);
        double effectiveCooldown = baseCooldown * (1.0 - cdr / 100.0);
        if (data.isOnCooldown(cdKey)) {
            double left = data.getCooldownLeft(cdKey);
            player.sendActionBar(ColorUtil.color("&cHồi chiêu: &f" + String.format("%.1fs", left)));
            return false;
        }

        double manaCost = entry.get("mana", 0.0) * (1.0 - mcr / 100.0);
        double staminaCost = entry.get("stamina", 0.0);
        if (data.getMana() < manaCost) {
            player.sendActionBar(ColorUtil.color("&bKhông đủ Mana! (&f" + (int) manaCost + "&b)"));
            return false;
        }
        if (data.getStamina() < staminaCost) {
            player.sendActionBar(ColorUtil.color("&eKhông đủ Thể lực! (&f" + (int) staminaCost + "&e)"));
            return false;
        }

        data.consumeMana(manaCost);
        data.consumeStamina(staminaCost);
        data.setCooldown(cdKey, effectiveCooldown);

        boolean success = execute(player, entry, target, skillBonus);
        if (success) {
            double spellVamp = data.getStat(ItemStat.SPELL_VAMPIRISM);
            if (spellVamp > 0 && entry.get("damage", 0) > 0) {
                double heal = entry.get("damage", 0) * skillBonus * (spellVamp / 100.0);
                healPlayer(player, heal);
            }
        }
        return success;
    }

    private boolean execute(Player player, AbilityEntry ab, LivingEntity target, double skillMult) {
        double damage = ab.get("damage", 15.0) * skillMult;
        double radius = ab.get("radius", 4.5);
        double range = ab.get("range", 10.0);
        double knockback = ab.get("knockback", 1.0);
        double duration = ab.get("duration", 3.5);
        World w = player.getWorld();

        return switch (ab.abilityId().toUpperCase()) {
            case "CIRCULAR_SLASH" -> {
                w.playSound(player.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.2f, 0.8f);
                for (int i = 0; i < 16; i++) {
                    double angle = (2 * Math.PI / 16) * i;
                    Location p = player.getLocation().add(Math.cos(angle) * radius * 0.65, 1.0, Math.sin(angle) * radius * 0.65);
                    w.spawnParticle(Particle.SWEEP_ATTACK, p, 1);
                }
                damageNearby(player, player.getLocation(), radius, damage, knockback);
                yield true;
            }
            case "FIREBALL" -> {
                Fireball fb = player.launchProjectile(Fireball.class);
                fb.setYield(0f);
                fb.setIsIncendiary(false);
                fb.setVelocity(player.getLocation().getDirection().multiply(1.4));
                w.playSound(player.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1.0f, 1.0f);
                // Fallback direct check if close
                new BukkitRunnable() {
                    int ticks = 0;
                    @Override public void run() {
                        if (!fb.isValid() || ticks++ > 80) {
                            damageNearby(player, fb.getLocation(), radius, damage, knockback);
                            w.spawnParticle(Particle.EXPLOSION, fb.getLocation(), 1);
                            cancel();
                        }
                    }
                }.runTaskTimer(plugin, 2L, 2L);
                yield true;
            }
            case "BLINK" -> {
                Location targetLoc = player.getTargetBlockExact((int) range) != null
                        ? player.getTargetBlockExact((int) range).getLocation().add(0.5, 1.0, 0.5)
                        : player.getLocation().add(player.getLocation().getDirection().multiply(range));
                targetLoc.setYaw(player.getLocation().getYaw());
                targetLoc.setPitch(player.getLocation().getPitch());
                w.spawnParticle(Particle.PORTAL, player.getLocation().add(0, 1, 0), 25, 0.4, 0.8, 0.4);
                player.teleport(targetLoc);
                w.playSound(targetLoc, Sound.ENTITY_ENDERMAN_TELEPORT, 1.0f, 1.1f);
                yield true;
            }
            case "METEOR" -> {
                Location impact = player.getTargetBlockExact(28) != null
                        ? player.getTargetBlockExact(28).getLocation().add(0.5, 1.0, 0.5)
                        : player.getLocation().add(player.getLocation().getDirection().multiply(10));
                Location start = impact.clone().add(0, 16, 0);
                w.playSound(impact, Sound.ENTITY_WITHER_SPAWN, 0.8f, 1.4f);
                new BukkitRunnable() {
                    double step = 0;
                    @Override public void run() {
                        step += 1.2;
                        Location cur = start.clone().subtract(0, step, 0);
                        w.spawnParticle(Particle.FLAME, cur, 20, 0.6, 0.6, 0.6, 0.05);
                        w.spawnParticle(Particle.LAVA, cur, 8, 0.5, 0.5, 0.5);
                        if (cur.getY() <= impact.getY()) {
                            w.spawnParticle(Particle.EXPLOSION_EMITTER, impact, 2);
                            w.playSound(impact, Sound.ENTITY_GENERIC_EXPLODE, 1.4f, 0.7f);
                            damageNearby(player, impact, radius, damage, knockback);
                            cancel();
                        }
                    }
                }.runTaskTimer(plugin, 1L, 1L);
                yield true;
            }
            case "LIGHTNING_BEAM" -> {
                Vector dir = player.getLocation().getDirection().normalize();
                Location eye = player.getEyeLocation();
                w.playSound(eye, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 0.7f, 1.6f);
                for (double d = 1; d <= range; d += 0.6) {
                    Location p = eye.clone().add(dir.clone().multiply(d));
                    w.spawnParticle(Particle.ELECTRIC_SPARK, p, 3, 0.1, 0.1, 0.1, 0);
                    damageNearby(player, p, 1.4, damage * 0.45, 0.2);
                }
                yield true;
            }
            case "HEALING_WAVE" -> {
                double heal = ab.get("heal", 12.0);
                w.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1.0f, 1.5f);
                healPlayer(player, heal);
                for (Entity e : w.getNearbyEntities(player.getLocation(), radius, radius, radius)) {
                    if (e instanceof Player ally && !ally.equals(player)) {
                        healPlayer(ally, heal);
                    }
                }
                for (int i = 0; i < 20; i++) {
                    double angle = (2 * Math.PI / 20) * i;
                    w.spawnParticle(Particle.HAPPY_VILLAGER,
                            player.getLocation().add(Math.cos(angle) * radius * 0.6, 1.0, Math.sin(angle) * radius * 0.6), 2);
                }
                yield true;
            }
            case "FROST_BOLT" -> {
                Vector dir = player.getLocation().getDirection().normalize();
                Location eye = player.getEyeLocation();
                w.playSound(eye, Sound.BLOCK_GLASS_BREAK, 1.0f, 1.6f);
                for (double d = 1; d <= 12; d += 0.7) {
                    Location p = eye.clone().add(dir.clone().multiply(d));
                    w.spawnParticle(Particle.SNOWFLAKE, p, 4, 0.1, 0.1, 0.1, 0);
                    for (Entity e : w.getNearbyEntities(p, 1.2, 1.2, 1.2)) {
                        if (e instanceof LivingEntity le && !le.equals(player)) {
                            le.damage(damage, player);
                            le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, (int) (duration * 20), 2));
                            yield true;
                        }
                    }
                }
                yield true;
            }
            case "EARTHQUAKE" -> {
                w.playSound(player.getLocation(), Sound.ENTITY_IRON_GOLEM_HURT, 1.2f, 0.5f);
                w.spawnParticle(Particle.CLOUD, player.getLocation(), 24, radius * 0.4, 0.2, radius * 0.4, 0.08);
                for (Entity e : w.getNearbyEntities(player.getLocation(), radius, 3.0, radius)) {
                    if (e instanceof LivingEntity le && !le.equals(player)) {
                        le.damage(damage, player);
                        le.setVelocity(new Vector(0, 0.65, 0));
                        le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, (int) (duration * 20), 3));
                    }
                }
                yield true;
            }
            case "SHADOW_VEIL" -> {
                int amp = (int) Math.max(0, ab.get("amplifier", 1));
                player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, (int) (duration * 20), 0));
                player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, (int) (duration * 20), amp));
                w.spawnParticle(Particle.LARGE_SMOKE, player.getLocation().add(0, 1, 0), 25, 0.5, 0.8, 0.5, 0.03);
                w.playSound(player.getLocation(), Sound.ENTITY_PHANTOM_FLAP, 1.0f, 0.8f);
                yield true;
            }
            case "LIFE_ENDER", "VAMPIRISM" -> {
                if (target != null) {
                    target.damage(damage, player);
                    double ratio = ab.get("ratio", 35.0) / 100.0;
                    healPlayer(player, damage * ratio);
                    w.spawnParticle(Particle.HEART, player.getLocation().add(0, 1.6, 0), 4, 0.3, 0.2, 0.3);
                    w.playSound(player.getLocation(), Sound.ENTITY_WITHER_HURT, 0.7f, 1.5f);
                    yield true;
                }
                yield false;
            }
            case "STARFALL" -> {
                Location center = player.getTargetBlockExact(20) != null
                        ? player.getTargetBlockExact(20).getLocation().add(0.5, 1, 0.5)
                        : player.getLocation().add(player.getLocation().getDirection().multiply(8));
                int waves = (int) ab.get("waves", 5);
                new BukkitRunnable() {
                    int count = 0;
                    @Override public void run() {
                        if (count++ >= waves) { cancel(); return; }
                        double ox = (Math.random() - 0.5) * radius * 2;
                        double oz = (Math.random() - 0.5) * radius * 2;
                        Location hit = center.clone().add(ox, 0, oz);
                        for (int y = 0; y < 12; y++) {
                            w.spawnParticle(Particle.END_ROD, hit.clone().add(0, y, 0), 2, 0.1, 0.1, 0.1, 0);
                        }
                        w.playSound(hit, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 1.4f);
                        damageNearby(player, hit, 2.5, damage, 0.2);
                    }
                }.runTaskTimer(plugin, 0L, 6L);
                yield true;
            }
            case "BLACK_HOLE" -> {
                Location center = player.getLocation().add(player.getLocation().getDirection().multiply(7));
                int totalTicks = (int) (duration * 20);
                new BukkitRunnable() {
                    int elapsed = 0;
                    @Override public void run() {
                        if (elapsed >= totalTicks) { cancel(); return; }
                        elapsed += 4;
                        w.spawnParticle(Particle.PORTAL, center, 25, 1.1, 1.1, 1.1, 0.1);
                        for (Entity e : w.getNearbyEntities(center, radius, radius, radius)) {
                            if (e instanceof LivingEntity le && !le.equals(player)) {
                                Vector pull = center.toVector().subtract(le.getLocation().toVector()).normalize().multiply(0.32);
                                le.setVelocity(pull);
                                if (elapsed % 20 == 0) le.damage(damage, player);
                            }
                        }
                    }
                }.runTaskTimer(plugin, 0L, 4L);
                yield true;
            }
            case "TAUNT" -> {
                w.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 0.7f, 1.2f);
                player.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, (int) (duration * 20), 1));
                for (Entity e : w.getNearbyEntities(player.getLocation(), radius, radius, radius)) {
                    if (e instanceof Mob mob) {
                        mob.setTarget(player);
                    }
                }
                yield true;
            }
            default -> false;
        };
    }

    private void damageNearby(Player caster, Location center, double radius, double damage, double knockback) {
        Collection<Entity> entities = center.getWorld().getNearbyEntities(center, radius, radius, radius);
        for (Entity e : entities) {
            if (e instanceof LivingEntity le && !le.equals(caster)) {
                le.damage(damage, caster);
                if (knockback > 0) {
                    Vector v = le.getLocation().toVector().subtract(center.toVector()).normalize().multiply(knockback * 0.4);
                    v.setY(Math.max(0.2, v.getY()));
                    le.setVelocity(v);
                }
            }
        }
    }

    private void healPlayer(Player p, double amount) {
        double max = p.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH) != null
                ? p.getAttribute(org.bukkit.attribute.Attribute.GENERIC_MAX_HEALTH).getValue()
                : 20.0;
        p.setHealth(Math.min(max, p.getHealth() + amount));
    }
}
