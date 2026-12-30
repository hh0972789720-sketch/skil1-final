package dev.forgeitems.ability;

import java.util.Map;

public record AbilityEntry(String abilityId, AbilityTrigger trigger, Map<String, Double> modifiers) {

    public double get(String key, double fallback) {
        return modifiers.getOrDefault(key, fallback);
    }
}
