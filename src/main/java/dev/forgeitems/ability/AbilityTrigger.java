package dev.forgeitems.ability;

public enum AbilityTrigger {
    RIGHT_CLICK("Chuột phải"),
    LEFT_CLICK("Chuột trái"),
    SHIFT_RIGHT_CLICK("Shift + Chuột phải"),
    SHIFT_LEFT_CLICK("Shift + Chuột trái"),
    ATTACK("Khi tấn công"),
    DAMAGED("Khi bị đánh"),
    KILL("Khi hạ gục"),
    SHOOT_BOW("Khi bắn cung"),
    EQUIP("Khi trang bị"),
    TIMER("Định kỳ"),
    SNEAK("Khi ngồi"),
    DROP_ITEM("Khi ném");

    private final String label;

    AbilityTrigger(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }

    public static AbilityTrigger fromString(String s) {
        if (s == null) return RIGHT_CLICK;
        try {
            return valueOf(s.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return RIGHT_CLICK;
        }
    }
}
