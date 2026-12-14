package com.exam.model;

import java.util.Objects;

/**
 * 题目抽象基类。
 *
 * <p>把“题干、编号、分值、解析”等公共属性放在基类中，
 * 把“如何判分、如何展示正确答案”声明为抽象方法，由子类实现。
 * 这样考试服务和界面都不需要关心具体题型，体现了面向对象的多态性。</p>
 */
public abstract class Question {

    private final String id;
    private final String stem;
    private final double score;
    private final String explanation;

    protected Question(String id, String stem, double score, String explanation) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("题目编号不能为空");
        }
        if (stem == null || stem.trim().isEmpty()) {
            throw new IllegalArgumentException("题干不能为空");
        }
        if (score <= 0) {
            throw new IllegalArgumentException("题目分值必须大于 0");
        }
        this.id = id.trim();
        this.stem = stem.trim();
        this.score = score;
        this.explanation = explanation == null ? "" : explanation.trim();
    }

    public abstract QuestionType getType();

    /**
     * 判断用户答案是否正确。子类各自实现判分规则。
     */
    public abstract boolean checkAnswer(String userAnswer);

    /**
     * 展示用的正确答案，例如 "D. 非写分配" 或 "移 / 移码"。
     */
    public abstract String getCorrectAnswerDisplay();

    /**
     * 不带选项字母的正确答案文本，便于导出和统计。
     */
    public abstract String getCorrectAnswerText();

    public String getId() {
        return id;
    }

    public String getStem() {
        return stem;
    }

    public double getScore() {
        return score;
    }

    public String getExplanation() {
        return explanation;
    }

    public String getTypeLabel() {
        return getType().getLabel();
    }

    public String getShortStem(int maxLength) {
        String text = stem.replaceAll("\\s+", " ").trim();
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, Math.max(0, maxLength - 1)) + "…";
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Question)) {
            return false;
        }
        Question question = (Question) other;
        return id.equals(question.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return id + " [" + getTypeLabel() + "] " + stem;
    }
}
