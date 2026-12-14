package com.exam.model;

/**
 * 考试模式：纯选择题模式，或选择题 + 填空题混合模式。
 */
public enum ExamMode {
    CHOICE_ONLY("选择题模式"),
    MIXED("混合模式");

    private final String label;

    ExamMode(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }

    public static ExamMode fromName(String name) {
        if (name != null) {
            for (ExamMode mode : values()) {
                if (mode.name().equalsIgnoreCase(name.trim())) {
                    return mode;
                }
            }
        }
        return CHOICE_ONLY;
    }
}
