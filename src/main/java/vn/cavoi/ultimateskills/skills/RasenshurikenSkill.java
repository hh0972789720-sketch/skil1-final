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
 * Skill 16: Phong Don - Rasenshuriken (Naruto)
 * Nen qua cau gio xanh 4 canh xoay tit tren tay roi nem lao thang;
 * no thanh loc xoay hut va xe muc tieu lien hoan. Khong pha dia hinh.
 */
public final class RasenshurikenSkill {
    private static final SkillType TYPE = SkillType.RASENSHURIKEN;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;

    public RasenshurikenSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        final World world = caster.getWorld();
        final UUID casterId = caster.getUniqueId();
        final double starMult = config.getActiveStarMultiplier(casterId);
        final int chargeTicks = Math.max(6, (int) Math.round(config.getDouble(TYPE, "charge-seconds", 0.85) * 20.0));
        final double throwRange = Math.max(10.0, config.getDouble(TYPE, "throw-range", 26.0));
        final double vortexRadius = Math.max(3.5, config.getDouble(TYPE, "vortex-radius", 7.0));
        final int vortexTicks = Math.max(30, (int) Math.round(config.getDouble(TYPE, "vortex-duration-seconds", 3.5) * 20.0));
        final double pullStrength = Math.max(0.1, config.getDouble(TYPE, "pull-strength", 0.42));
        final double tickDamage = Math.max(0.5, config.getDouble(TYPE, "damage", 4.5)) * starMult;
        final double density = config.getDouble(TYPE, "particle-density", 1.35);
        final float volume = (float) config.getDouble(TYPE, "sound-volume", 1.0);

        final Particle.DustOptions cyanDust = new Particle.DustOptions(Color.fromRGB(6, 182, 212), 1.45f);
        final Particle.DustOptions whiteDust = new Particle.DustOptions(Color.fromRGB(224, 242, 254), 1.25f);

        Location spawnLoc = caster.getEyeLocation().clone().add(caster.getLocation().getDirection().normalize().multiply(1.4));
        final BlockDisplay core = spawnPart(world, spawnLoc, Material.LIGHT_BLUE_STAINED_GLASS, 0.75f, 0.75f, 0.75f, trackedDisplays);
        final List<BlockDisplay> blades = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            blades.add(spawnPart(world, spawnLoc, i % 2 == 0 ? Material.QUARTZ_BLOCK : Material.SEA_LANTERN, 0.25f, 0.14f, 1.85f, trackedDisplays));
        }

        world.playSound(spawnLoc, Sound.ENTITY_ENDER_DRAGON_FLAP, volume * 0.9f, 1.55f);
        world.playSound(spawnLoc, Sound.BLOCK_PORTAL_AMBIENT, volume * 0.7f, 1.65f);
        caster.sendActionBar(config.formatRaw("&b&l🌀 RASENSHURIKEN! &fĐang nén cầu gió..."));

        new BukkitRunnable() {
            int tick = 0;
            boolean thrown = false;
            boolean exploded = false;
            int explodeTick = 0;
            Vector dir = new Vector(0, 0, 1);
            Location cur = spawnLoc.clone();
            double traveled = 0;

            @Override
            public void run() {
                tick++;
                if (!caster.isOnline() || !caster.getWorld().equals(world)) {
                    cleanup(core, blades, trackedDisplays);
                    cancel();
                    return;
                }

                float spin = tick * 0.72f;
                if (!thrown) {
                    dir = caster.getLocation().getDirection().normalize();
                    cur = caster.getEyeLocation().clone().add(dir.clone().multiply(1.45));
                    float grow = 0.4f + 0.6f * Math.min(1f, tick / (float) chargeTicks);
                    updateShuriken(core, blades, cur, spin, grow);
                    world.spawnParticle(Particle.CLOUD, cur, Math.max(2, (int) (3 * density)), 0.3, 0.2, 0.3, 0.03);
                    world.spawnParticle(Particle.DUST, cur, 3, 0.45, 0.15, 0.45, cyanDust);
                    if (tick >= chargeTicks) {
                        thrown = true;
                        world.playSound(cur, Sound.ENTITY_PLAYER_ATTACK_SWEEP, volume * 1.3f, 1.5f);
                        world.playSound(cur, Sound.ENTITY_ENDER_DRAGON_FLAP, volume * 1.2f, 1.75f);
                    }
                    return;
                }

                if (!exploded) {
                    double step = 1.65;
                    cur.add(dir.clone().multiply(step));
                    traveled += step;
                    updateShuriken(core, blades, cur, spin * 1.4f, 1.15f);
                    world.spawnParticle(Particle.DUST, cur, Math.max(4, (int) (6 * density)), 0.35, 0.25, 0.35, cyanDust);
                    world.spawnParticle(Particle.CLOUD, cur, 2, 0.25, 0.2, 0.25, 0.02);

                    boolean hitEntity = false;
                    for (Entity e : world.getNearbyEntities(cur, 1.9, 1.9, 1.9)) {
                        if (e instanceof LivingEntity le && !le.getUniqueId().equals(casterId) && le.isValid() && !le.isDead() && protection.canDamageEntity(caster, le)) {
                            hitEntity = true;
                            break;
                        }
                    }
                    if (hitEntity || cur.getBlock().getType().isSolid() || traveled >= throwRange) {
                        exploded = true;
                        explodeTick = 0;
                        world.playSound(cur, Sound.ENTITY_GENERIC_EXPLODE, volume * 1.4f, 1.35f);
                        world.playSound(cur, Sound.ENTITY_PLAYER_ATTACK_SWEEP, volume * 1.4f, 0.9f);
                        caster.sendActionBar(config.formatRaw("&b&l🌀 LỐC XOÁY PHONG ĐỘN! &fHút & xé mục tiêu!"));
                    }
                    return;
                }

                explodeTick++;
                double p = explodeTick / (double) vortexTicks;
                float vortexScale = (float) (1.2 + Math.sin(Math.min(Math.PI, p * Math.PI)) * 2.1);
                updateShuriken(core, blades, cur, spin * 1.8f, vortexScale);

                // Ve vong loc xoay hut xoay tron
                for (int i = 0; i < 3; i++) {
                    double ang = spin + i * (Math.PI * 2.0 / 3.0);
                    double r = vortexRadius * (0.35 + (i * 0.28));
                    double yOff = (explodeTick * 0.22 + i * 1.2) % 3.8;
                    Location ringPt = cur.clone().add(Math.cos(ang) * r, yOff - 0.8, Math.sin(ang) * r);
                    world.spawnParticle(Particle.DUST, ringPt, 2, 0.2, 0.2, 0.2, i % 2 == 0 ? cyanDust : whiteDust);
                    world.spawnParticle(Particle.SWEEP_ATTACK, cur.clone().add(Math.cos(ang) * 1.8, 0.5, Math.sin(ang) * 1.8), 1, 0, 0, 0, 0);
                }

                boolean doDmg = (explodeTick % 8 == 0);
                Set<UUID> hit = new HashSet<>();
                for (Entity e : world.getNearbyEntities(cur, vortexRadius, 4.5, vortexRadius)) {
                    if (!(e instanceof LivingEntity target)) continue;
                    if (target.getUniqueId().equals(casterId) || target.isDead() || !target.isValid()) continue;
                    if (!hit.add(target.getUniqueId())) continue;
                    if (!protection.canDamageEntity(caster, target)) continue;

                    Vector pull = cur.toVector().subtract(target.getLocation().toVector());
                    if (pull.lengthSquared() > 0.25) {
                        pull.normalize().multiply(pullStrength).setY(0.14);
                        target.setVelocity(pull);
                    }
                    if (doDmg) {
                        target.damage(tickDamage, caster);
                        target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 16, 2, false, false, false));
                        world.spawnParticle(Particle.CRIT, target.getLocation().add(0, 1.0, 0), 4, 0.3, 0.3, 0.3, 0.15);
                    }
                }
                if (explodeTick % 12 == 0) {
                    world.playSound(cur, Sound.ENTITY_PLAYER_ATTACK_SWEEP, volume * 0.85f, 1.45f);
                }
                if (explodeTick >= vortexTicks) {
                    world.spawnParticle(Particle.CLOUD, cur, 28, 2.2, 1.4, 2.2, 0.18);
                    cleanup(core, blades, trackedDisplays);
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);

        return true;
    }

    private BlockDisplay spawnPart(World world, Location loc, Material mat, float sx, float sy, float sz, List<Entity> tracked) {
        BlockDisplay d = world.spawn(loc, BlockDisplay.class, e -> {
            e.setBlock(mat.createBlockData());
            e.setPersistent(false);
            e.setGravity(false);
            e.setShadowRadius(0f);
            e.setTeleportDuration(1);
            e.setTransformation(new Transformation(
                    new Vector3f(-sx * 0.5f, -sy * 0.5f, -sz * 0.5f),
                    new AxisAngle4f(0f, 0f, 1f, 0f),
                    new Vector3f(sx, sy, sz),
                    new AxisAngle4f(0f, 0f, 1f, 0f)
            ));
        });
        tracked.add(d);
        return d;
    }

    private void updateShuriken(BlockDisplay core, List<BlockDisplay> blades, Location center, float spin, float scale) {
        if (core.isValid()) {
            core.teleport(center);
            float cs = 0.72f * scale;
            core.setTransformation(new Transformation(
                    new Vector3f(-cs * 0.5f, -cs * 0.5f, -cs * 0.5f),
                    new AxisAngle4f(spin, 0f, 1f, 0f),
                    new Vector3f(cs, cs, cs),
                    new AxisAngle4f(0f, 0f, 1f, 0f)
            ));
        }
        for (int i = 0; i < blades.size(); i++) {
            BlockDisplay b = blades.get(i);
            if (!b.isValid()) continue;
            float ang = spin + i * (float) (Math.PI * 0.5);
            double r = 1.05 * scale;
            b.teleport(center.clone().add(Math.cos(ang) * r, 0, Math.sin(ang) * r));
            float sx = 0.3f * scale;
            float sy = 0.14f * scale;
            float sz = 1.85f * scale;
            b.setTransformation(new Transformation(
                    new Vector3f(-sx * 0.5f, -sy * 0.5f, -sz * 0.5f),
                    new AxisAngle4f(-ang, 0f, 1f, 0f),
                    new Vector3f(sx, sy, sz),
                    new AxisAngle4f(0f, 0f, 1f, 0f)
            ));
        }
    }

    private void cleanup(BlockDisplay core, List<BlockDisplay> blades, List<Entity> tracked) {
        if (core != null && core.isValid()) core.remove();
        tracked.remove(core);
        for (BlockDisplay b : blades) {
            if (b != null && b.isValid()) b.remove();
            tracked.remove(b);
        }
        blades.clear();
    }
}
