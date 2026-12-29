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
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Skill 20: Ao Anh Phan Than (Zoro / Murad)
 * Luot qua lai nhieu nhat cuc nhanh quanh muc tieu, de lai du anh roi cung bung no nhat chem cuoi.
 */
public final class AoAnhPhanThanSkill {
    private static final SkillType TYPE = SkillType.AO_ANH_PHAN_THAN;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;

    public AoAnhPhanThanSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        final World world = caster.getWorld();
        final UUID casterId = caster.getUniqueId();
        final double starMult = config.getActiveStarMultiplier(casterId);
        final double range = Math.max(8.0, config.getDouble(TYPE, "target-range", 18.0));
        final int dashCount = Math.max(3, Math.min(10, config.getInt(TYPE, "dash-count", 6)));
        final double slashDamage = Math.max(1.0, config.getDouble(TYPE, "slash-damage", 5.0)) * starMult;
        final double finisherDamage = Math.max(2.0, config.getDouble(TYPE, "finisher-damage", 18.0)) * starMult;
        final double cloneRadius = Math.max(2.2, config.getDouble(TYPE, "clone-radius", 3.8));
        final double density = config.getDouble(TYPE, "particle-density", 1.35);
        final float volume = (float) config.getDouble(TYPE, "sound-volume", 1.0);

        LivingEntity found = null;
        double bestDist = Double.MAX_VALUE;
        for (Entity e : world.getNearbyEntities(caster.getLocation(), range, 6.0, range)) {
            if (!(e instanceof LivingEntity le)) continue;
            if (le.getUniqueId().equals(casterId) || le.isDead() || !le.isValid()) continue;
            if (!protection.canDamageEntity(caster, le)) continue;
            double d = le.getLocation().distanceSquared(caster.getLocation());
            if (d < bestDist) {
                bestDist = d;
                found = le;
            }
        }
        final Location fallbackCenter = caster.getLocation().clone().add(caster.getLocation().getDirection().setY(0).normalize().multiply(6.0));
        final LivingEntity primaryTarget = found;
        final Location startOrigin = caster.getLocation().clone();
        final List<BlockDisplay> clones = new ArrayList<>();
        final Particle.DustOptions roseDust = new Particle.DustOptions(Color.fromRGB(244, 63, 94), 1.45f);
        final Particle.DustOptions violetDust = new Particle.DustOptions(Color.fromRGB(168, 85, 247), 1.25f);

        caster.sendActionBar(config.formatRaw("&c&l⚔ ẢO ẢNH PHÂN THÂN! &f" + dashCount + " nhát chém siêu tốc!"));

        new BukkitRunnable() {
            int step = 0;

            @Override
            public void run() {
                if (!caster.isOnline() || !caster.getWorld().equals(world)) {
                    cleanup(clones, trackedDisplays);
                    cancel();
                    return;
                }
                Location center = (primaryTarget != null && primaryTarget.isValid() && !primaryTarget.isDead())
                        ? primaryTarget.getLocation().clone()
                        : fallbackCenter.clone();

                if (step < dashCount) {
                    double ang = (Math.PI * 2.0 * step) / dashCount;
                    Location clonePos = center.clone().add(Math.cos(ang) * cloneRadius, 0.0, Math.sin(ang) * cloneRadius);
                    Vector look = center.toVector().subtract(clonePos.toVector());
                    clonePos.setDirection(look);

                    // De lai du anh do tim bang BlockDisplay
                    BlockDisplay ghost = world.spawn(clonePos.clone().add(0, 1.0, 0), BlockDisplay.class, d -> {
                        d.setBlock((step % 2 == 0 ? Material.RED_STAINED_GLASS : Material.AMETHYST_BLOCK).createBlockData());
                        d.setPersistent(false);
                        d.setGravity(false);
                        d.setShadowRadius(0f);
                        d.setTransformation(new Transformation(
                                new Vector3f(-0.35f, -0.9f, -0.35f),
                                new AxisAngle4f(0f, 0f, 1f, 0f),
                                new Vector3f(0.7f, 1.8f, 0.7f),
                                new AxisAngle4f(0f, 0f, 1f, 0f)
                        ));
                    });
                    clones.add(ghost);
                    trackedDisplays.add(ghost);

                    caster.teleport(clonePos);
                    world.playSound(center, Sound.ENTITY_ENDERMAN_TELEPORT, volume * 0.75f, 1.45f);
                    world.playSound(center, Sound.ENTITY_PLAYER_ATTACK_SWEEP, volume * 1.15f, 1.35f);
                    world.spawnParticle(Particle.SWEEP_ATTACK, center.clone().add(0, 1.1, 0), 2, 0.8, 0.4, 0.8, 0.0);
                    world.spawnParticle(Particle.DUST, center.clone().add(0, 1.0, 0), Math.max(8, (int) (12 * density)), 1.0, 0.6, 1.0, step % 2 == 0 ? roseDust : violetDust);

                    for (Entity e : world.getNearbyEntities(center, cloneRadius + 1.2, 3.0, cloneRadius + 1.2)) {
                        if (!(e instanceof LivingEntity target)) continue;
                        if (target.getUniqueId().equals(casterId) || target.isDead() || !target.isValid()) continue;
                        if (!protection.canDamageEntity(caster, target)) continue;
                        target.damage(slashDamage, caster);
                    }
                    step++;
                    return;
                }

                // Nhat chem cuoi: tat ca du anh cung bung no!
                caster.teleport(startOrigin);
                world.playSound(center, Sound.ENTITY_GENERIC_EXPLODE, volume * 1.35f, 1.25f);
                world.playSound(center, Sound.ENTITY_PLAYER_ATTACK_CRIT, volume * 1.4f, 0.75f);
                world.spawnParticle(Particle.EXPLOSION, center.clone().add(0, 1.1, 0), 4, 1.4, 0.6, 1.4, 0.0);
                world.spawnParticle(Particle.DUST, center.clone().add(0, 1.1, 0), Math.max(24, (int) (36 * density)), 2.2, 1.0, 2.2, roseDust);
                world.spawnParticle(Particle.CRIT, center.clone().add(0, 1.1, 0), 28, 1.8, 0.9, 1.8, 0.45);

                for (Entity e : world.getNearbyEntities(center, cloneRadius + 2.2, 3.5, cloneRadius + 2.2)) {
                    if (!(e instanceof LivingEntity target)) continue;
                    if (target.getUniqueId().equals(casterId) || target.isDead() || !target.isValid()) continue;
                    if (!protection.canDamageEntity(caster, target)) continue;
                    target.damage(finisherDamage, caster);
                    target.setVelocity(new Vector(0, 0.48, 0));
                }

                cleanup(clones, trackedDisplays);
                cancel();
            }
        }.runTaskTimer(plugin, 1L, 4L);

        return true;
    }

    private void cleanup(List<BlockDisplay> clones, List<Entity> tracked) {
        for (BlockDisplay bd : clones) {
            if (bd != null && bd.isValid()) bd.remove();
            tracked.remove(bd);
        }
        clones.clear();
    }
}
