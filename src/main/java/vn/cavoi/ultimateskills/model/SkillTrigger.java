package vn.cavoi.ultimateskills.model;

import org.jetbrains.annotations.Nullable;

import java.text.Normalizer;
import java.util.Locale;

public enum SkillTrigger {
    RIGHT_CLICK("chuotphai", "CHUỘT PHẢI", "Chuột phải", false, false),
    LEFT_CLICK("chuottrai", "CHUỘT TRÁI", "Chuột trái", false, true),
    SNEAK_RIGHT("ngoichuotphai", "NGỒI + CHUỘT PHẢI", "Ngồi + Chuột phải", true, false),
    SNEAK_LEFT("ngoichuottrai", "NGỒI + CHUỘT TRÁI", "Ngồi + Chuột trái", true, true);

    private final String commandKey;
    private final String upperLabel;
    private final String displayLabel;
    private final boolean sneaking;
    private final boolean leftClick;

    SkillTrigger(String commandKey, String upperLabel, String displayLabel, boolean sneaking, boolean leftClick) {
        this.commandKey = commandKey;
        this.upperLabel = upperLabel;
        this.displayLabel = displayLabel;
        this.sneaking = sneaking;
        this.leftClick = leftClick;
    }

    public String getCommandKey() {
        return commandKey;
    }

    public String getUpperLabel() {
        return upperLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }

    public String getBadge() {
        return "〚 " + upperLabel + " 〛";
    }

    public boolean isSneaking() {
        return sneaking;
    }

    public boolean isLeftClick() {
        return leftClick;
    }

    public String getPdcIdKey() {
        return "cavoi_skill_" + commandKey + "_id";
    }

    public String getPdcStarKey() {
        return "cavoi_skill_" + commandKey + "_star";
    }

    public static SkillTrigger fromInteraction(boolean sneaking, boolean leftClick) {
        if (sneaking) {
            return leftClick ? SNEAK_LEFT : SNEAK_RIGHT;
        }
        return leftClick ? LEFT_CLICK : RIGHT_CLICK;
    }

    @Nullable
    public static SkillTrigger fromInput(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        String decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D');
        String normalized = decomposed.toLowerCase(Locale.ROOT)
                .replaceAll("[_\\s+\\-]+", "");
        return switch (normalized) {
            case "chuotphai", "right", "rightclick", "rc", "cp", "phai", "rclick" -> RIGHT_CLICK;
            case "chuottrai", "left", "leftclick", "lc", "ct", "trai", "lclick" -> LEFT_CLICK;
            case "ngoichuotphai", "ngoiphai", "shiftright", "shiftrightclick", "sneakright", "sneakrightclick", "sr", "ncp", "shiftcp" -> SNEAK_RIGHT;
            case "ngoichuottrai", "ngoitrai", "shiftleft", "shiftleftclick", "sneakleft", "sneakleftclick", "sl", "nct", "shiftct" -> SNEAK_LEFT;
            default -> null;
        };
    }
}
