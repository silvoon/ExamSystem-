package com.exam.model;

import com.exam.util.TextUtils;

/**
 * 一道题的作答结果快照。
 * 即使以后题库被修改，历史成绩单仍能完整还原当时作答的题干、答案与解析。
 */
public class QuestionResult {

    private final String questionId;
    private final QuestionType type;
    private final String stem;
    private final String userAnswer;
    private final String correctAnswer;
    private final boolean correct;
    private final double earnedScore;
    private final double maxScore;
    private final String explanation;

    public QuestionResult(String questionId, QuestionType type, String stem, String userAnswer,
                          String correctAnswer, boolean correct, double earnedScore,
                          double maxScore, String explanation) {
        this.questionId = TextUtils.trimToEmpty(questionId);
        this.type = type == null ? QuestionType.CHOICE : type;
        this.stem = TextUtils.trimToEmpty(stem);
        this.userAnswer = TextUtils.trimToEmpty(userAnswer);
        this.correctAnswer = TextUtils.trimToEmpty(correctAnswer);
        this.correct = correct;
        this.maxScore = Math.max(0, maxScore);
        this.earnedScore = Math.max(0, Math.min(maxScore, earnedScore));
        this.explanation = TextUtils.trimToEmpty(explanation);
    }

    public String getQuestionId() {
        return questionId;
    }

    public QuestionType getType() {
        return type;
    }

    public String getTypeLabel() {
        return type.getLabel();
    }

    public String getStem() {
        return stem;
    }

    public String getShortStem(int maxLength) {
        String text = stem.replaceAll("\\s+", " ").trim();
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, Math.max(0, maxLength - 1)) + "…";
    }

    public String getUserAnswer() {
        return userAnswer;
    }

    public String getUserAnswerDisplay() {
        return userAnswer.isEmpty() ? "（未作答）" : userAnswer;
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public boolean isCorrect() {
        return correct;
    }

    public boolean isAnswered() {
        return !userAnswer.isEmpty();
    }

    public String getStatusText() {
        if (!isAnswered()) {
            return "未作答";
        }
        return correct ? "正确" : "错误";
    }

    public double getEarnedScore() {
        return earnedScore;
    }

    public double getMaxScore() {
        return maxScore;
    }

    public String getExplanation() {
        return explanation;
    }
}
