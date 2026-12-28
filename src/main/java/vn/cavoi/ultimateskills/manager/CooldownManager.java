package vn.cavoi.ultimateskills.manager;

import vn.cavoi.ultimateskills.model.SkillType;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class CooldownManager {
    private final Map<UUID, Map<SkillType, Long>> cooldowns = new HashMap<>();

    public void setCooldown(UUID playerId, SkillType skill, double seconds) {
        if (seconds <= 0) {
            return;
        }
        long expiresAt = System.currentTimeMillis() + (long) (seconds * 1000L);
        cooldowns.computeIfAbsent(playerId, id -> new EnumMap<>(SkillType.class))
                .put(skill, expiresAt);
    }

    public double getRemainingSeconds(UUID playerId, SkillType skill) {
        Map<SkillType, Long> playerMap = cooldowns.get(playerId);
        if (playerMap == null) {
            return 0.0;
        }
        Long expiresAt = playerMap.get(skill);
        if (expiresAt == null) {
            return 0.0;
        }
        long diff = expiresAt - System.currentTimeMillis();
        if (diff <= 0) {
            playerMap.remove(skill);
            return 0.0;
        }
        return Math.ceil(diff / 100.0) / 10.0;
    }

    public boolean isOnCooldown(UUID playerId, SkillType skill) {
        return getRemainingSeconds(playerId, skill) > 0.0;
    }

    public void reduceCooldown(UUID playerId, SkillType skill, double seconds) {
        if (seconds <= 0) {
            return;
        }
        Map<SkillType, Long> playerMap = cooldowns.get(playerId);
        if (playerMap == null) {
            return;
        }
        Long expiresAt = playerMap.get(skill);
        if (expiresAt == null) {
            return;
        }
        long next = expiresAt - (long) (seconds * 1000L);
        if (next <= System.currentTimeMillis()) {
            playerMap.remove(skill);
        } else {
            playerMap.put(skill, next);
        }
    }

    public void clearPlayer(UUID playerId) {
        cooldowns.remove(playerId);
    }

    public void clearAll() {
        cooldowns.clear();
    }
}
