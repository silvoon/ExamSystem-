package com.exam.bank;

import com.exam.model.ChoiceQuestion;
import com.exam.model.Question;
import com.exam.model.QuestionType;
import com.exam.util.QuestionBankException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/**
 * 题库：内部使用 List 保存题目顺序，使用 Map 支持按编号快速查找、按题型分组。
 * 提供随机抽题、关键字筛选、总分统计等能力。
 */
public class QuestionBank {

    private final List<Question> questions = new ArrayList<>();
    private final Map<String, Question> byId = new LinkedHashMap<>();
    private final Map<QuestionType, List<Question>> byType = new EnumMap<>(QuestionType.class);

    public QuestionBank() {
        for (QuestionType type : QuestionType.values()) {
            byType.put(type, new ArrayList<>());
        }
    }

    public void add(Question question) throws QuestionBankException {
        if (question == null) {
            throw new QuestionBankException("不能添加空题目。");
        }
        if (byId.containsKey(question.getId())) {
            throw new QuestionBankException("题目编号重复：" + question.getId());
        }
        questions.add(question);
        byId.put(question.getId(), question);
        byType.get(question.getType()).add(question);
    }

    public List<Question> getQuestions() {
        return Collections.unmodifiableList(questions);
    }

    public List<Question> getByType(QuestionType type) {
        if (type == null) {
            return getQuestions();
        }
        return Collections.unmodifiableList(byType.get(type));
    }

    public int size() {
        return questions.size();
    }

    public boolean isEmpty() {
        return questions.isEmpty();
    }

    public int count(QuestionType type) {
        return byType.get(type).size();
    }

    public Optional<Question> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(byId.get(id.trim()));
    }

    public double totalScore() {
        double total = 0;
        for (Question question : questions) {
            total += question.getScore();
        }
        return total;
    }

    public double totalScore(QuestionType type) {
        double total = 0;
        for (Question question : byType.get(type)) {
            total += question.getScore();
        }
        return total;
    }

    /**
     * 按关键字和题型筛选。关键字会匹配编号、题干、选项、答案和解析。
     */
    public List<Question> search(String keyword, QuestionType type) {
        List<Question> source = type == null ? questions : byType.get(type);
        String key = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        if (key.isEmpty()) {
            return Collections.unmodifiableList(new ArrayList<>(source));
        }
        List<Question> result = new ArrayList<>();
        for (Question question : source) {
            if (matches(question, key)) {
                result.add(question);
            }
        }
        return result;
    }

    private boolean matches(Question question, String key) {
        if (question.getId().toLowerCase(Locale.ROOT).contains(key)
                || question.getStem().toLowerCase(Locale.ROOT).contains(key)
                || question.getExplanation().toLowerCase(Locale.ROOT).contains(key)
                || question.getCorrectAnswerDisplay().toLowerCase(Locale.ROOT).contains(key)) {
            return true;
        }
        if (question instanceof ChoiceQuestion) {
            for (String option : ((ChoiceQuestion) question).getOptions().values()) {
                if (option.toLowerCase(Locale.ROOT).contains(key)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 随机抽取一份试卷：先抽取指定数量的选择题，再抽取指定数量的填空题。
     * 使用 Fisher-Yates 洗牌（{@link Collections#shuffle}），不会重复抽到同一道题。
     */
    public List<Question> randomQuestions(int choiceCount, int fillCount, Random random)
            throws QuestionBankException {
        if (choiceCount < 0 || fillCount < 0) {
            throw new QuestionBankException("抽题数量不能为负数。");
        }
        if (choiceCount == 0 && fillCount == 0) {
            throw new QuestionBankException("至少需要抽取一道题。");
        }
        List<Question> availableChoices = byType.get(QuestionType.CHOICE);
        List<Question> availableFills = byType.get(QuestionType.FILL_BLANK);
        if (choiceCount > availableChoices.size()) {
            throw new QuestionBankException("选择题数量不足：需要 " + choiceCount
                    + " 道，题库只有 " + availableChoices.size() + " 道。");
        }
        if (fillCount > availableFills.size()) {
            throw new QuestionBankException("填空题数量不足：需要 " + fillCount
                    + " 道，题库只有 " + availableFills.size() + " 道。");
        }
        Random rng = random == null ? new Random() : random;
        List<Question> selected = new ArrayList<>(choiceCount + fillCount);
        selected.addAll(takeRandom(availableChoices, choiceCount, rng));
        selected.addAll(takeRandom(availableFills, fillCount, rng));
        return selected;
    }

    private List<Question> takeRandom(List<Question> source, int count, Random random) {
        List<Question> copy = new ArrayList<>(source);
        Collections.shuffle(copy, random);
        return new ArrayList<>(copy.subList(0, count));
    }

    public String getStats() {
        StringBuilder text = new StringBuilder();
        text.append("题库共 ").append(size()).append(" 题（选择题 ")
                .append(count(QuestionType.CHOICE)).append(" 道，填空题 ")
                .append(count(QuestionType.FILL_BLANK)).append(" 道），总分 ")
                .append(String.format(Locale.ROOT, "%.0f", totalScore()))
                .append(" 分。");
        return text.toString();
    }
}
