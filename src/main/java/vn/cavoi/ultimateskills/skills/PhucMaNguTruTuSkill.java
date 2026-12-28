package vn.cavoi.ultimateskills.skills;

import vn.cavoi.ultimateskills.CaVoiUltimateSkills;
import vn.cavoi.ultimateskills.manager.ConfigManager;
import vn.cavoi.ultimateskills.manager.ProtectionManager;
import vn.cavoi.ultimateskills.model.SkillType;
import net.kyori.adventure.title.Title;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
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

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * 5. Phuc Ma Ngu Tru Tu (Malevolent Shrine):
 * - Thu an Diem Ma Thien (Enma-ten) + vong phap an do ruc truoc nguoi kich hoat.
 * - Dung ket gioi hinh qua cau do tham/den giong Vo Luong Khong Su, bat kha xam pham & hoan tra block goc.
 * - Hien len ngoi den/kham tho Phat giao bien dang ("temple") hoac khoi thit nhieu mat ("flesh") bang BlockDisplay.
 * - Chem lien hoan (Cleave & Dismantle) xuyen suot ket gioi voi lat chem trang-do-den day dac.
 */
public final class PhucMaNguTruTuSkill {
    private static final SkillType TYPE = SkillType.PHUC_MA_NGU_TRU_TU;

    private final CaVoiUltimateSkills plugin;
    private final ConfigManager config;
    private final ProtectionManager protection;
    private final Map<Location, BlockData> activeSnapshots = new HashMap<>();
    private final Random random = new Random();

    public PhucMaNguTruTuSkill(CaVoiUltimateSkills plugin, ConfigManager config, ProtectionManager protection) {
        this.plugin = plugin;
        this.config = config;
        this.protection = protection;
    }

    public boolean cast(Player caster, List<Entity> trackedDisplays) {
        Location center = caster.getLocation().getBlock().getLocation().add(0.5, 0.0, 0.5);
        World world = center.getWorld();
        if (world == null) {
            return false;
        }
        if (!protection.canUseSkillAt(caster, center)) {
            caster.sendMessage(config.formatMessage("protected-area", Map.of()));
            return false;
        }

        int radius = Math.max(6, Math.min(24, config.getInt(TYPE, "sphere-radius", 15)));
        int durationSeconds = Math.max(2, config.getInt(TYPE, "duration-seconds", 8));
        int slashIntervalTicks = Math.max(2, config.getInt(TYPE, "slash-interval-ticks", 6));
        final double starMult = config.getActiveStarMultiplier(caster.getUniqueId());
        double slashDamage = config.getDouble(TYPE, "slash-damage", 3.0) * starMult;
        int strengthLevel = Math.max(1, config.getInt(TYPE, "strength-level", 2));
        int slownessAmp = Math.max(0, config.getInt(TYPE, "slowness-amplifier", 4));
        String shrineStyle = config.getString(TYPE, "shrine-style", "temple").toLowerCase(Locale.ROOT);
        boolean restoreBlocks = config.getBoolean(TYPE, "restore-blocks-on-end", true);
        boolean unbreakable = config.getBoolean(TYPE, "unbreakable-while-active", true);
        double density = config.getDouble(TYPE, "particle-density", 1.35);
        float volume = (float) config.getDouble(TYPE, "sound-volume", 1.0);

        // Khong cho phep mo cung luc voi Vo Luong Khong Su hoac Phuc Ma Ngu Tru Tu khac
        final int buildTicks = 20; // Dung 1 giay: 0-8 ticks san duoi chan, 9-20 ticks cac vong cong vom
        final int floorBuildTicks = 8;
        final UUID domainToken = protection.tryAcquireDomain(caster, TYPE, (durationSeconds + 2L) * 1000L);
        if (domainToken == null) {
            ProtectionManager.ActiveDomain cur = protection.getActiveDomain();
            String owner = cur != null ? cur.ownerName() : "người chơi khác";
            String skillName = cur != null ? config.getSkillName(cur.skillType()) : "Lãnh Địa";
            String timeLeft = cur != null ? String.valueOf(cur.remainingSeconds()) : "?";
            caster.sendMessage(config.formatMessage("domain-active", Map.of(
                    "skill", skillName,
                    "owner", owner,
                    "time", timeLeft
            )));
            return false;
        }

        final UUID shieldToken = unbreakable
                ? protection.registerProtectedSphere(center, radius + 1.5, (durationSeconds + 2L) * 1000L)
                : null;

        // Tieu de Lanh Dia Khai Trien + Thu an Diem Ma Thien
        caster.showTitle(Title.title(
                config.formatRaw("&4&lPHỤC MA NGỰ TRÙ TỬ"),
                config.formatRaw("&cThủ ấn Diêm Ma Thiên · Lãnh địa khai triển"),
                Title.Times.times(Duration.ofMillis(200), Duration.ofMillis(1700), Duration.ofMillis(600))
        ));

        world.playSound(center, Sound.ENTITY_WITHER_SPAWN, volume * 0.85f, 0.55f);
        world.playSound(center, Sound.BLOCK_BELL_RESONATE, volume * 0.9f, 0.5f);

        // Chuan bi vat lieu ket gioi CRIMSON_NYLIUM (se xay theo 2 giai doan trong 1 giay)
        final Map<Location, BlockData> localSnapshot = new HashMap<>();
        final Material domainMat = config.getMaterial(TYPE, "domain-block", Material.CRIMSON_NYLIUM);
        final BlockData domainBlock = domainMat.createBlockData();
        final BlockData ribBlock = Material.RED_NETHER_BRICKS.createBlockData();
        final BlockData cornerBlock = Material.POLISHED_BLACKSTONE.createBlockData();

        final int cx = center.getBlockX();
        final int cy = center.getBlockY();
        final int cz = center.getBlockZ();
        final int minY = world.getMinHeight() + 1;
        final int maxY = world.getMaxHeight() - 2;
        final double outerSq = radius * radius;
        final double innerSq = (radius - 1.15) * (radius - 1.15);

        // Dung ngoi den / kham tho bien dang hoac khoi thit nhieu mat bang BlockDisplay
        Vector rawLookDir = caster.getLocation().getDirection().setY(0);
        if (rawLookDir.lengthSquared() < 0.01) {
            rawLookDir = new Vector(0, 0, 1);
        }
        final Vector lookDir = rawLookDir.normalize();
        final Vector rightDir = lookDir.clone().crossProduct(new Vector(0, 1, 0)).normalize();
        final float yawRad = (float) Math.atan2(-lookDir.getX(), lookDir.getZ());

        final Location shrineBase = center.clone().add(lookDir.clone().multiply(-3.2));
        final List<BlockDisplay> shrineDisplays = new ArrayList<>();
        final List<BlockDisplay> eyeDisplays = new ArrayList<>();
        final List<BlockDisplay> sealDisplays = new ArrayList<>();
        final Location chest = caster.getLocation().add(0, 1.35, 0).add(lookDir.clone().multiply(1.3));

        // Hieu ung thu an Diem Ma Thien truoc nguc nguoi choi
        final BlockDisplay sealCore = spawnShrinePart(world, chest, Material.REDSTONE_BLOCK, 0.45f, 0.45f, 0.12f, yawRad);
        final BlockDisplay sealLeft = spawnShrinePart(world, chest.clone().add(rightDir.clone().multiply(-0.42)), Material.OBSIDIAN, 0.25f, 0.72f, 0.25f, yawRad);
        final BlockDisplay sealRight = spawnShrinePart(world, chest.clone().add(rightDir.clone().multiply(0.42)), Material.OBSIDIAN, 0.25f, 0.72f, 0.25f, yawRad);
        sealDisplays.add(sealCore);
        sealDisplays.add(sealLeft);
        sealDisplays.add(sealRight);
        trackedDisplays.addAll(sealDisplays);

        // Ban than nhan Suc Manh II + Nhin Trong Bong Toi trong 1 phut (1200 ticks = 60 giay)
        caster.addPotionEffect(new PotionEffect(
                PotionEffectType.STRENGTH,
                1200,
                Math.max(1, strengthLevel - 1),
                false,
                true,
                true
        ));
        caster.addPotionEffect(new PotionEffect(
                PotionEffectType.NIGHT_VISION,
                1200,
                0,
                false,
                false,
                true
        ));

        final Particle.DustOptions redDust = new Particle.DustOptions(Color.fromRGB(239, 68, 68), 1.6f);
        final Particle.DustOptions darkDust = new Particle.DustOptions(Color.fromRGB(24, 10, 14), 1.9f);
        final Particle.DustOptions whiteSlash = new Particle.DustOptions(Color.fromRGB(255, 241, 242), 1.35f);
        final int totalTicks = buildTicks + durationSeconds * 20;

        new BukkitRunnable() {
            int tick = 0;
            int lastFloorRing = -1;
            int lastDomeY = -1;
            boolean shrineSpawned = false;

            @Override
            public void run() {
                tick++;

                // Giai doan 1 (ticks 1..8 = 0.0-0.4s): Trai san Crimson Nylium duoi chan nguoi choi
                if (tick <= floorBuildTicks) {
                    int fy = cy - 1;
                    if (fy >= minY && fy <= maxY) {
                        int targetR = Math.max(1, (int) Math.ceil((tick / (double) floorBuildTicks) * radius));
                        double prevSq = lastFloorRing < 0 ? -1.0 : lastFloorRing * lastFloorRing;
                        double targetSq = targetR * targetR;
                        for (int dx = -targetR; dx <= targetR; dx++) {
                            for (int dz = -targetR; dz <= targetR; dz++) {
                                double horizSq = dx * dx + dz * dz;
                                if (horizSq > outerSq || horizSq > targetSq || horizSq <= prevSq) continue;
                                boolean isRim = horizSq > innerSq - 2.0;
                                replaceIfAllowed(caster, world, cx + dx, fy, cz + dz, isRim ? cornerBlock : domainBlock, localSnapshot);
                            }
                        }
                        for (int a = 0; a < 20; a++) {
                            double ang = (Math.PI * 2.0 * a) / 20.0;
                            Location pLoc = new Location(world, center.getX() + Math.cos(ang) * targetR, cy + 0.15, center.getZ() + Math.sin(ang) * targetR);
                            world.spawnParticle(Particle.DUST, pLoc, 1, 0.1, 0.05, 0.1, redDust);
                        }
                        lastFloorRing = targetR;
                    }
                } else if (tick <= buildTicks) {
                    // Sau khi san xong thi dung kham tho va bat dau tao cac vong cong vom
                    if (!shrineSpawned) {
                        shrineSpawned = true;
                        if (shrineStyle.equals("flesh")) {
                            buildFleshAltar(world, shrineBase, lookDir, rightDir, yawRad, shrineDisplays, eyeDisplays);
                        } else {
                            buildDeformedTemple(world, shrineBase, lookDir, rightDir, yawRad, shrineDisplays, eyeDisplays);
                        }
                        trackedDisplays.addAll(shrineDisplays);
                        world.playSound(center, Sound.BLOCK_NETHER_BRICKS_PLACE, volume, 0.7f);
                    }

                    // Giai doan 2 (ticks 9..20 = 0.4-1.0s): Tao cac vong cong vom Crimson Nylium tu san di len
                    double domeP = (tick - floorBuildTicks) / (double) (buildTicks - floorBuildTicks);
                    int targetY = Math.min(radius, (int) Math.ceil(domeP * radius));
                    for (int dy = Math.max(0, lastDomeY + 1); dy <= targetY; dy++) {
                        int by = cy + dy;
                        if (by < minY || by > maxY) continue;
                        int dySq = dy * dy;
                        for (int dx = -radius; dx <= radius; dx++) {
                            for (int dz = -radius; dz <= radius; dz++) {
                                double distSq = dx * dx + dz * dz + dySq;
                                if (distSq < innerSq || distSq > outerSq) continue;
                                boolean isRib = (dx == 0 || dz == 0 || Math.abs(dx) == Math.abs(dz) || dy == 0);
                                replaceIfAllowed(caster, world, cx + dx, by, cz + dz, isRib ? ribBlock : domainBlock, localSnapshot);
                            }
                        }
                        double ringR = Math.sqrt(Math.max(0.0, outerSq - dySq));
                        int pts = Math.max(12, (int) (ringR * 2.2));
                        for (int a = 0; a < pts; a++) {
                            double ang = (Math.PI * 2.0 * a) / pts;
                            Location pLoc = new Location(world, center.getX() + Math.cos(ang) * ringR, by + 0.5, center.getZ() + Math.sin(ang) * ringR);
                            world.spawnParticle(Particle.DUST, pLoc, 1, 0.05, 0.05, 0.05, redDust);
                        }
                    }
                    lastDomeY = targetY;
                }

                // Bat ky ai vao lanh dia deu nhan hieu ung Nhin Trong Bong Toi (1 phut)
                if (tick % 5 == 0) {
                    for (Entity entity : world.getNearbyEntities(center, radius, radius * 0.75, radius)) {
                        if (!(entity instanceof LivingEntity living)) continue;
                        if (living.getLocation().distanceSquared(center) > outerSq) continue;
                        living.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 1200, 0, false, false, true));
                    }
                }

                // An chu Diem Ma Thien khep lai & tan bien sau 1.2s dau
                if (tick <= 24) {
                    double p = tick / 24.0;
                    double gap = (1.0 - Math.min(1.0, p * 1.5)) * 0.45;
                    Vector cDir = caster.isOnline() ? caster.getLocation().getDirection().setY(0) : lookDir;
                    if (cDir.lengthSquared() < 0.01) cDir = lookDir;
                    cDir.normalize();
                    Location c = caster.isOnline()
                            ? caster.getLocation().add(0, 1.35, 0).add(cDir.multiply(1.3))
                            : chest;
                    sealCore.teleport(c);
                    sealLeft.teleport(c.clone().add(rightDir.clone().multiply(-gap)));
                    sealRight.teleport(c.clone().add(rightDir.clone().multiply(gap)));
                    spawnSealRing(world, c, 0.9 + p * 0.7, redDust);
                } else if (tick == 25) {
                    for (BlockDisplay bd : sealDisplays) {
                        if (bd.isValid()) bd.remove();
                        trackedDisplays.remove(bd);
                    }
                    sealDisplays.clear();
                }

                // Nhip dap cho doi mat do tren kham tho bien dang
                if (tick % 4 == 0 && !eyeDisplays.isEmpty()) {
                    float pulse = 0.52f + (float) Math.sin(tick * 0.35) * 0.08f;
                    for (BlockDisplay eye : eyeDisplays) {
                        if (!eye.isValid()) continue;
                        eye.setTransformation(new Transformation(
                                new Vector3f(-pulse / 2f, -pulse / 2f, -pulse / 2f),
                                new Quaternionf().rotateY(yawRad),
                                new Vector3f(pulse, pulse, pulse),
                                new Quaternionf()
                        ));
                    }
                }

                // CHEM LIEN HOAN khap ket gioi (Cleave & Dismantle) - bat dau sau khi dung xong 1s
                if (tick >= buildTicks && (tick - buildTicks) % slashIntervalTicks == 0) {
                    int slashCount = Math.max(5, (int) (8 * density));
                    for (int i = 0; i < slashCount; i++) {
                        double ang = random.nextDouble() * Math.PI * 2.0;
                        double dist = Math.sqrt(random.nextDouble()) * (radius - 1.5);
                        double sy = 0.6 + random.nextDouble() * Math.min(9.0, radius * 0.6);
                        Location slashOrigin = center.clone().add(Math.cos(ang) * dist, sy, Math.sin(ang) * dist);
                        spawnSlashLine(world, slashOrigin, i % 3 == 0 ? whiteSlash : (i % 2 == 0 ? redDust : darkDust));
                    }

                    world.playSound(center, Sound.ENTITY_PLAYER_ATTACK_SWEEP, volume * 0.65f, 0.75f + random.nextFloat() * 0.6f);
                    if (tick % (slashIntervalTicks * 2) == 0) {
                        world.playSound(center, Sound.BLOCK_CHAIN_BREAK, volume * 0.55f, 0.7f);
                    }

                    for (Entity entity : world.getNearbyEntities(center, radius, radius * 0.75, radius)) {
                        if (!(entity instanceof LivingEntity living)) continue;
                        if (living.getUniqueId().equals(caster.getUniqueId())) continue;
                        if (living.getLocation().distanceSquared(center) > outerSq) continue;
                        if (!protection.canDamageEntity(caster, living)) continue;

                        if (slownessAmp > 0) {
                            living.addPotionEffect(new PotionEffect(
                                    PotionEffectType.SLOWNESS,
                                    slashIntervalTicks + 14,
                                    slownessAmp - 1,
                                    false,
                                    false,
                                    false
                            ));
                        }
                        living.damage(slashDamage, caster);
                        Location hitLoc = living.getLocation().add(0, 1.0, 0);
                        world.spawnParticle(Particle.SWEEP_ATTACK, hitLoc, 2, 0.35, 0.35, 0.35, 0);
                        world.spawnParticle(Particle.DUST, hitLoc, 5, 0.4, 0.5, 0.4, redDust);
                        spawnSlashLine(world, hitLoc, whiteSlash);
                    }
                }

                if (tick >= totalTicks) {
                    cleanupAll();
                    cancel();
                }
            }

            private void cleanupAll() {
                for (BlockDisplay bd : shrineDisplays) {
                    if (bd.isValid()) bd.remove();
                    trackedDisplays.remove(bd);
                }
                for (BlockDisplay bd : sealDisplays) {
                    if (bd.isValid()) bd.remove();
                    trackedDisplays.remove(bd);
                }
                if (restoreBlocks) {
                    restoreSnapshot(localSnapshot);
                }
                if (shieldToken != null) {
                    protection.unregisterProtectedSphere(shieldToken);
                }
                protection.releaseDomain(domainToken);
                world.playSound(center, Sound.BLOCK_END_PORTAL_FRAME_FILL, volume, 0.5f);
            }
        }.runTaskTimer(plugin, 1L, 1L);

        return true;
    }

    private void buildDeformedTemple(
            World world,
            Location base,
            Vector lookDir,
            Vector rightDir,
            float yawRad,
            List<BlockDisplay> all,
            List<BlockDisplay> eyes
    ) {
        // Be da den & do tham
        all.add(spawnShrinePart(world, base.clone().add(0, 0.6, 0), Material.POLISHED_BLACKSTONE_BRICKS, 5.2f, 1.2f, 4.4f, yawRad));
        all.add(spawnShrinePart(world, base.clone().add(0, 1.35, 0), Material.RED_NETHER_BRICKS, 4.2f, 0.45f, 3.6f, yawRad));

        // 4 cot kham tho do den
        double[] px = {-1.65, 1.65};
        double[] pz = {-1.25, 1.25};
        for (double x : px) {
            for (double z : pz) {
                Location col = base.clone().add(rightDir.clone().multiply(x)).add(lookDir.clone().multiply(z)).add(0, 3.2, 0);
                all.add(spawnShrinePart(world, col, Material.CRIMSON_HYPHAE, 0.68f, 3.8f, 0.68f, yawRad));
            }
        }

        // Mieng quy / loi kham tho phat sang do ruc
        Location maw = base.clone().add(lookDir.clone().multiply(0.5)).add(0, 2.75, 0);
        all.add(spawnShrinePart(world, maw, Material.NETHER_WART_BLOCK, 2.4f, 2.2f, 1.6f, yawRad));
        BlockDisplay coreGlow = spawnShrinePart(world, maw.clone().add(lookDir.clone().multiply(0.6)), Material.SHROOMLIGHT, 1.2f, 0.9f, 0.6f, yawRad);
        all.add(coreGlow);
        eyes.add(coreGlow);

        // Mai cong 2 tang kieu chua Phat giao bien dang + sung xuong
        all.add(spawnShrinePart(world, base.clone().add(0, 5.2, 0), Material.BLACKSTONE, 6.2f, 0.65f, 5.2f, yawRad));
        all.add(spawnShrinePart(world, base.clone().add(0, 5.9, 0), Material.RED_NETHER_BRICKS, 4.8f, 0.7f, 3.9f, yawRad));
        all.add(spawnShrinePart(world, base.clone().add(0, 6.65, 0), Material.BLACKSTONE, 3.4f, 0.65f, 2.8f, yawRad));
        all.add(spawnShrinePart(world, base.clone().add(0, 7.35, 0), Material.RED_NETHER_BRICKS, 1.6f, 0.85f, 1.6f, yawRad));

        // Sung / dau hoi xuong bien dang & mat do
        for (double side : new double[]{-1.0, 1.0}) {
            Location horn = base.clone().add(rightDir.clone().multiply(side * 3.1)).add(0, 5.75, 0);
            all.add(spawnShrinePart(world, horn, Material.BONE_BLOCK, 0.7f, 1.15f, 0.7f, yawRad + (float) (side * 0.35)));
            Location skullEye = base.clone().add(rightDir.clone().multiply(side * 1.15)).add(lookDir.clone().multiply(1.45)).add(0, 3.9, 0);
            BlockDisplay eye = spawnShrinePart(world, skullEye, Material.REDSTONE_BLOCK, 0.55f, 0.55f, 0.55f, yawRad);
            all.add(eye);
            eyes.add(eye);
        }
    }

    private void buildFleshAltar(
            World world,
            Location base,
            Vector lookDir,
            Vector rightDir,
            float yawRad,
            List<BlockDisplay> all,
            List<BlockDisplay> eyes
    ) {
        // Khoi thit nhieu mat (chua hoan chinh)
        all.add(spawnShrinePart(world, base.clone().add(0, 2.2, 0), Material.NETHER_WART_BLOCK, 3.8f, 3.6f, 3.2f, yawRad));
        all.add(spawnShrinePart(world, base.clone().add(0, 4.4, 0), Material.CRIMSON_NYLIUM, 2.8f, 2.2f, 2.6f, yawRad + 0.3f));
        all.add(spawnShrinePart(world, base.clone().add(0, 0.9, 0), Material.CRYING_OBSIDIAN, 4.6f, 1.2f, 4.0f, yawRad));

        double[][] eyeOffsets = {
                {-1.2, 2.2, 1.55}, {1.2, 2.4, 1.5}, {0.0, 3.1, 1.65},
                {-0.9, 4.1, 1.3}, {0.95, 4.35, 1.25}, {0.0, 5.1, 1.1},
                {-1.8, 3.2, 0.4}, {1.8, 3.0, 0.5}
        };
        for (int i = 0; i < eyeOffsets.length; i++) {
            double[] o = eyeOffsets[i];
            Location eLoc = base.clone()
                    .add(rightDir.clone().multiply(o[0]))
                    .add(lookDir.clone().multiply(o[2]))
                    .add(0, o[1], 0);
            Material mat = i % 2 == 0 ? Material.REDSTONE_BLOCK : Material.OCHRE_FROGLIGHT;
            BlockDisplay eye = spawnShrinePart(world, eLoc, mat, 0.55f, 0.55f, 0.55f, yawRad);
            all.add(eye);
            eyes.add(eye);
        }
    }

    private BlockDisplay spawnShrinePart(
            World world,
            Location loc,
            Material material,
            float sx,
            float sy,
            float sz,
            float yawRad
    ) {
        return world.spawn(loc, BlockDisplay.class, entity -> {
            entity.setBlock(material.createBlockData());
            entity.setBrightness(new Display.Brightness(15, 15));
            entity.setPersistent(false);
            entity.setTransformation(new Transformation(
                    new Vector3f(-sx / 2f, -sy / 2f, -sz / 2f),
                    new Quaternionf().rotateY(yawRad),
                    new Vector3f(sx, sy, sz),
                    new Quaternionf()
            ));
        });
    }

    private void spawnSlashLine(World world, Location center, Particle.DustOptions dust) {
        Vector dir = new Vector(
                random.nextDouble() - 0.5,
                (random.nextDouble() - 0.5) * 0.9,
                random.nextDouble() - 0.5
        ).normalize();
        double halfLen = 2.0 + random.nextDouble() * 1.6;
        for (double s = -halfLen; s <= halfLen; s += 0.55) {
            Location pt = center.clone().add(dir.clone().multiply(s));
            world.spawnParticle(Particle.DUST, pt, 1, 0, 0, 0, dust);
        }
    }

    private void spawnSealRing(World world, Location center, double r, Particle.DustOptions dust) {
        for (int i = 0; i < 12; i++) {
            double ang = (Math.PI * 2.0 * i) / 12.0;
            Location pt = center.clone().add(Math.cos(ang) * r, Math.sin(ang) * r, 0);
            world.spawnParticle(Particle.DUST, pt, 1, 0, 0, 0, dust);
        }
    }

    private void replaceIfAllowed(
            Player caster,
            World world,
            int x,
            int y,
            int z,
            BlockData newData,
            Map<Location, BlockData> localSnapshot
    ) {
        Block block = world.getBlockAt(x, y, z);
        Location loc = block.getLocation();
        if (activeSnapshots.containsKey(loc) || localSnapshot.containsKey(loc)) {
            return;
        }
        if (!protection.canUseSkillAt(caster, loc)) {
            return;
        }
        Material mat = block.getType();
        if (mat == Material.BEDROCK || mat == Material.BARRIER || mat == Material.END_PORTAL_FRAME) {
            return;
        }
        BlockData oldData = block.getBlockData().clone();
        localSnapshot.put(loc, oldData);
        activeSnapshots.put(loc, oldData);
        block.setBlockData(newData, false);
    }

    private void restoreSnapshot(Map<Location, BlockData> snapshot) {
        for (Map.Entry<Location, BlockData> entry : snapshot.entrySet()) {
            Location loc = entry.getKey();
            if (loc.getWorld() != null) {
                loc.getBlock().setBlockData(entry.getValue(), false);
            }
            activeSnapshots.remove(loc);
        }
        snapshot.clear();
    }

    public void restoreAllActiveDomains() {
        Map<Location, BlockData> copy = new HashMap<>(activeSnapshots);
        restoreSnapshot(copy);
        protection.clearActiveShields();
    }
}
