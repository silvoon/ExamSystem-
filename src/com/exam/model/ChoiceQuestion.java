package com.exam.model;

import com.exam.util.AnswerNormalizer;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 单选题：四个选项 A/B/C/D，答案为一个选项字母。
 */
public class ChoiceQuestion extends Question {

    private static final String LETTERS = "ABCD";

    private final Map<String, String> options;
    private final String answer;

    public ChoiceQuestion(String id, String stem, double score, String explanation,
                          Map<String, String> options, String answer) {
        super(id, stem, score, explanation);
        if (options == null || options.size() != LETTERS.length()) {
            throw new IllegalArgumentException("单选题必须提供 A/B/C/D 四个选项：" + id);
        }
        Map<String, String> copy = new LinkedHashMap<>();
        for (int i = 0; i < LETTERS.length(); i++) {
            String letter = LETTERS.substring(i, i + 1);
            String text = options.get(letter);
            if (text == null || text.trim().isEmpty()) {
                throw new IllegalArgumentException("单选题缺少选项 " + letter + "：" + id);
            }
            copy.put(letter, text.trim());
        }
        String normalizedAnswer = AnswerNormalizer.normalizeChoice(answer);
        if (normalizedAnswer.isEmpty()) {
            throw new IllegalArgumentException("单选题答案必须是 A/B/C/D：" + id);
        }
        this.options = Collections.unmodifiableMap(copy);
        this.answer = normalizedAnswer;
    }

    @Override
    public QuestionType getType() {
        return QuestionType.CHOICE;
    }

    @Override
    public boolean checkAnswer(String userAnswer) {
        String selected = AnswerNormalizer.normalizeChoice(userAnswer);
        return !selected.isEmpty() && selected.equals(answer);
    }

    @Override
    public String getCorrectAnswerDisplay() {
        return answer + ". " + options.get(answer);
    }

    @Override
    public String getCorrectAnswerText() {
        return options.get(answer);
    }

    public Map<String, String> getOptions() {
        return options;
    }

    public String getOption(String letter) {
        if (letter == null) {
            return "";
        }
        return options.getOrDefault(letter.trim().toUpperCase(), "");
    }

    public String getAnswerLetter() {
        return answer;
    }
}
