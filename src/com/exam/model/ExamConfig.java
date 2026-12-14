package com.exam.model;

import com.exam.util.InvalidInputException;

/**
 * 一次考试的配置：考生、模式、抽题数量和限时。
 * 在构造时完成全部校验，保证进入考试流程后的数据都是合法的。
 */
public class ExamConfig {

    public static final int MAX_NAME_LENGTH = 20;
    public static final int MIN_DURATION_MINUTES = 5;
    public static final int MAX_DURATION_MINUTES = 180;

    private final String studentName;
    private final ExamMode mode;
    private final int choiceCount;
    private final int fillCount;
    private final int durationMinutes;

    public ExamConfig(String studentName, ExamMode mode, int choiceCount, int fillCount,
                      int durationMinutes) throws InvalidInputException {
        String name = studentName == null ? "" : studentName.trim();
        if (name.isEmpty()) {
            throw new InvalidInputException("考生姓名不能为空。");
        }
        if (name.length() > MAX_NAME_LENGTH) {
            throw new InvalidInputException("考生姓名不能超过 " + MAX_NAME_LENGTH + " 个字符。");
        }
        for (int i = 0; i < name.length(); i++) {
            if (Character.isISOControl(name.charAt(i))) {
                throw new InvalidInputException("考生姓名不能包含换行、制表符等控制字符。");
            }
        }
        if (mode == null) {
            throw new InvalidInputException("请选择考试模式。");
        }
        if (choiceCount < 1) {
            throw new InvalidInputException("选择题数量至少为 1 道。");
        }
        if (mode == ExamMode.CHOICE_ONLY && fillCount != 0) {
            throw new InvalidInputException("纯选择题模式不能包含填空题。");
        }
        if (mode == ExamMode.MIXED && fillCount < 1) {
            throw new InvalidInputException("混合模式至少需要 1 道填空题。");
        }
        if (fillCount < 0) {
            throw new InvalidInputException("填空题数量不能为负数。");
        }
        if (durationMinutes < 0
                || (durationMinutes > 0 && durationMinutes < MIN_DURATION_MINUTES)
                || durationMinutes > MAX_DURATION_MINUTES) {
            throw new InvalidInputException("限时必须是 0（不限时）或 "
                    + MIN_DURATION_MINUTES + "～" + MAX_DURATION_MINUTES + " 分钟。");
        }
        this.studentName = name;
        this.mode = mode;
        this.choiceCount = choiceCount;
        this.fillCount = fillCount;
        this.durationMinutes = durationMinutes;
    }

    public String getStudentName() {
        return studentName;
    }

    public ExamMode getMode() {
        return mode;
    }

    public int getChoiceCount() {
        return choiceCount;
    }

    public int getFillCount() {
        return fillCount;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public int getTotalCount() {
        return choiceCount + fillCount;
    }

    public int getDurationSeconds() {
        return durationMinutes * 60;
    }

    public String getModeLabel() {
        return mode.getLabel();
    }

    public String describe() {
        String detail = mode == ExamMode.MIXED
                ? "选择题 " + choiceCount + " 道 + 填空题 " + fillCount + " 道"
                : "选择题 " + choiceCount + " 道";
        return detail + "，限时 " + (durationMinutes <= 0 ? "不限时" : durationMinutes + " 分钟");
    }
}
