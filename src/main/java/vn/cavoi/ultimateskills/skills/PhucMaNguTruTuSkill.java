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
        // 1. Be da bac thang 3 lop (Phuc Ma Ngu Tru Tu)
        all.add(spawnShrinePart(world, base.clone().add(0, 0.45, 0), Material.POLISHED_BLACKSTONE_BRICKS, 7.2f, 0.9f, 5.8f, yawRad));
        all.add(spawnShrinePart(world, base.clone().add(0, 1.15, 0), Material.BLACKSTONE, 5.8f, 0.55f, 4.6f, yawRad));
        all.add(spawnShrinePart(world, base.clone().add(0, 1.58, 0), Material.RED_NETHER_BRICKS, 4.6f, 0.42f, 3.7f, yawRad));

        // 2. Vanh dau lau / xuong trang quanh chan be
        double[][] skullOffsets = {
                {-2.8, 1.05, 2.35}, {-1.6, 1.05, 2.55}, {0.0, 1.05, 2.6}, {1.6, 1.05, 2.55}, {2.8, 1.05, 2.35},
                {-3.15, 1.05, 1.1}, {-3.15, 1.05, -0.5}, {-2.8, 1.05, -2.1},
                {3.15, 1.05, 1.1}, {3.15, 1.05, -0.5}, {2.8, 1.05, -2.1},
                {-1.3, 1.05, -2.45}, {0.0, 1.05, -2.5}, {1.3, 1.05, -2.45},
                // Dong xuong o 4 goc be
                {-2.4, 1.58, 1.85}, {2.4, 1.58, 1.85}, {-2.4, 1.58, -1.75}, {2.4, 1.58, -1.75}
        };
        for (int i = 0; i < skullOffsets.length; i++) {
            double[] s = skullOffsets[i];
            Location skullLoc = base.clone()
                    .add(rightDir.clone().multiply(s[0]))
                    .add(lookDir.clone().multiply(s[2]))
                    .add(0, s[1], 0);
            float tilt = (i % 2 == 0 ? 0.14f : -0.14f);
            all.add(spawnShrinePartRot(world, skullLoc, Material.BONE_BLOCK, 0.56f, 0.56f, 0.56f, yawRad + tilt, 0.08f, tilt * 0.5f));
        }

        // 3. 4 cot do tham mo rong tao khong gian thong thoang + chan/dau cot den
        double[] px = {-1.85, 1.85};
        double[] pz = {-1.35, 1.35};
        for (double x : px) {
            for (double z : pz) {
                Location colBase = base.clone().add(rightDir.clone().multiply(x)).add(lookDir.clone().multiply(z));
                all.add(spawnShrinePart(world, colBase.clone().add(0, 1.98, 0), Material.POLISHED_BLACKSTONE_BRICKS, 0.86f, 0.42f, 0.86f, yawRad));
                all.add(spawnShrinePart(world, colBase.clone().add(0, 3.65, 0), Material.CRIMSON_HYPHAE, 0.62f, 3.1f, 0.62f, yawRad));
                all.add(spawnShrinePart(world, colBase.clone().add(0, 5.05, 0), Material.POLISHED_BLACKSTONE_BRICKS, 0.84f, 0.36f, 0.84f, yawRad));
            }
        }
        // Thanh xa ngang truoc & sau
        all.add(spawnShrinePart(world, base.clone().add(lookDir.clone().multiply(1.35)).add(0, 4.95, 0), Material.RED_NETHER_BRICKS, 4.5f, 0.42f, 0.48f, yawRad));
        all.add(spawnShrinePart(world, base.clone().add(lookDir.clone().multiply(-1.35)).add(0, 4.95, 0), Material.RED_NETHER_BRICKS, 4.5f, 0.42f, 0.48f, yawRad));

        // 4. Mieng quy khong lo ha rong o giua kham tho
        Location mawCenter = base.clone().add(lookDir.clone().multiply(0.18)).add(0, 3.1, 0);
        // Hong den sau tham
        all.add(spawnShrinePart(world, mawCenter.clone().add(lookDir.clone().multiply(-0.25)), Material.BLACK_CONCRETE, 2.75f, 2.35f, 1.15f, yawRad));
        // Loi do phat sang ben trong hong
        BlockDisplay coreGlow = spawnShrinePart(world, mawCenter.clone().add(lookDir.clone().multiply(0.18)), Material.REDSTONE_BLOCK, 1.25f, 0.82f, 0.42f, yawRad);
        all.add(coreGlow);
        eyes.add(coreGlow);
        // Vanh moi / nuou do tham tren & duoi & 2 ben ma
        all.add(spawnShrinePart(world, mawCenter.clone().add(lookDir.clone().multiply(0.45)).add(0, 1.12, 0), Material.RED_NETHER_BRICKS, 2.95f, 0.42f, 0.68f, yawRad));
        all.add(spawnShrinePart(world, mawCenter.clone().add(lookDir.clone().multiply(0.45)).add(0, -1.08, 0), Material.RED_NETHER_BRICKS, 2.85f, 0.4f, 0.65f, yawRad));
        for (double side : new double[]{-1.0, 1.0}) {
            Location cheek = mawCenter.clone().add(rightDir.clone().multiply(side * 1.38)).add(lookDir.clone().multiply(0.35));
            all.add(spawnShrinePart(world, cheek, Material.RED_NETHER_BRICKS, 0.42f, 2.25f, 0.68f, yawRad));
        }
        // Rang nanh sac nhon tren & duoi (QUARTZ_BLOCK)
        double[] fangXs = {-0.95, -0.48, 0.0, 0.48, 0.95};
        for (int i = 0; i < fangXs.length; i++) {
            float fx = (float) fangXs[i];
            float fHeight = (i == 0 || i == 4) ? 0.68f : 0.46f;
            Location upperFang = mawCenter.clone()
                    .add(rightDir.clone().multiply(fx))
                    .add(lookDir.clone().multiply(0.55))
                    .add(0, 0.92 - fHeight * 0.45, 0);
            Location lowerFang = mawCenter.clone()
                    .add(rightDir.clone().multiply(fx))
                    .add(lookDir.clone().multiply(0.55))
                    .add(0, -0.88 + fHeight * 0.45, 0);
            all.add(spawnShrinePart(world, upperFang, Material.QUARTZ_BLOCK, 0.24f, fHeight, 0.28f, yawRad));
            all.add(spawnShrinePart(world, lowerFang, Material.QUARTZ_BLOCK, 0.24f, fHeight, 0.28f, yawRad));
        }
        // Cap mat quy do ruc xech len duoi may den
        for (double side : new double[]{-1.0, 1.0}) {
            Location eyeLoc = mawCenter.clone()
                    .add(rightDir.clone().multiply(side * 0.95))
                    .add(lookDir.clone().multiply(0.62))
                    .add(0, 1.55, 0);
            BlockDisplay eye = spawnShrinePartRot(world, eyeLoc, Material.REDSTONE_BLOCK, 0.62f, 0.34f, 0.32f, yawRad, 0f, (float) (-side * 0.26));
            all.add(eye);
            eyes.add(eye);
        }

        // 5. Mai pagoda 2 tang CONG VUT (ngoi den xam DEEPSLATE_TILES + vien do RED_NETHER_BRICKS)
        // --- Tang 1 ---
        all.add(spawnShrinePart(world, base.clone().add(0, 5.25, 0), Material.RED_NETHER_BRICKS, 5.6f, 0.34f, 4.4f, yawRad));
        all.add(spawnShrinePart(world, base.clone().add(0, 5.65, 0), Material.DEEPSLATE_TILES, 5.2f, 0.42f, 4.0f, yawRad));
        // 4 mai doc tang 1 nghieng xuong ra ngoai
        all.add(spawnShrinePartRot(world, base.clone().add(lookDir.clone().multiply(2.05)).add(0, 5.45, 0), Material.DEEPSLATE_TILES, 6.2f, 0.32f, 1.9f, yawRad, 0.42f, 0f));
        all.add(spawnShrinePartRot(world, base.clone().add(lookDir.clone().multiply(-2.05)).add(0, 5.45, 0), Material.DEEPSLATE_TILES, 6.2f, 0.32f, 1.9f, yawRad, -0.42f, 0f));
        all.add(spawnShrinePartRot(world, base.clone().add(rightDir.clone().multiply(2.55)).add(0, 5.45, 0), Material.DEEPSLATE_TILES, 1.85f, 0.32f, 5.2f, yawRad, 0f, -0.42f));
        all.add(spawnShrinePartRot(world, base.clone().add(rightDir.clone().multiply(-2.55)).add(0, 5.45, 0), Material.DEEPSLATE_TILES, 1.85f, 0.32f, 5.2f, yawRad, 0f, 0.42f));
        // 4 goc mai tang 1 hat cong len + dau xuong
        for (double sx : new double[]{-1.0, 1.0}) {
            for (double sz : new double[]{-1.0, 1.0}) {
                Location eave = base.clone()
                        .add(rightDir.clone().multiply(sx * 3.45))
                        .add(lookDir.clone().multiply(sz * 2.8))
                        .add(0, 5.55, 0);
                all.add(spawnShrinePartRot(world, eave, Material.POLISHED_BLACKSTONE_BRICKS, 1.45f, 0.3f, 1.15f, yawRad, (float) (-sz * 0.35), (float) (sx * 0.35)));
                Location tip = eave.clone()
                        .add(rightDir.clone().multiply(sx * 0.55))
                        .add(lookDir.clone().multiply(sz * 0.45))
                        .add(0, 0.45, 0);
                all.add(spawnShrinePartRot(world, tip, Material.BONE_BLOCK, 0.42f, 0.95f, 0.42f, yawRad, (float) (-sz * 0.45), (float) (sx * 0.45)));
            }
        }

        // --- Tang 2 (co den + mai cong tren) ---
        all.add(spawnShrinePart(world, base.clone().add(0, 6.28, 0), Material.CRIMSON_HYPHAE, 3.6f, 0.9f, 2.7f, yawRad));
        all.add(spawnShrinePart(world, base.clone().add(0, 6.72, 0), Material.RED_NETHER_BRICKS, 4.1f, 0.32f, 3.1f, yawRad));
        // 4 mai doc tang 2
        all.add(spawnShrinePartRot(world, base.clone().add(lookDir.clone().multiply(1.45)).add(0, 7.12, 0), Material.DEEPSLATE_TILES, 4.6f, 0.32f, 1.65f, yawRad, 0.52f, 0f));
        all.add(spawnShrinePartRot(world, base.clone().add(lookDir.clone().multiply(-1.45)).add(0, 7.12, 0), Material.DEEPSLATE_TILES, 4.6f, 0.32f, 1.65f, yawRad, -0.52f, 0f));
        all.add(spawnShrinePartRot(world, base.clone().add(rightDir.clone().multiply(1.95)).add(0, 7.05, 0), Material.DEEPSLATE_TILES, 1.45f, 0.32f, 3.4f, yawRad, 0f, -0.46f));
        all.add(spawnShrinePartRot(world, base.clone().add(rightDir.clone().multiply(-1.95)).add(0, 7.05, 0), Material.DEEPSLATE_TILES, 1.45f, 0.32f, 3.4f, yawRad, 0f, 0.46f));
        // 4 goc mai tang 2 hat cong len
        for (double sx : new double[]{-1.0, 1.0}) {
            for (double sz : new double[]{-1.0, 1.0}) {
                Location eave2 = base.clone()
                        .add(rightDir.clone().multiply(sx * 2.55))
                        .add(lookDir.clone().multiply(sz * 2.0))
                        .add(0, 7.08, 0);
                all.add(spawnShrinePartRot(world, eave2, Material.POLISHED_BLACKSTONE_BRICKS, 1.15f, 0.28f, 0.9f, yawRad, (float) (-sz * 0.4), (float) (sx * 0.4)));
            }
        }

        // 6. Song noc cong + sung xuong 2 dau + thap dinh
        all.add(spawnShrinePart(world, base.clone().add(0, 7.72, 0), Material.POLISHED_BLACKSTONE_BRICKS, 4.2f, 0.44f, 0.62f, yawRad));
        all.add(spawnShrinePart(world, base.clone().add(0, 8.12, 0), Material.RED_NETHER_BRICKS, 3.2f, 0.26f, 0.42f, yawRad));
        for (double side : new double[]{-1.0, 1.0}) {
            Location ridgeHorn = base.clone().add(rightDir.clone().multiply(side * 2.2)).add(0, 8.18, 0);
            all.add(spawnShrinePartRot(world, ridgeHorn, Material.BONE_BLOCK, 0.48f, 1.18f, 0.48f, yawRad, 0f, (float) (-side * 0.45)));
        }
        all.add(spawnShrinePart(world, base.clone().add(0, 8.85, 0), Material.RED_NETHER_BRICKS, 0.62f, 1.35f, 0.62f, yawRad));
        all.add(spawnShrinePart(world, base.clone().add(0, 9.65, 0), Material.BONE_BLOCK, 0.36f, 0.65f, 0.36f, yawRad));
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
        return spawnShrinePartRot(world, loc, material, sx, sy, sz, yawRad, 0f, 0f);
    }

    private BlockDisplay spawnShrinePartRot(
            World world,
            Location loc,
            Material material,
            float sx,
            float sy,
            float sz,
            float yawRad,
            float pitchRad,
            float rollRad
    ) {
        return world.spawn(loc, BlockDisplay.class, entity -> {
            entity.setBlock(material.createBlockData());
            entity.setBrightness(new Display.Brightness(15, 15));
            entity.setPersistent(false);
            Quaternionf rot = new Quaternionf().rotateY(yawRad).rotateX(pitchRad).rotateZ(rollRad);
            Vector3f halfOffset = new Vector3f(-sx / 2f, -sy / 2f, -sz / 2f);
            rot.transform(halfOffset);
            entity.setTransformation(new Transformation(
                    halfOffset,
                    rot,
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
