package com.exam.model;

/**
 * 题目类型。系统目前支持单选题和填空题两种题型，
 * 二者都继承自 {@link Question}，通过多态统一判分与展示。
 */
public enum QuestionType {
    CHOICE("选择题", "单选"),
    FILL_BLANK("填空题", "填空");

    private final String label;
    private final String shortLabel;

    QuestionType(String label, String shortLabel) {
        this.label = label;
        this.shortLabel = shortLabel;
    }

    public String getLabel() {
        return label;
    }

    public String getShortLabel() {
        return shortLabel;
    }

    /** 用于读取历史记录文件，未知值回退为选择题。 */
    public static QuestionType fromName(String name) {
        if (name != null) {
            for (QuestionType type : values()) {
                if (type.name().equalsIgnoreCase(name.trim())) {
                    return type;
                }
            }
        }
        return CHOICE;
    }
}
