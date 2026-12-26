package vn.cavoi.ultimateskills.manager;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bao ve khu vuc spawn, WorldGuard, GriefPrevention
 * va he thong khien bat kha xam pham (khong ai pha duoc) khi ky nang dang kich hoat.
 */
public final class ProtectionManager {
    private record ActiveShield(Location center, double radiusSq, long expiresAt) {}

    private final ConfigManager config;
    private final Map<UUID, ActiveShield> activeShields = new ConcurrentHashMap<>();

    public ProtectionManager(ConfigManager config) {
        this.config = config;
    }

    /**
     * Dang ky 1 khu vuc hinh qua cau khong ai co the pha huy khi skill dang kich hoat.
     */
    public UUID registerProtectedSphere(Location center, double radius, long durationMillis) {
        UUID id = UUID.randomUUID();
        if (center != null && center.getWorld() != null) {
            activeShields.put(id, new ActiveShield(center.clone(), radius * radius, System.currentTimeMillis() + durationMillis));
        }
        return id;
    }

    public void unregisterProtectedSphere(UUID id) {
        if (id != null) {
            activeShields.remove(id);
        }
    }

    public void clearActiveShields() {
        activeShields.clear();
    }

    public boolean isProtectedByActiveSkill(Location loc) {
        if (loc == null || loc.getWorld() == null || activeShields.isEmpty()) {
            return false;
        }
        long now = System.currentTimeMillis();
        for (Map.Entry<UUID, ActiveShield> entry : activeShields.entrySet()) {
            ActiveShield shield = entry.getValue();
            if (shield.expiresAt() < now) {
                activeShields.remove(entry.getKey());
                continue;
            }
            if (shield.center().getWorld() == null || !shield.center().getWorld().equals(loc.getWorld())) {
                continue;
            }
            if (shield.center().distanceSquared(loc) <= shield.radiusSq()) {
                return true;
            }
        }
        return false;
    }

    public boolean canUseSkillAt(Player player, Location location) {
        if (location == null || location.getWorld() == null) {
            return false;
        }
        World world = location.getWorld();

        if (config.getBlockedWorlds().contains(world.getName())) {
            return false;
        }

        if (player.hasPermission("cavoi.bypass.protection")) {
            return true;
        }

        if (config.isProtectSpawn()) {
            int radius = config.getSpawnProtectionRadius();
            if (radius > 0) {
                Location spawn = world.getSpawnLocation();
                double dx = location.getX() - spawn.getX();
                double dz = location.getZ() - spawn.getZ();
                if ((dx * dx + dz * dz) <= (radius * radius)) {
                    return false;
                }
            }
        }

        if (config.isRespectWorldGuard() && !isAllowedByWorldGuard(player, location)) {
            return false;
        }

        if (config.isRespectGriefPrevention() && !isAllowedByGriefPrevention(player, location)) {
            return false;
        }

        return true;
    }

    public boolean canModifyBlock(Player player, Location location) {
        return canUseSkillAt(player, location);
    }

    public boolean canDamageEntity(Player caster, Entity target) {
        if (target.equals(caster)) {
            return false;
        }
        if (target instanceof Player && !config.isAllowPvP()) {
            return false;
        }
        return canUseSkillAt(caster, target.getLocation());
    }

    private boolean isAllowedByWorldGuard(Player player, Location loc) {
        if (!Bukkit.getPluginManager().isPluginEnabled("WorldGuard")) {
            return true;
        }
        try {
            Class<?> wgClass = Class.forName("com.sk89q.worldguard.WorldGuard");
            Object wgInstance = wgClass.getMethod("getInstance").invoke(null);
            Object platform = wgClass.getMethod("getPlatform").invoke(wgInstance);
            Object container = platform.getClass().getMethod("getRegionContainer").invoke(platform);
            Object query = container.getClass().getMethod("createQuery").invoke(container);

            Class<?> bukkitAdapter = Class.forName("com.sk89q.worldedit.bukkit.BukkitAdapter");
            Object weLoc = bukkitAdapter.getMethod("adapt", Location.class).invoke(null, loc);

            Class<?> wgBukkitPlugin = Class.forName("com.sk89q.worldguard.bukkit.WorldGuardPlugin");
            Object wgPlugin = wgBukkitPlugin.getMethod("inst").invoke(null);
            Object localPlayer = wgBukkitPlugin.getMethod("wrapPlayer", Player.class).invoke(wgPlugin, player);

            Class<?> flagsClass = Class.forName("com.sk89q.worldguard.protection.flags.Flags");
            Object pvpFlag = flagsClass.getField("PVP").get(null);
            Object buildFlag = flagsClass.getField("BUILD").get(null);

            Class<?> stateFlagClass = Class.forName("com.sk89q.worldguard.protection.flags.StateFlag");
            Class<?> localPlayerClass = Class.forName("com.sk89q.worldguard.LocalPlayer");
            Class<?> weLocClass = Class.forName("com.sk89q.worldedit.util.Location");

            Method testState = query.getClass().getMethod("testState", weLocClass, localPlayerClass,
                    java.lang.reflect.Array.newInstance(stateFlagClass, 0).getClass());

            Object buildArray = java.lang.reflect.Array.newInstance(stateFlagClass, 1);
            java.lang.reflect.Array.set(buildArray, 0, buildFlag);
            boolean canBuild = (boolean) testState.invoke(query, weLoc, localPlayer, buildArray);

            Object pvpArray = java.lang.reflect.Array.newInstance(stateFlagClass, 1);
            java.lang.reflect.Array.set(pvpArray, 0, pvpFlag);
            boolean canPvp = (boolean) testState.invoke(query, weLoc, localPlayer, pvpArray);

            return canBuild || canPvp;
        } catch (Throwable ignored) {
            return true;
        }
    }

    private boolean isAllowedByGriefPrevention(Player player, Location loc) {
        if (!Bukkit.getPluginManager().isPluginEnabled("GriefPrevention")) {
            return true;
        }
        try {
            Class<?> gpClass = Class.forName("me.ryanhamshire.GriefPrevention.GriefPrevention");
            Object gpInstance = gpClass.getField("instance").get(null);
            Object dataStore = gpClass.getField("dataStore").get(gpInstance);
            Method getClaimAt = dataStore.getClass().getMethod("getClaimAt", Location.class, boolean.class,
                    Class.forName("me.ryanhamshire.GriefPrevention.Claim"));
            Object claim = getClaimAt.invoke(dataStore, loc, false, null);
            if (claim == null) {
                return true;
            }
            Method allowBuild = claim.getClass().getMethod("allowBuild", Player.class, org.bukkit.Material.class);
            Object denial = allowBuild.invoke(claim, player, org.bukkit.Material.STONE);
            return denial == null;
        } catch (Throwable ignored) {
            return true;
        }
    }
}
