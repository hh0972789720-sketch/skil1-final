package dev.forgeitems.util;

import java.util.concurrent.ThreadLocalRandom;

public record RangeValue(double min, double max) {

    public static RangeValue parse(String raw) {
        if (raw == null || raw.isBlank()) return new RangeValue(0, 0);
        String trimmed = raw.trim();
        if (trimmed.contains("-") && !trimmed.startsWith("-")) {
            String[] parts = trimmed.split("-");
            if (parts.length == 2) {
                try {
                    double a = Double.parseDouble(parts[0].trim());
                    double b = Double.parseDouble(parts[1].trim());
                    return new RangeValue(Math.min(a, b), Math.max(a, b));
                } catch (NumberFormatException ignored) {}
            }
        }
        try {
            double v = Double.parseDouble(trimmed);
            return new RangeValue(v, v);
        } catch (NumberFormatException e) {
            return new RangeValue(0, 0);
        }
    }

    public double roll() {
        if (min >= max) return min;
        double val = ThreadLocalRandom.current().nextDouble(min, max);
        return Math.round(val * 10.0) / 10.0;
    }

    public boolean isFlat() {
        return Math.abs(max - min) < 0.0001;
    }
}
