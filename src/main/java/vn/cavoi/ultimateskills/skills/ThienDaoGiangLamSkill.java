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
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;

/**
 * 2. Thien Dao Giang Lam:
 * - Gan vao bat ky vu khi/kiem nao bang /skill thiendao.
 * - Chuot phai de trieu hoi kiem vang khong lo tren troi.
 * - Mui kiem CAM THANG DUNG XUONG DAT (khong nam ngang).
 * - Pham vi 30 block, ban kinh sat thuong 5 block, Cooldown mac dinh 40 giay.
 */
public final class ThienDaoGiangLamSkill {
    private static final SkillType TYPE = SkillType.THIEN_DAO_GIANG_LAM;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;

    public ThienDaoGiangLamSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        double maxRange = config.getDouble(TYPE, "max-range", 30.0);
        double damageRadius = config.getDouble(TYPE, "damage-radius", 5.0);
        final double starMult = config.getActiveStarMultiplier(caster.getUniqueId());
        double damage = config.getDouble(TYPE, "damage", 18.0) * starMult;
        float scale = (float) config.getDouble(TYPE, "sword-scale", 7.5);
        double spawnHeight = config.getDouble(TYPE, "spawn-height", 22.0);
        double fallSpeed = config.getDouble(TYPE, "fall-speed", 38.0);
        double density = config.getDouble(TYPE, "particle-density", 1.2);
        float volume = (float) config.getDouble(TYPE, "sound-volume", 1.0);

        Location targetLoc = resolveLookLocation(caster, maxRange);
        if (!protection.canUseSkillAt(caster, targetLoc)) {
            caster.sendMessage(config.formatMessage("protected-area", Map.of()));
            return false;
        }

        World world = targetLoc.getWorld();
        Location skyLoc = targetLoc.clone().add(0, spawnHeight, 0);

        // Dung 2 mat kiem vang cheo nhau 90 do de nhin goc nao cung thay thanh kiem 3D cam thang dung xuong dat.
        // Trong ItemDisplayTransform.FIXED, mui GOLDEN_SWORD nam o goc tren-trai (+135 do),
        // nen rotateZ(+135 do) dua mui kiem chuc thang xuong truc -Y va chuoi kiem huong len +Y.
        ItemDisplay swordPlaneA = spawnVerticalGoldenSword(world, skyLoc, scale, 0f);
        ItemDisplay swordPlaneB = spawnVerticalGoldenSword(world, skyLoc, scale, 90f);
        trackedDisplays.add(swordPlaneA);
        trackedDisplays.add(swordPlaneB);

        world.playSound(targetLoc, Sound.BLOCK_BELL_RESONATE, volume, 0.7f);
        world.playSound(skyLoc, Sound.ITEM_TRIDENT_THUNDER, volume, 0.85f);

        Particle.DustOptions goldDust = new Particle.DustOptions(Color.fromRGB(245, 158, 11), 1.6f);
        double fallPerTick = fallSpeed / 20.0;
        // Chieu sau cam mui kiem xuong mat dat de trong nhu thanh kiem khong lo cam chat xuong nen
        double plantedY = targetLoc.getY() + (scale * 0.28);

        new BukkitRunnable() {
            int tick = 0;
            boolean impacted = false;
            int lingerTicks = 0;
            double currentY = skyLoc.getY();

            @Override
            public void run() {
                tick++;
                if (!swordPlaneA.isValid() && !swordPlaneB.isValid()) {
                    cleanup();
                    cancel();
                    return;
                }

                if (tick % 2 == 0 && !impacted) {
                    int points = Math.max(18, (int) (28 * density));
                    for (int i = 0; i < points; i++) {
                        double a = (Math.PI * 2.0 * i) / points + tick * 0.08;
                        Location p = targetLoc.clone().add(
                                Math.cos(a) * damageRadius,
                                0.15,
                                Math.sin(a) * damageRadius
                        );
                        world.spawnParticle(Particle.DUST, p, 1, 0, 0, 0, goldDust);
                    }
                }

                if (tick <= 14) {
                    world.spawnParticle(Particle.END_ROD, skyLoc, Math.max(2, (int) (6 * density)), 1.5, 2.0, 1.5, 0.05);
                    return;
                }

                if (!impacted) {
                    currentY -= fallPerTick;
                    if (currentY <= plantedY) {
                        currentY = plantedY;
                        impacted = true;
                        triggerImpact(world, caster, targetLoc, damageRadius, damage, density, volume, goldDust);
                    }
                    Location nextLoc = new Location(world, targetLoc.getX(), currentY, targetLoc.getZ());
                    if (swordPlaneA.isValid()) swordPlaneA.teleport(nextLoc);
                    if (swordPlaneB.isValid()) swordPlaneB.teleport(nextLoc);
                    world.spawnParticle(Particle.FLAME, nextLoc, Math.max(2, (int) (6 * density)), 0.5, 1.5, 0.5, 0.04);
                } else {
                    lingerTicks++;
                    if (lingerTicks >= 36) {
                        world.spawnParticle(Particle.CLOUD, targetLoc.clone().add(0, 1.5, 0), 12, 1.2, 1.5, 1.2, 0.04);
                        cleanup();
                        cancel();
                    }
                }
            }

            private void cleanup() {
                if (swordPlaneA.isValid()) swordPlaneA.remove();
                if (swordPlaneB.isValid()) swordPlaneB.remove();
                trackedDisplays.remove(swordPlaneA);
                trackedDisplays.remove(swordPlaneB);
            }
        }.runTaskTimer(plugin, 1L, 1L);

        return true;
    }

    private ItemDisplay spawnVerticalGoldenSword(World world, Location loc, float scale, float yawDeg) {
        return world.spawn(loc, ItemDisplay.class, entity -> {
            entity.setItemStack(new ItemStack(Material.GOLDEN_SWORD));
            entity.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            entity.setBillboard(Display.Billboard.FIXED);
            entity.setBrightness(new Display.Brightness(15, 15));
            entity.setPersistent(false);
            Quaternionf leftRot = new Quaternionf()
                    .rotateY((float) Math.toRadians(yawDeg))
                    .rotateZ((float) Math.toRadians(135.0));
            entity.setTransformation(new Transformation(
                    new Vector3f(0f, 0f, 0f),
                    leftRot,
                    new Vector3f(scale, scale, scale),
                    new Quaternionf()
            ));
        });
    }

    private void triggerImpact(
            World world,
            Player caster,
            Location center,
            double radius,
            double damage,
            double density,
            float volume,
            Particle.DustOptions goldDust
    ) {
        world.playSound(center, Sound.ENTITY_GENERIC_EXPLODE, volume, 0.65f);
        world.playSound(center, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, volume * 0.85f, 0.9f);
        world.spawnParticle(Particle.EXPLOSION_EMITTER, center.clone().add(0, 1, 0), 2, 0.5, 0.5, 0.5, 0);

        int ringPoints = Math.max(28, (int) (42 * density));
        for (int i = 0; i < ringPoints; i++) {
            double a = (Math.PI * 2.0 * i) / ringPoints;
            Location p = center.clone().add(Math.cos(a) * radius, 0.35, Math.sin(a) * radius);
            world.spawnParticle(Particle.DUST, p, 2, 0.1, 0.2, 0.1, goldDust);
            world.spawnParticle(Particle.END_ROD, p, 1, 0.05, 0.4, 0.05, 0.1);
        }

        for (Entity entity : world.getNearbyEntities(center, radius, radius + 2.0, radius)) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (!protection.canDamageEntity(caster, living)) continue;

            living.damage(damage, caster);
            Vector knock = living.getLocation().toVector().subtract(center.toVector());
            if (knock.lengthSquared() < 0.01) {
                knock = new Vector(0, 0.6, 0);
            } else {
                knock.normalize().multiply(0.9).setY(0.55);
            }
            living.setVelocity(knock);
        }
    }

    private Location resolveLookLocation(Player caster, double maxRange) {
        RayTraceResult ray = caster.rayTraceBlocks(maxRange);
        if (ray != null && ray.getHitPosition() != null) {
            return ray.getHitPosition().toLocation(caster.getWorld());
        }
        return caster.getEyeLocation().add(caster.getLocation().getDirection().normalize().multiply(maxRange));
    }
}
