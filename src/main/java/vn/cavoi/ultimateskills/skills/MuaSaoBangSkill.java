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
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Skill 14: Mua Sao Bang (Starfall)
 * Trieu hoi hang loat sao bang xanh bang, vang kim va tim trang lao cheo tu bau troi
 * kem duoi anh sao dai ruc ro va no tinh tu lap lanh khi cham dat. Khong pha dia hinh.
 */
public final class MuaSaoBangSkill {
    private static final SkillType TYPE = SkillType.MUA_SAO_BANG;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;
    private final Random random = new Random();

    public MuaSaoBangSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        final World world = caster.getWorld();
        final UUID casterId = caster.getUniqueId();
        final double starMult = config.getActiveStarMultiplier(casterId);
        final double targetRange = Math.max(8.0, config.getDouble(TYPE, "target-range", 26.0));
        final double areaRadius = Math.max(4.0, config.getDouble(TYPE, "area-radius", 8.5));
        final int starCount = Math.max(6, Math.min(36, config.getInt(TYPE, "star-count", 16)));
        final double spawnHeight = Math.max(12.0, config.getDouble(TYPE, "spawn-height", 24.0));
        final double fallSpeed = Math.max(0.9, config.getDouble(TYPE, "fall-speed", 2.3));
        final float starScale = (float) Math.max(0.45, Math.min(2.2, config.getDouble(TYPE, "star-scale", 0.95)));
        final double damage = Math.max(0.0, config.getDouble(TYPE, "damage", 16.0) * starMult);
        final double density = config.getDouble(TYPE, "particle-density", 1.3);
        final float volume = (float) config.getDouble(TYPE, "sound-volume", 1.0);

        final Location center = resolveTargetLocation(caster, targetRange);
        center.setY(findGroundY(world, center.getX(), center.getY(), center.getZ()));

        final Particle.DustOptions cyanDust = new Particle.DustOptions(Color.fromRGB(103, 232, 249), 1.4f);
        final Particle.DustOptions goldDust = new Particle.DustOptions(Color.fromRGB(253, 224, 71), 1.45f);
        final Particle.DustOptions violetDust = new Particle.DustOptions(Color.fromRGB(196, 181, 253), 1.4f);
        final Particle.DustOptions[] dustPalette = {cyanDust, goldDust, violetDust};
        final Material[] coreMats = {Material.SEA_LANTERN, Material.GLOWSTONE, Material.AMETHYST_BLOCK};
        final Material[] tailMats = {Material.LIGHT_BLUE_STAINED_GLASS, Material.WHITE_STAINED_GLASS, Material.PURPLE_STAINED_GLASS};

        drawCircle(world, center, areaRadius, Particle.DUST, violetDust, 0.2);
        drawCircle(world, center, areaRadius * 0.6, Particle.DUST, cyanDust, 0.25);
        world.playSound(center, Sound.BLOCK_AMETHYST_BLOCK_CHIME, volume * 1.2f, 1.35f);
        caster.sendActionBar(config.formatRaw("&b✦ &f&lMƯA SAO BĂNG! &7(" + starCount + " tinh tú đang lao xuống)"));

        final Vector slantDir = new Vector(-0.52, -1.0, -0.28).normalize();
        final Quaternionf tailRot = new Quaternionf().rotateTo(new Vector3f(0f, 0f, 1f), new Vector3f((float) -slantDir.getX(), (float) -slantDir.getY(), (float) -slantDir.getZ()));

        for (int i = 0; i < starCount; i++) {
            final int delay = i * 3 + random.nextInt(3);
            final int palIdx = i % 3;
            final double ang = random.nextDouble() * Math.PI * 2.0;
            final double rad = Math.sqrt(random.nextDouble()) * (areaRadius * 0.92);
            final double impactX = center.getX() + Math.cos(ang) * rad;
            final double impactZ = center.getZ() + Math.sin(ang) * rad;
            final double impactY = findGroundY(world, impactX, center.getY(), impactZ);
            final Location impactLoc = new Location(world, impactX, impactY, impactZ);
            final Location spawnLoc = impactLoc.clone().subtract(slantDir.clone().multiply(spawnHeight / Math.abs(slantDir.getY())));

            new BukkitRunnable() {
                Location cur = spawnLoc.clone();
                BlockDisplay core = null;
                BlockDisplay tail = null;
                int age = 0;

                @Override
                public void run() {
                    age++;
                    if (age == 1) {
                        world.playSound(spawnLoc, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, volume * 0.55f, 1.45f + random.nextFloat() * 0.35f);
                        float cs = 0.72f * starScale;
                        core = world.spawn(cur, BlockDisplay.class, d -> {
                            d.setBlock(coreMats[palIdx].createBlockData());
                            d.setBrightness(new Display.Brightness(15, 15));
                            d.setPersistent(false);
                            d.setTeleportDuration(1);
                            d.setTransformation(new Transformation(
                                    new Vector3f(-cs / 2f, -cs / 2f, -cs / 2f),
                                    new Quaternionf(),
                                    new Vector3f(cs, cs, cs),
                                    new Quaternionf()
                            ));
                        });
                        float tw = 0.32f * starScale;
                        float tl = 3.8f * starScale;
                        tail = world.spawn(cur, BlockDisplay.class, d -> {
                            d.setBlock(tailMats[palIdx].createBlockData());
                            d.setBrightness(new Display.Brightness(15, 15));
                            d.setPersistent(false);
                            d.setTeleportDuration(1);
                            Vector3f off = new Vector3f(0f, 0f, tl * 0.55f);
                            tailRot.transform(off);
                            Vector3f half = new Vector3f(-tw / 2f, -tw / 2f, -tl / 2f);
                            tailRot.transform(half);
                            off.add(half);
                            d.setTransformation(new Transformation(off, new Quaternionf(tailRot), new Vector3f(tw, tw, tl), new Quaternionf()));
                        });
                        trackedDisplays.add(core);
                        trackedDisplays.add(tail);
                    }

                    cur.add(slantDir.clone().multiply(fallSpeed));
                    if (core != null && core.isValid()) {
                        core.teleport(cur);
                        float spin = age * 0.45f;
                        float cs = 0.72f * starScale;
                        Quaternionf q = new Quaternionf().rotateY(spin).rotateX(spin * 0.7f);
                        Vector3f h = new Vector3f(-cs / 2f, -cs / 2f, -cs / 2f);
                        q.transform(h);
                        core.setTransformation(new Transformation(h, q, new Vector3f(cs, cs, cs), new Quaternionf()));
                    }
                    if (tail != null && tail.isValid()) {
                        tail.teleport(cur);
                    }

                    // Vet duoi sao bang lap lanh
                    world.spawnParticle(Particle.DUST, cur, Math.max(3, (int) (5 * density)), 0.16, 0.16, 0.16, dustPalette[palIdx]);
                    world.spawnParticle(Particle.END_ROD, cur, 2, 0.12, 0.12, 0.12, 0.02);

                    if (cur.getY() <= impactY + 0.3 || age > 60) {
                        if (core != null && core.isValid()) core.remove();
                        if (tail != null && tail.isValid()) tail.remove();
                        trackedDisplays.remove(core);
                        trackedDisplays.remove(tail);

                        // No tinh tu lap lanh (khong pha dia hinh, khong tao lua)
                        Location burst = impactLoc.clone().add(0, 0.35, 0);
                        world.playSound(burst, Sound.ENTITY_FIREWORK_ROCKET_BLAST, volume * 0.75f, 1.25f + random.nextFloat() * 0.3f);
                        world.playSound(burst, Sound.BLOCK_AMETHYST_BLOCK_CHIME, volume * 0.9f, 1.55f);
                        world.spawnParticle(Particle.FIREWORK, burst, Math.max(14, (int) (24 * density)), 0.85, 0.55, 0.85, 0.25);
                        world.spawnParticle(Particle.END_ROD, burst, Math.max(10, (int) (18 * density)), 0.95, 0.5, 0.95, 0.22);
                        world.spawnParticle(Particle.DUST, burst, Math.max(16, (int) (28 * density)), 1.35, 0.45, 1.35, dustPalette[palIdx]);
                        drawCircle(world, impactLoc, 2.4 * starScale, Particle.DUST, dustPalette[palIdx], 0.18);

                        double dmgR = Math.max(2.6, 3.2 * starScale);
                        Set<UUID> hit = new HashSet<>();
                        for (Entity e : world.getNearbyEntities(burst, dmgR, 3.0, dmgR)) {
                            if (!(e instanceof LivingEntity target)) continue;
                            if (target.getUniqueId().equals(casterId) || target.isDead() || !target.isValid()) continue;
                            if (!hit.add(target.getUniqueId())) continue;
                            if (!protection.canDamageEntity(caster, target)) continue;
                            if (damage > 0) {
                                target.damage(damage, caster);
                            }
                        }
                        cancel();
                    }
                }
            }.runTaskTimer(plugin, delay, 1L);
        }

        return true;
    }

    private Location resolveTargetLocation(Player caster, double range) {
        World world = caster.getWorld();
        Location eye = caster.getEyeLocation();
        Vector dir = eye.getDirection().normalize();
        RayTraceResult entityHit = world.rayTraceEntities(
                eye, dir, range, 1.8,
                e -> e instanceof LivingEntity le && !le.getUniqueId().equals(caster.getUniqueId()) && le.isValid() && !le.isDead()
        );
        if (entityHit != null && entityHit.getHitEntity() != null) {
            return entityHit.getHitEntity().getLocation().clone();
        }
        RayTraceResult blockHit = world.rayTraceBlocks(eye, dir, range);
        if (blockHit != null) {
            return blockHit.getHitPosition().toLocation(world);
        }
        return eye.clone().add(dir.multiply(Math.min(14.0, range)));
    }

    private double findGroundY(World world, double x, double startY, double z) {
        int ix = (int) Math.floor(x);
        int iz = (int) Math.floor(z);
        int sy = Math.min(world.getMaxHeight() - 2, Math.max(world.getMinHeight() + 2, (int) Math.floor(startY + 4)));
        for (int y = sy; y >= world.getMinHeight() + 1; y--) {
            if (world.getBlockAt(ix, y, iz).getType().isSolid()) {
                return y + 1.0;
            }
        }
        return startY;
    }

    private void drawCircle(World world, Location center, double radius, Particle particle, Particle.DustOptions data, double yOff) {
        int pts = Math.max(16, (int) (radius * 9));
        for (int i = 0; i < pts; i++) {
            double ang = (Math.PI * 2.0 * i) / pts;
            world.spawnParticle(particle, center.getX() + Math.cos(ang) * radius, center.getY() + yOff, center.getZ() + Math.sin(ang) * radius, 1, 0, 0, 0, 0, data);
        }
    }
}
