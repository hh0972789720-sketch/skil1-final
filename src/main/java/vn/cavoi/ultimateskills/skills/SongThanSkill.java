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
import java.util.List;
import java.util.UUID;

/**
 * Skill 19: Hai Than - Song Than
 * Goi con song than cao nhieu block ap ngang cuon troi va lam cham toan bo dich tren duong di.
 */
public final class SongThanSkill {
    private static final SkillType TYPE = SkillType.SONG_THAN;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;

    public SongThanSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        final World world = caster.getWorld();
        final UUID casterId = caster.getUniqueId();
        final double starMult = config.getActiveStarMultiplier(casterId);
        final double width = Math.max(8.0, config.getDouble(TYPE, "wave-width", 14.0));
        final double height = Math.max(3.0, config.getDouble(TYPE, "wave-height", 6.0));
        final double distance = Math.max(10.0, config.getDouble(TYPE, "wave-distance", 22.0));
        final double push = Math.max(0.4, config.getDouble(TYPE, "push-strength", 1.05));
        final int slowTicks = Math.max(20, (int) Math.round(config.getDouble(TYPE, "slow-seconds", 3.5) * 20.0));
        final double dmgPerTick = Math.max(0.5, config.getDouble(TYPE, "damage", 5.0)) * starMult;
        final double density = config.getDouble(TYPE, "particle-density", 1.3);
        final float volume = (float) config.getDouble(TYPE, "sound-volume", 1.0);

        Vector fwd = caster.getLocation().getDirection().setY(0);
        if (fwd.lengthSquared() < 1e-4) fwd = new Vector(0, 0, 1);
        fwd.normalize();
        final Vector forward = fwd.clone();
        final Vector right = new Vector(-forward.getZ(), 0, forward.getX()).normalize();
        final Location origin = caster.getLocation().clone().add(forward.clone().multiply(2.0));

        final int cols = Math.min(13, Math.max(7, (int) Math.round(width / 1.35)));
        final int rows = Math.min(5, Math.max(3, (int) Math.round(height / 1.4)));
        final List<BlockDisplay> waveBlocks = new ArrayList<>();
        final List<double[]> layout = new ArrayList<>();

        for (int c = 0; c < cols; c++) {
            double sideOff = -width * 0.5 + (width * c) / (cols - 1);
            for (int r = 0; r < rows; r++) {
                double yFrac = r / (double) (rows - 1);
                double yOff = 0.5 + yFrac * (height - 0.8);
                double curveFwd = Math.sin(yFrac * Math.PI) * 1.15;
                Material mat = r == rows - 1 ? Material.SNOW_BLOCK : (r == rows - 2 ? Material.LIGHT_BLUE_STAINED_GLASS : Material.BLUE_STAINED_GLASS);
                Location loc = origin.clone().add(right.clone().multiply(sideOff)).add(forward.clone().multiply(curveFwd)).add(0, yOff, 0);
                float sx = 1.6f;
                float sy = 1.6f;
                float sz = 1.25f;
                BlockDisplay bd = world.spawn(loc, BlockDisplay.class, d -> {
                    d.setBlock(mat.createBlockData());
                    d.setPersistent(false);
                    d.setGravity(false);
                    d.setShadowRadius(0f);
                    d.setTeleportDuration(2);
                    d.setTransformation(new Transformation(
                            new Vector3f(-sx * 0.5f, -sy * 0.5f, -sz * 0.5f),
                            new AxisAngle4f(0f, 0f, 1f, 0f),
                            new Vector3f(sx, sy, sz),
                            new AxisAngle4f(0f, 0f, 1f, 0f)
                    ));
                });
                waveBlocks.add(bd);
                layout.add(new double[]{sideOff, yOff, curveFwd});
                trackedDisplays.add(bd);
            }
        }

        final Particle.DustOptions waveDust = new Particle.DustOptions(Color.fromRGB(2, 132, 199), 1.55f);
        final Particle.DustOptions foamDust = new Particle.DustOptions(Color.fromRGB(240, 249, 255), 1.4f);

        world.playSound(origin, Sound.ENTITY_RAVAGER_ROAR, volume * 0.9f, 0.72f);
        world.playSound(origin, Sound.ENTITY_GENERIC_SPLASH, volume * 1.5f, 0.55f);
        caster.sendActionBar(config.formatRaw("&9&l🌊 SÓNG THẦN! &fĐẩy trôi toàn bộ kẻ địch phía trước!"));

        new BukkitRunnable() {
            int tick = 0;
            final double speed = 0.85;
            final int maxTicks = (int) Math.ceil(distance / speed);

            @Override
            public void run() {
                tick++;
                double travel = tick * speed;
                Location front = origin.clone().add(forward.clone().multiply(travel));

                for (int i = 0; i < waveBlocks.size(); i++) {
                    BlockDisplay bd = waveBlocks.get(i);
                    if (!bd.isValid()) continue;
                    double[] lay = layout.get(i);
                    Location p = front.clone()
                            .add(right.clone().multiply(lay[0]))
                            .add(forward.clone().multiply(lay[2]))
                            .add(0, lay[1] + Math.sin(tick * 0.35 + lay[0] * 0.4) * 0.18, 0);
                    bd.teleport(p);
                }

                if (tick % 3 == 0) {
                    world.spawnParticle(Particle.DUST, front.clone().add(0, height * 0.85, 0), Math.max(8, (int) (14 * density)), width * 0.38, 0.6, 0.9, foamDust);
                    world.spawnParticle(Particle.DUST, front.clone().add(0, 1.5, 0), Math.max(8, (int) (12 * density)), width * 0.38, 1.2, 0.9, waveDust);
                }
                if (tick % 10 == 0) {
                    world.playSound(front, Sound.ENTITY_GENERIC_SPLASH, volume * 1.1f, 0.75f);
                }

                boolean doDmg = (tick % 6 == 0);
                double halfW = width * 0.52;
                for (Entity e : world.getNearbyEntities(front.clone().add(0, height * 0.4, 0), halfW + 1.5, height * 0.65, halfW + 1.5)) {
                    if (!(e instanceof LivingEntity target)) continue;
                    if (target.getUniqueId().equals(casterId) || target.isDead() || !target.isValid()) continue;
                    Vector rel = target.getLocation().toVector().subtract(front.toVector());
                    if (Math.abs(rel.dot(right)) > halfW || Math.abs(rel.dot(forward)) > 2.6) continue;
                    if (!protection.canDamageEntity(caster, target)) continue;

                    target.setVelocity(forward.clone().multiply(push).setY(0.32));
                    target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, slowTicks, 2, false, false, true));
                    target.addPotionEffect(new PotionEffect(PotionEffectType.MINING_FATIGUE, slowTicks, 1, false, false, false));
                    if (doDmg) {
                        target.damage(dmgPerTick, caster);
                    }
                }

                if (tick >= maxTicks) {
                    for (BlockDisplay bd : waveBlocks) {
                        if (bd != null && bd.isValid()) {
                            world.spawnParticle(Particle.CLOUD, bd.getLocation(), 2, 0.4, 0.3, 0.4, 0.06);
                            bd.remove();
                        }
                        trackedDisplays.remove(bd);
                    }
                    waveBlocks.clear();
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);

        return true;
    }
}
