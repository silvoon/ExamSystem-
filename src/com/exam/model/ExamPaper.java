package com.exam.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 一份正在作答的试卷。
 *
 * <p>保存抽到的题目、每题答案、开始时间和限时信息。
 * 计时使用单调的相对时间计算，避免系统时钟被调整时影响考试。</p>
 */
public class ExamPaper {

    private final ExamConfig config;
    private final List<Question> questions;
    private final Map<String, String> answers;
    private final Instant startedAt;
    private final long startedMillis;
    private final int totalDurationSeconds;
    private final int sessionLimitSeconds;
    private final int elapsedBeforeSeconds;
    private final int currentIndexHint;

    /** 新建试卷。 */
    public ExamPaper(ExamConfig config, List<Question> questions) {
        this(config, questions, Collections.emptyMap(),
                defaultDuration(config), defaultDuration(config), 0, 0);
    }

    private static int defaultDuration(ExamConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("考试配置不能为空");
        }
        return config.getDurationSeconds();
    }

    /** 恢复试卷：sessionLimit 是保存时剩余的秒数，elapsedBefore 是此前已经用掉的秒数。 */
    public ExamPaper(ExamConfig config, List<Question> questions, Map<String, String> answers,
                     int totalDurationSeconds, int sessionLimitSeconds, int elapsedBeforeSeconds,
                     int currentIndexHint) {
        if (config == null) {
            throw new IllegalArgumentException("考试配置不能为空");
        }
        if (questions == null || questions.isEmpty()) {
            throw new IllegalArgumentException("试卷中至少需要一道题");
        }
        this.config = config;
        this.questions = Collections.unmodifiableList(new ArrayList<>(questions));
        this.answers = new LinkedHashMap<>();
        if (answers != null) {
            for (Map.Entry<String, String> entry : answers.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null
                        && !entry.getValue().trim().isEmpty()) {
                    this.answers.put(entry.getKey(), entry.getValue().trim());
                }
            }
        }
        this.startedAt = Instant.now();
        this.startedMillis = System.currentTimeMillis();
        this.totalDurationSeconds = Math.max(0, totalDurationSeconds);
        this.sessionLimitSeconds = sessionLimitSeconds < 0 ? -1 : sessionLimitSeconds;
        this.elapsedBeforeSeconds = Math.max(0, elapsedBeforeSeconds);
        this.currentIndexHint = Math.max(0, Math.min(currentIndexHint, questions.size() - 1));
    }

    public ExamConfig getConfig() {
        return config;
    }

    public List<Question> getQuestions() {
        return questions;
    }

    public Question getQuestion(int index) {
        return questions.get(index);
    }

    public int size() {
        return questions.size();
    }

    public void answer(String questionId, String value) {
        if (questionId == null) {
            return;
        }
        if (value == null || value.trim().isEmpty()) {
            answers.remove(questionId);
        } else {
            answers.put(questionId, value.trim());
        }
    }

    public String getAnswer(String questionId) {
        return answers.getOrDefault(questionId, "");
    }

    public boolean isAnswered(String questionId) {
        return !getAnswer(questionId).isEmpty();
    }

    public int getAnsweredCount() {
        int count = 0;
        for (Question question : questions) {
            if (isAnswered(question.getId())) {
                count++;
            }
        }
        return count;
    }

    public int getUnansweredCount() {
        return questions.size() - getAnsweredCount();
    }

    public Map<String, String> getAnswers() {
        return Collections.unmodifiableMap(answers);
    }

    private int elapsedSinceStartSeconds() {
        long millis = System.currentTimeMillis() - startedMillis;
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0, millis / 1000));
    }

    /** 剩余秒数；-1 表示不限时。 */
    public int getRemainingSeconds() {
        if (totalDurationSeconds <= 0 || sessionLimitSeconds < 0) {
            return -1;
        }
        return Math.max(0, sessionLimitSeconds - elapsedSinceStartSeconds());
    }

    /** 已用秒数（包含恢复前已经使用的时间）。 */
    public int getUsedSeconds() {
        int used = elapsedBeforeSeconds + elapsedSinceStartSeconds();
        if (totalDurationSeconds > 0) {
            return Math.min(totalDurationSeconds, used);
        }
        return used;
    }

    public boolean isExpired() {
        int remaining = getRemainingSeconds();
        return remaining == 0;
    }

    public int getTotalDurationSeconds() {
        return totalDurationSeconds;
    }

    public int getCurrentIndexHint() {
        return currentIndexHint;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    @Override
    public String toString() {
        return "ExamPaper{" + config.getStudentName() + ", " + questions.size()
                + " 题, 已答 " + getAnsweredCount() + " 题}";
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ExamPaper)) {
            return false;
        }
        ExamPaper paper = (ExamPaper) other;
        return Objects.equals(config, paper.config) && Objects.equals(questions, paper.questions);
    }

    @Override
    public int hashCode() {
        return Objects.hash(config, questions);
    }
}
