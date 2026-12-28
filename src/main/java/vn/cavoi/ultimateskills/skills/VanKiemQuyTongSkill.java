package vn.cavoi.ultimateskills.skills;

import vn.cavoi.ultimateskills.CaVoiUltimateSkills;
import vn.cavoi.ultimateskills.manager.ConfigManager;
import vn.cavoi.ultimateskills.manager.ProtectionManager;
import vn.cavoi.ultimateskills.model.SkillType;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * 1. Van Kiem Quy Tong:
 * - Trieu hoi 24 thanh kiem quanh nguoi bang ItemDisplay.
 * - Tu tim muc tieu gan nhat trong 15 block.
 * - Dong loat phong toi muc tieu.
 * - Cooldown mac dinh: 30 giay.
 */
public final class VanKiemQuyTongSkill {
    private static final SkillType TYPE = SkillType.VAN_KIEM_QUY_TONG;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;

    public VanKiemQuyTongSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        World world = caster.getWorld();
        int swordCount = Math.max(4, config.getInt(TYPE, "sword-count", 24));
        double targetRange = config.getDouble(TYPE, "target-range", 15.0);
        double orbitRadius = config.getDouble(TYPE, "orbit-radius", 3.2);
        double hoverSeconds = config.getDouble(TYPE, "hover-seconds", 1.15);
        double speed = config.getDouble(TYPE, "projectile-speed", 28.0);
        final double starMult = config.getActiveStarMultiplier(caster.getUniqueId());
        double damagePerSword = config.getDouble(TYPE, "damage-per-sword", 3.5) * starMult;
        double density = config.getDouble(TYPE, "particle-density", 1.0);
        float volume = (float) config.getDouble(TYPE, "sound-volume", 1.0);
        Material swordMat = config.getMaterial(TYPE, "display-sword-material", Material.DIAMOND_SWORD);

        LivingEntity target = findNearestTarget(caster, targetRange);
        if (target == null) {
            caster.sendMessage(config.formatMessage("no-target",
                    Map.of("range", String.valueOf((int) targetRange))));
            return false;
        }

        List<ItemDisplay> swords = new ArrayList<>(swordCount);
        Location center = caster.getLocation().add(0, 1.8, 0);

        for (int i = 0; i < swordCount; i++) {
            double angle = (Math.PI * 2.0 * i) / swordCount;
            double tierOffset = (i % 2 == 0) ? 0.55 : -0.25;
            Location spawnLoc = center.clone().add(
                    Math.cos(angle) * orbitRadius,
                    tierOffset + Math.sin(angle * 2) * 0.25,
                    Math.sin(angle) * orbitRadius
            );
            ItemDisplay display = world.spawn(spawnLoc, ItemDisplay.class, entity -> {
                entity.setItemStack(new ItemStack(swordMat));
                entity.setBillboard(Display.Billboard.FIXED);
                entity.setBrightness(new Display.Brightness(15, 15));
                entity.setPersistent(false);
                entity.setTransformation(new Transformation(
                        new Vector3f(0, 0, 0),
                        new AxisAngle4f((float) (Math.PI / 4.0), 0f, 0f, 1f),
                        new Vector3f(1.1f, 1.1f, 1.1f),
                        new AxisAngle4f(0f, 0f, 1f, 0f)
                ));
            });
            swords.add(display);
            trackedDisplays.add(display);
        }

        world.playSound(center, Sound.ITEM_TRIDENT_THUNDER, volume * 0.8f, 1.45f);
        int hoverTicks = Math.max(8, (int) (hoverSeconds * 20));
        double stepPerTick = speed / 20.0;
        Particle.DustOptions cyanDust = new Particle.DustOptions(Color.fromRGB(56, 189, 248), 1.1f);

        new BukkitRunnable() {
            int tick = 0;
            final boolean[] hitFlags = new boolean[swords.size()];

            @Override
            public void run() {
                if (!caster.isOnline() || !target.isValid() || target.isDead()) {
                    cleanup();
                    cancel();
                    return;
                }

                tick++;
                Location casterPivot = caster.getLocation().add(0, 1.8, 0);
                Location aimPoint = target.getLocation().add(0, target.getHeight() * 0.55, 0);

                if (tick <= hoverTicks) {
                    double spin = tick * 0.14;
                    for (int i = 0; i < swords.size(); i++) {
                        ItemDisplay sword = swords.get(i);
                        if (!sword.isValid()) continue;
                        double angle = (Math.PI * 2.0 * i) / swords.size() + spin;
                        double tierOffset = (i % 2 == 0) ? 0.55 : -0.25;
                        Location orbitLoc = casterPivot.clone().add(
                                Math.cos(angle) * orbitRadius,
                                tierOffset + Math.sin(tick * 0.25 + i) * 0.18,
                                Math.sin(angle) * orbitRadius
                        );
                        Vector dir = aimPoint.toVector().subtract(orbitLoc.toVector()).normalize();
                        orbitLoc.setDirection(dir);
                        sword.teleport(orbitLoc);

                        if (tick % 3 == 0 && density > 0) {
                            world.spawnParticle(Particle.DUST, orbitLoc, 1, 0.08, 0.08, 0.08, cyanDust);
                        }
                    }
                    if (tick == hoverTicks) {
                        world.playSound(casterPivot, Sound.ENTITY_WITHER_SHOOT, volume, 1.6f);
                    }
                    return;
                }

                int remaining = 0;
                for (int i = 0; i < swords.size(); i++) {
                    if (hitFlags[i]) continue;
                    ItemDisplay sword = swords.get(i);
                    if (!sword.isValid()) {
                        hitFlags[i] = true;
                        continue;
                    }

                    Location current = sword.getLocation();
                    Vector toTarget = aimPoint.toVector().subtract(current.toVector());
                    double dist = toTarget.length();

                    if (dist <= stepPerTick + 0.9) {
                        hitFlags[i] = true;
                        if (protection.canDamageEntity(caster, target)) {
                            target.setNoDamageTicks(0);
                            target.damage(damagePerSword, caster);
                        }
                        world.spawnParticle(Particle.CRIT, aimPoint, Math.max(1, (int) (3 * density)), 0.35, 0.35, 0.35, 0.15);
                        world.playSound(aimPoint, Sound.ENTITY_PLAYER_ATTACK_SWEEP, volume * 0.35f, 1.4f + (i % 5) * 0.1f);
                        sword.remove();
                        trackedDisplays.remove(sword);
                    } else {
                        remaining++;
                        Vector step = toTarget.normalize().multiply(stepPerTick);
                        Location next = current.add(step);
                        next.setDirection(step);
                        sword.teleport(next);
                        if (density > 0) {
                            world.spawnParticle(Particle.DUST, next, 1, 0.04, 0.04, 0.04, cyanDust);
                        }
                    }
                }

                if (remaining == 0 || tick > hoverTicks + 120) {
                    world.spawnParticle(Particle.SWEEP_ATTACK, aimPoint, 3, 0.6, 0.6, 0.6, 0);
                    cleanup();
                    cancel();
                }
            }

            private void cleanup() {
                for (ItemDisplay sword : swords) {
                    if (sword.isValid()) {
                        sword.remove();
                    }
                    trackedDisplays.remove(sword);
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);

        return true;
    }

    private LivingEntity findNearestTarget(Player caster, double range) {
        return caster.getNearbyEntities(range, range, range).stream()
                .filter(e -> e instanceof LivingEntity)
                .map(e -> (LivingEntity) e)
                .filter(e -> !e.equals(caster) && !e.isDead() && e.isValid())
                .filter(e -> protection.canDamageEntity(caster, e))
                .min(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(caster.getLocation())))
                .orElse(null);
    }
}
