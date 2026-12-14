package com.exam.model;

import com.exam.util.AnswerNormalizer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 填空题：可配置多个可接受答案（同义写法），判分时先归一化再比较。
 */
public class FillBlankQuestion extends Question {

    private final List<String> acceptedAnswers;

    public FillBlankQuestion(String id, String stem, double score, String explanation,
                             List<String> acceptedAnswers) {
        super(id, stem, score, explanation);
        if (acceptedAnswers == null || acceptedAnswers.isEmpty()) {
            throw new IllegalArgumentException("填空题至少需要一个答案：" + id);
        }
        Set<String> normalized = new LinkedHashSet<>();
        List<String> copy = new ArrayList<>();
        for (String answer : acceptedAnswers) {
            if (answer == null || answer.trim().isEmpty()) {
                continue;
            }
            String display = answer.trim();
            String key = AnswerNormalizer.normalize(display);
            if (!key.isEmpty() && normalized.add(key)) {
                copy.add(display);
            }
        }
        if (copy.isEmpty()) {
            throw new IllegalArgumentException("填空题答案不能为空：" + id);
        }
        this.acceptedAnswers = Collections.unmodifiableList(copy);
    }

    @Override
    public QuestionType getType() {
        return QuestionType.FILL_BLANK;
    }

    @Override
    public boolean checkAnswer(String userAnswer) {
        String normalized = AnswerNormalizer.normalize(userAnswer);
        if (normalized.isEmpty()) {
            return false;
        }
        for (String answer : acceptedAnswers) {
            if (normalized.equals(AnswerNormalizer.normalize(answer))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String getCorrectAnswerDisplay() {
        return String.join(" / ", acceptedAnswers);
    }

    @Override
    public String getCorrectAnswerText() {
        return acceptedAnswers.get(0);
    }

    public List<String> getAcceptedAnswers() {
        return acceptedAnswers;
    }
}
