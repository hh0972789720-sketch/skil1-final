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
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Skill 21: Loi Phat (Thor / Enel)
 * Goi 1 tia set khong lo giang thang tu may den xuong kem vong dien lan toa gay choang.
 */
public final class LoiPhatSkill {
    private static final SkillType TYPE = SkillType.LOI_PHAT;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;

    public LoiPhatSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        final World world = caster.getWorld();
        final UUID casterId = caster.getUniqueId();
        final double starMult = config.getActiveStarMultiplier(casterId);
        final double range = Math.max(12.0, config.getDouble(TYPE, "target-range", 28.0));
        final double strikeRadius = Math.max(3.5, config.getDouble(TYPE, "strike-radius", 7.5));
        final int chargeTicks = Math.max(5, (int) Math.round(config.getDouble(TYPE, "charge-seconds", 0.65) * 20.0));
        final int stunTicks = Math.max(10, (int) Math.round(config.getDouble(TYPE, "stun-seconds", 2.5) * 20.0));
        final float boltScale = (float) Math.max(0.8, config.getDouble(TYPE, "bolt-scale", 1.35));
        final double dmg = Math.max(2.0, config.getDouble(TYPE, "damage", 28.0)) * starMult;
        final double density = config.getDouble(TYPE, "particle-density", 1.4);
        final float volume = (float) config.getDouble(TYPE, "sound-volume", 1.0);

        final Location impact = resolveTarget(caster, world, range);
        final Location cloudCenter = impact.clone().add(0, 18.0, 0);
        final Particle.DustOptions goldVolt = new Particle.DustOptions(Color.fromRGB(253, 224, 71), 1.6f);
        final Particle.DustOptions whiteVolt = new Particle.DustOptions(Color.fromRGB(248, 250, 252), 1.4f);

        // Tu dam may giong den tren troi
        final List<BlockDisplay> clouds = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
         double ang = (Math.PI * 2.0 * i) / 6.0;
         Location cLoc = cloudCenter.clone().add(Math.cos(ang) * 3.0, (i % 2) * 0.8, Math.sin(ang) * 3.0);
         final int cloudIndex = i;
         BlockDisplay cd = world.spawn(cLoc, BlockDisplay.class, d -> {
                d.setBlock((cloudIndex % 2 == 0 ? Material.BLACK_CONCRETE : Material.GRAY_CONCRETE).createBlockData());
                d.setPersistent(false);
                d.setGravity(false);
                d.setShadowRadius(0f);
                d.setTransformation(new Transformation(
                        new Vector3f(-2.6f, -0.8f, -2.6f),
                        new AxisAngle4f(0f, 0f, 1f, 0f),
                        new Vector3f(5.2f, 1.6f, 5.2f),
                        new AxisAngle4f(0f, 0f, 1f, 0f)
                ));
            });
            clouds.add(cd);
            trackedDisplays.add(cd);
        }

        final List<BlockDisplay> bolts = new ArrayList<>();
        world.playSound(cloudCenter, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, volume * 0.9f, 0.7f);
        caster.sendActionBar(config.formatRaw("&e&l⚡ LÔI PHẠT! &fMây giông đang tụ lực..."));

        new BukkitRunnable() {
            int tick = 0;
            boolean struck = false;

            @Override
            public void run() {
                tick++;
                if (!struck) {
                    drawRing(world, impact, strikeRadius, goldVolt);
                    world.spawnParticle(Particle.ELECTRIC_SPARK, cloudCenter, 10, 3.0, 0.8, 3.0, 0.15);
                    if (tick >= chargeTicks) {
                        struck = true;
                        // Giang 1 tia set khong lo!
                        world.strikeLightningEffect(impact);
                        world.playSound(impact, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, volume * 1.6f, 0.95f);
                        world.playSound(impact, Sound.ITEM_TRIDENT_THUNDER, volume * 1.4f, 1.1f);
                        world.playSound(impact, Sound.ENTITY_LIGHTNING_BOLT_IMPACT, volume * 1.5f, 0.85f);

                        BlockDisplay coreBolt = world.spawn(impact.clone().add(0, 9.5, 0), BlockDisplay.class, d -> {
                            d.setBlock(Material.SEA_LANTERN.createBlockData());
                            d.setPersistent(false);
                            d.setGravity(false);
                            d.setShadowRadius(0f);
                            float w = 1.25f * boltScale;
                            d.setTransformation(new Transformation(
                                    new Vector3f(-w * 0.5f, -9.5f, -w * 0.5f),
                                    new AxisAngle4f(0f, 0f, 1f, 0f),
                                    new Vector3f(w, 19.0f, w),
                                    new AxisAngle4f(0f, 0f, 1f, 0f)
                            ));
                        });
                        BlockDisplay outerBolt = world.spawn(impact.clone().add(0, 9.5, 0), BlockDisplay.class, d -> {
                            d.setBlock(Material.YELLOW_STAINED_GLASS.createBlockData());
                            d.setPersistent(false);
                            d.setGravity(false);
                            d.setShadowRadius(0f);
                            float w = 2.4f * boltScale;
                            d.setTransformation(new Transformation(
                                    new Vector3f(-w * 0.5f, -9.5f, -w * 0.5f),
                                    new AxisAngle4f(0f, 0f, 1f, 0f),
                                    new Vector3f(w, 19.0f, w),
                                    new AxisAngle4f(0f, 0f, 1f, 0f)
                            ));
                        });
                        bolts.add(coreBolt);
                        bolts.add(outerBolt);
                        trackedDisplays.add(coreBolt);
                        trackedDisplays.add(outerBolt);

                        world.spawnParticle(Particle.ELECTRIC_SPARK, impact.clone().add(0, 1.0, 0), Math.max(36, (int) (55 * density)), strikeRadius * 0.65, 1.5, strikeRadius * 0.65, 0.35);
                        world.spawnParticle(Particle.DUST, impact.clone().add(0, 0.8, 0), Math.max(24, (int) (36 * density)), strikeRadius * 0.5, 0.9, strikeRadius * 0.5, whiteVolt);

                        Set<UUID> hit = new HashSet<>();
                        for (Entity e : world.getNearbyEntities(impact, strikeRadius, 5.0, strikeRadius)) {
                            if (!(e instanceof LivingEntity target)) continue;
                            if (target.getUniqueId().equals(casterId) || target.isDead() || !target.isValid()) continue;
                            if (!hit.add(target.getUniqueId())) continue;
                            if (!protection.canDamageEntity(caster, target)) continue;
                            target.damage(dmg, caster);
                            target.setVelocity(new Vector(0, 0.42, 0));
                            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, stunTicks, 255, false, false, true));
                            target.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, stunTicks, 128, false, false, false));
                            target.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, stunTicks, 0, false, false, false));
                        }
                    }
                    return;
                }

                int after = tick - chargeTicks;
                if (after <= 12) {
                    double r = strikeRadius * (after / 12.0);
                    drawRing(world, impact, r, after % 2 == 0 ? goldVolt : whiteVolt);
                }
                if (after == 6) {
                    for (BlockDisplay bd : bolts) {
                        if (bd != null && bd.isValid()) bd.remove();
                        trackedDisplays.remove(bd);
                    }
                    bolts.clear();
                }
                if (after >= 22) {
                    for (BlockDisplay bd : clouds) {
                        if (bd != null && bd.isValid()) bd.remove();
                        trackedDisplays.remove(bd);
                    }
                    clouds.clear();
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);

        return true;
    }

    private Location resolveTarget(Player caster, World world, double range) {
        Location eye = caster.getEyeLocation();
        Vector dir = eye.getDirection().normalize();
        RayTraceResult entityHit = world.rayTraceEntities(
                eye, dir, range, 2.0,
                e -> e instanceof LivingEntity le && !le.getUniqueId().equals(caster.getUniqueId()) && le.isValid() && !le.isDead()
        );
        if (entityHit != null && entityHit.getHitEntity() != null) {
            return entityHit.getHitEntity().getLocation().clone();
        }
        RayTraceResult blockHit = world.rayTraceBlocks(eye, dir, range);
        if (blockHit != null) {
            return blockHit.getHitPosition().toLocation(world);
        }
        return eye.clone().add(dir.multiply(Math.min(16.0, range)));
    }

    private void drawRing(World world, Location center, double radius, Particle.DustOptions data) {
        int pts = Math.max(16, (int) (radius * 7));
        for (int i = 0; i < pts; i++) {
            double ang = (Math.PI * 2.0 * i) / pts;
            world.spawnParticle(Particle.DUST, center.getX() + Math.cos(ang) * radius, center.getY() + 0.25, center.getZ() + Math.sin(ang) * radius, 1, 0, 0, 0, 0, data);
        }
    }
}
