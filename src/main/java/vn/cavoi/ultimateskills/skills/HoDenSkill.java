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
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Ky nang 9: Ho Den (/skill hoden)
 * - Cau tao: loi OBSIDIAN (hac dien thach) nho ben trong + vo PURPLE_STAINED_GLASS (kinh tim) lon hon bao boc ben ngoai.
 * - Hut manh nguoi choi & sinh vat xung quanh trong duration-seconds (mac dinh 5 giay).
 * - Khi het 5 giay se sup do & NO TUNG gay ra sat thuong cuc lon (khong pha dia hinh).
 */
public final class HoDenSkill {
    private static final SkillType TYPE = SkillType.HO_DEN;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;

    public HoDenSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        final World world = caster.getWorld();
        final double targetRange = config.getDouble(TYPE, "target-range", 26.0);
        final double pullRadius = Math.max(4.0, config.getDouble(TYPE, "pull-radius", 10.0));
        final double damageRadius = Math.max(3.0, config.getDouble(TYPE, "damage-radius", 9.0));
        final double starMult = config.getActiveStarMultiplier(caster.getUniqueId());
        final double damage = config.getDouble(TYPE, "damage", 34.0) * starMult;
        final double durationSeconds = Math.max(2.0, config.getDouble(TYPE, "duration-seconds", 5.0));
        final double pullStrength = Math.max(0.15, config.getDouble(TYPE, "pull-strength", 0.78));
        final float obsidianScale = (float) Math.max(1.0, config.getDouble(TYPE, "obsidian-scale", 2.2));
        final float glassScale = (float) Math.max(obsidianScale + 1.0, config.getDouble(TYPE, "glass-scale", 4.0));

        // Xac dinh tam Ho Den (uu tien Player -> LivingEntity -> block dang nhin -> phia truoc 12 block)
        LivingEntity locked = findNearestTarget(caster, targetRange);
        final Location center;
        if (locked != null) {
            center = locked.getLocation().clone().add(0, 2.5, 0);
        } else {
            var lookedBlock = caster.getTargetBlockExact((int) Math.ceil(targetRange));
            if (lookedBlock != null) {
                center = lookedBlock.getLocation().add(0.5, 3.0, 0.5);
            } else {
                Vector dir = caster.getEyeLocation().getDirection().normalize();
                center = caster.getEyeLocation().add(dir.multiply(Math.min(12.0, targetRange)));
            }
        }

        final BlockData obsidianData = config.getMaterial(TYPE, "obsidian-block", Material.OBSIDIAN).createBlockData();
        final BlockData glassData = config.getMaterial(TYPE, "glass-block", Material.PURPLE_STAINED_GLASS).createBlockData();

        // Spawn loi OBSIDIAN va vo PURPLE_STAINED_GLASS dong tam tuyet doi
        final BlockDisplay obsDisplay = spawnCenteredCube(world, center, obsidianData, obsidianScale, Color.fromRGB(168, 85, 247));
        final BlockDisplay glassDisplay = spawnCenteredCube(world, center, glassData, glassScale, Color.fromRGB(233, 213, 255));
        trackedDisplays.add(obsDisplay);
        trackedDisplays.add(glassDisplay);

        world.playSound(center, Sound.ENTITY_WITHER_SPAWN, 1.5f, 0.45f);
        world.playSound(center, Sound.BLOCK_END_PORTAL_SPAWN, 1.4f, 0.6f);

        final int pullTicks = Math.max(20, (int) Math.round(durationSeconds * 20.0));
        final int lingerTicks = 50;
        final double pullRadiusSq = pullRadius * pullRadius;

        final List<BlockDisplay> debrisList = new ArrayList<>();
        final List<Vector> debrisVel = new ArrayList<>();

        new BukkitRunnable() {
            int tick = 0;
            boolean exploded = false;
            int afterTicks = 0;

            @Override
            public void run() {
                if (!plugin.isEnabled()) {
                    cleanup();
                    cancel();
                    return;
                }

                tick++;

                // Giai doan 1: Hut manh trong 5 giay voi loi OBSIDIAN + vo PURPLE_STAINED_GLASS xoay nguoc chieu
                if (tick <= pullTicks) {
                    double p = (double) tick / pullTicks;
                    float collapse = p > 0.88 ? (float) (1.0 - ((p - 0.88) / 0.12) * 0.45) : (float) (1.0 + Math.sin(tick * 0.35) * 0.06);

                    float obsCur = obsidianScale * collapse;
                    float glassCur = glassScale * collapse * (float) (1.0 + p * 0.12);
                    Quaternionf rotObs = new Quaternionf().rotateXYZ(tick * 0.08f, tick * 0.11f, tick * 0.05f);
                    Quaternionf rotGlass = new Quaternionf().rotateXYZ(-tick * 0.055f, -tick * 0.08f, tick * 0.04f);

                    applyCenteredTransform(obsDisplay, obsCur, rotObs);
                    applyCenteredTransform(glassDisplay, glassCur, rotGlass);

                    // Hut cuc manh toan bo Player & LivingEntity vao thang loi trong ban kinh 10x10 block (tru nguoi thi trien)
                    for (Entity entity : world.getNearbyEntities(center, pullRadius, pullRadius, pullRadius)) {
                        if (!(entity instanceof LivingEntity target)) continue;
                        if (target.equals(caster) || !target.isValid() || target.isDead()) continue;
                        double distSq = target.getLocation().distanceSquared(center);
                        if (distSq > pullRadiusSq) continue;
                        if (!protection.canDamageEntity(caster, target)) continue;

                        Vector toCenter = center.toVector().subtract(target.getLocation().toVector());
                        double dist = toCenter.length();
                        Vector nextVel;
                        if (dist <= 2.4) {
                            // Giam chat muc tieu ben trong loi hac dien thach (tranh bi vang ra ngoai)
                            nextVel = toCenter.multiply(0.32);
                        } else {
                            Vector pullDir = toCenter.clone().multiply(1.0 / dist);
                            // Luc cuon xoáy nhe de keo thang vao loi nhanh hon
                            Vector swirl = new Vector(-pullDir.getZ(), 0.0, pullDir.getX()).multiply(0.12);
                            double proximity = 1.0 - Math.min(1.0, dist / pullRadius);
                            double boost = pullStrength * (1.15 + proximity * 0.85);
                            Vector curVel = target.getVelocity().multiply(0.35);
                            nextVel = curVel.add(pullDir.multiply(boost)).add(swirl);
                        }

                        // Gioi han van toc an toan de server Paper khong canh bao di chuyen qua nhanh
                        double maxSpeed = 1.65;
                        if (nextVel.lengthSquared() > maxSpeed * maxSpeed) {
                            nextVel.normalize().multiply(maxSpeed);
                        }
                        target.setVelocity(nextVel);
                        target.setFallDistance(0f);
                        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 24, 2, false, false));

                        if (tick % 10 == 0 && dist <= Math.max(4.5, glassCur * 1.4)) {
                            target.damage(2.0 * starMult, caster);
                        }
                    }

                    // Hieu ung hat hut xoáy tim den
                    world.spawnParticle(Particle.PORTAL, center, 28, pullRadius * 0.42, pullRadius * 0.25, pullRadius * 0.42, 0.8);
                    world.spawnParticle(Particle.REVERSE_PORTAL, center, 18, glassCur * 0.5, glassCur * 0.5, glassCur * 0.5, 0.12);
                    world.spawnParticle(Particle.WITCH, center, 8, glassCur * 0.45, glassCur * 0.45, glassCur * 0.45, 0.02);
                    spawnDragonBreath(world, center, 4, glassCur * 0.35);

                    if (tick % 3 == 0) {
                        drawCircle(world, center.clone().add(0, -2.4, 0), pullRadius, Particle.DUST,
                                new Particle.DustOptions(Color.fromRGB(147, 51, 234), 1.8f), 0.1);
                    }
                    if (tick % 12 == 0) {
                        world.playSound(center, Sound.ENTITY_WARDEN_HEARTBEAT, 1.3f, 0.55f + (float) p * 0.9f);
                        world.playSound(center, Sound.BLOCK_PORTAL_AMBIENT, 0.85f, 0.65f + (float) p * 0.6f);
                    }
                    return;
                }

                // Giai doan 2: Het 5 giay -> NO TUNG sat thuong cuc lon!
                if (!exploded) {
                    exploded = true;
                    removeDisplay(obsDisplay, trackedDisplays);
                    removeDisplay(glassDisplay, trackedDisplays);
                    triggerBlackHoleExplosion(caster, world, center, damageRadius, damage, debrisList, debrisVel, trackedDisplays);
                    return;
                }

                afterTicks++;
                if (afterTicks <= 18) {
                    double prog = afterTicks / 18.0;
                    double r1 = 1.5 + prog * (damageRadius * 2.2);
                    drawCircle(world, center.clone().add(0, -2.2, 0), r1, Particle.DUST,
                            new Particle.DustOptions(Color.fromRGB(245, 208, 254), 2.5f), 0.2);
                    if (afterTicks >= 2 && afterTicks <= 15) {
                        double r2 = 1.0 + ((afterTicks - 2) / 13.0) * (damageRadius * 1.85);
                        drawCircle(world, center.clone().add(0, -2.0, 0), r2, Particle.DUST,
                                new Particle.DustOptions(Color.fromRGB(147, 51, 234), 2.4f), 0.45);
                    }
                }

                for (int i = 0; i < debrisList.size(); i++) {
                    BlockDisplay d = debrisList.get(i);
                    if (!d.isValid()) continue;
                    Vector v = debrisVel.get(i);
                    v.setY(v.getY() - 0.08);
                    d.teleport(d.getLocation().add(v));
                }

                if (afterTicks >= lingerTicks) {
                    cleanup();
                    cancel();
                }
            }

            private void cleanup() {
                removeDisplay(obsDisplay, trackedDisplays);
                removeDisplay(glassDisplay, trackedDisplays);
                for (BlockDisplay d : debrisList) {
                    removeDisplay(d, trackedDisplays);
                }
                debrisList.clear();
                debrisVel.clear();
            }
        }.runTaskTimer(plugin, 0L, 1L);

        return true;
    }

    private BlockDisplay spawnCenteredCube(World world, Location center, BlockData data, float scale, Color glowColor) {
        return world.spawn(center, BlockDisplay.class, entity -> {
            entity.setBlock(data);
            entity.setGlowing(true);
            entity.setGlowColorOverride(glowColor);
            entity.setBrightness(new Display.Brightness(15, 15));
            entity.setTeleportDuration(1);
            entity.setViewRange(3.2f);
            entity.setTransformation(new Transformation(
                    new Vector3f(-scale / 2f, -scale / 2f, -scale / 2f),
                    new Quaternionf(),
                    new Vector3f(scale, scale, scale),
                    new Quaternionf()
            ));
        });
    }

    private void applyCenteredTransform(BlockDisplay display, float scale, Quaternionf rot) {
        if (!display.isValid()) return;
        Vector3f halfOffset = new Vector3f(-scale / 2f, -scale / 2f, -scale / 2f).rotate(rot);
        display.setTransformation(new Transformation(
                halfOffset,
                new Quaternionf(rot),
                new Vector3f(scale, scale, scale),
                new Quaternionf()
        ));
    }

    private void triggerBlackHoleExplosion(
            Player caster,
            World world,
            Location center,
            double radius,
            double damage,
            List<BlockDisplay> debrisList,
            List<Vector> debrisVel,
            List<Entity> trackedDisplays
    ) {
        world.playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 2.4f, 0.45f);
        world.playSound(center, Sound.ENTITY_WARDEN_SONIC_BOOM, 2.0f, 0.55f);
        world.playSound(center, Sound.ENTITY_WITHER_DEATH, 1.8f, 0.7f);
        world.playSound(center, Sound.ENTITY_DRAGON_FIREBALL_EXPLODE, 2.0f, 0.6f);

        spawnFlash(world, center, 3, Color.fromRGB(245, 208, 254));
        spawnFlash(world, center.clone().add(0, 0.8, 0), 2, Color.fromRGB(255, 255, 255));
        world.spawnParticle(Particle.EXPLOSION_EMITTER, center, 6, 2.0, 1.5, 2.0, 0);
        world.spawnParticle(Particle.SONIC_BOOM, center, 3, 0.6, 0.4, 0.6, 0);
        world.spawnParticle(Particle.WITCH, center, 120, radius * 0.5, radius * 0.4, radius * 0.5, 0.25);
        world.spawnParticle(Particle.PORTAL, center, 180, radius * 0.55, radius * 0.45, radius * 0.55, 1.2);
        world.spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, center, 45, radius * 0.45, 1.2, radius * 0.45, 0.08);
        spawnDragonBreath(world, center, 40, radius * 0.42);

        BlockData[] mats = new BlockData[] {
                Material.OBSIDIAN.createBlockData(),
                Material.PURPLE_STAINED_GLASS.createBlockData(),
                Material.CRYING_OBSIDIAN.createBlockData()
        };
        for (int i = 0; i < 18; i++) {
            double ang = (Math.PI * 2.0 * i) / 18.0 + (Math.random() - 0.5) * 0.25;
            double hSpd = 0.42 + Math.random() * 0.62;
            double vSpd = (Math.random() - 0.25) * 0.95;
            final BlockData mat = mats[i % mats.length];
            final float s = 0.48f + (float) Math.random() * 0.4f;
            BlockDisplay bd = world.spawn(center, BlockDisplay.class, entity -> {
                entity.setBlock(mat);
                entity.setGlowing(true);
                entity.setGlowColorOverride(Color.fromRGB(192, 132, 252));
                entity.setBrightness(new Display.Brightness(15, 15));
                entity.setTeleportDuration(1);
                entity.setTransformation(new Transformation(
                        new Vector3f(-s / 2f, -s / 2f, -s / 2f),
                        new Quaternionf().rotateXYZ((float) Math.random(), (float) Math.random(), 0f),
                        new Vector3f(s, s, s),
                        new Quaternionf()
                ));
            });
            trackedDisplays.add(bd);
            debrisList.add(bd);
            debrisVel.add(new Vector(Math.cos(ang) * hSpd, vSpd, Math.sin(ang) * hSpd));
        }

        double radiusSq = radius * radius;
        for (Entity entity : world.getNearbyEntities(center, radius, radius, radius)) {
            if (!(entity instanceof LivingEntity target)) continue;
            if (target.equals(caster) || !target.isValid() || target.isDead()) continue;
            if (target.getLocation().distanceSquared(center) > radiusSq + 1.5) continue;
            if (!protection.canDamageEntity(caster, target)) continue;

            target.damage(damage, caster);
            Vector push = target.getLocation().toVector().subtract(center.toVector());
            if (push.lengthSquared() < 0.01) push = new Vector(0, 1, 0);
            else push.normalize();
            target.setVelocity(push.multiply(1.85).setY(Math.max(0.65, push.getY() * 1.2)));
        }
    }

    private void removeDisplay(BlockDisplay bd, List<Entity> trackedDisplays) {
        if (bd != null && bd.isValid()) {
            bd.remove();
        }
        trackedDisplays.remove(bd);
    }

    private LivingEntity findNearestTarget(Player caster, double range) {
        LivingEntity nearestPlayer = null;
        double bestPlayerDist = Double.MAX_VALUE;
        LivingEntity nearestMob = null;
        double bestMobDist = Double.MAX_VALUE;
        Location origin = caster.getLocation();
        for (Entity entity : caster.getNearbyEntities(range, range, range)) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (living.equals(caster) || !living.isValid() || living.isDead()) continue;
            if (!protection.canDamageEntity(caster, living)) continue;
            double d = living.getLocation().distanceSquared(origin);
            if (living instanceof Player) {
                if (d < bestPlayerDist) {
                    bestPlayerDist = d;
                    nearestPlayer = living;
                }
            } else if (d < bestMobDist) {
                bestMobDist = d;
                nearestMob = living;
            }
        }
        return nearestPlayer != null ? nearestPlayer : nearestMob;
    }

    private void spawnDragonBreath(World world, Location loc, int count, double spread) {
        if (Particle.DRAGON_BREATH.getDataType() == Float.class) {
            world.spawnParticle(Particle.DRAGON_BREATH, loc, count, spread, spread, spread, 0.04, 1.0f);
        } else {
            world.spawnParticle(Particle.DRAGON_BREATH, loc, count, spread, spread, spread, 0.04);
        }
    }

    private void spawnFlash(World world, Location loc, int count, Color color) {
        if (Particle.FLASH.getDataType() == Color.class) {
            world.spawnParticle(Particle.FLASH, loc, count, 0.4, 0.4, 0.4, 0.0, color);
        } else {
            world.spawnParticle(Particle.END_ROD, loc, count * 6, 0.4, 0.4, 0.4, 0.16);
        }
    }

    private void drawCircle(World world, Location center, double radius, Particle particle, Object data, double yOffset) {
        int points = Math.max(20, (int) (radius * 7.0));
        for (int i = 0; i < points; i++) {
            double ang = (Math.PI * 2.0 * i) / points;
            double x = center.getX() + Math.cos(ang) * radius;
            double z = center.getZ() + Math.sin(ang) * radius;
            if (data != null) {
                world.spawnParticle(particle, x, center.getY() + yOffset, z, 1, 0, 0, 0, 0, data);
            } else {
                world.spawnParticle(particle, x, center.getY() + yOffset, z, 1, 0, 0, 0, 0.02);
            }
        }
    }
}
