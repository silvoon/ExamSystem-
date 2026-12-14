package com.exam.storage;

import com.exam.model.ExamMode;
import com.exam.model.ExamPaper;
import com.exam.model.ExamConfig;
import com.exam.util.TextUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 保存到 data/progress.txt 的“未完成考试”快照。
 * 只保存题目编号和答案，恢复时再从题库中查找完整题目，避免重复存储题干。
 */
public class ProgressData {

    private static final DateTimeFormatter SAVED_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String studentName;
    private final ExamMode mode;
    private final int choiceCount;
    private final int fillCount;
    private final int durationMinutes;
    private final int remainingSeconds;
    private final int usedSeconds;
    private final int currentIndex;
    private final LocalDateTime savedAt;
    private final List<String> questionIds;
    private final Map<String, String> answers;

    public ProgressData(String studentName, ExamMode mode, int choiceCount, int fillCount,
                        int durationMinutes, int remainingSeconds, int usedSeconds,
                        int currentIndex, LocalDateTime savedAt,
                        List<String> questionIds, Map<String, String> answers) {
        if (TextUtils.isBlank(studentName)) {
            throw new IllegalArgumentException("进度中的考生姓名不能为空");
        }
        if (mode == null || questionIds == null || questionIds.isEmpty()) {
            throw new IllegalArgumentException("进度数据不完整");
        }
        if (questionIds.size() != choiceCount + fillCount) {
            throw new IllegalArgumentException("进度中的题目数量与配置不一致");
        }
        Set<String> unique = new LinkedHashSet<>(questionIds);
        if (unique.size() != questionIds.size()) {
            throw new IllegalArgumentException("进度中存在重复题目");
        }
        this.studentName = studentName.trim();
        this.mode = mode;
        this.choiceCount = choiceCount;
        this.fillCount = fillCount;
        this.durationMinutes = Math.max(0, durationMinutes);
        this.remainingSeconds = remainingSeconds < 0 ? -1 : remainingSeconds;
        this.usedSeconds = Math.max(0, usedSeconds);
        this.currentIndex = Math.max(0, Math.min(currentIndex, questionIds.size() - 1));
        this.savedAt = savedAt == null ? LocalDateTime.now() : savedAt;
        this.questionIds = Collections.unmodifiableList(new ArrayList<>(questionIds));
        Map<String, String> copy = new LinkedHashMap<>();
        if (answers != null) {
            for (Map.Entry<String, String> entry : answers.entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null
                        && !entry.getValue().trim().isEmpty()
                        && unique.contains(entry.getKey())) {
                    copy.put(entry.getKey(), entry.getValue().trim());
                }
            }
        }
        this.answers = Collections.unmodifiableMap(copy);
    }

    public static ProgressData fromPaper(ExamPaper paper, int currentIndex) {
        ExamConfig config = paper.getConfig();
        List<String> ids = new ArrayList<>();
        for (com.exam.model.Question question : paper.getQuestions()) {
            ids.add(question.getId());
        }
        return new ProgressData(config.getStudentName(), config.getMode(),
                config.getChoiceCount(), config.getFillCount(), config.getDurationMinutes(),
                paper.getRemainingSeconds(), paper.getUsedSeconds(), currentIndex,
                LocalDateTime.now(), ids, paper.getAnswers());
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

    public int getRemainingSeconds() {
        return remainingSeconds;
    }

    public int getUsedSeconds() {
        return usedSeconds;
    }

    public int getCurrentIndex() {
        return currentIndex;
    }

    public LocalDateTime getSavedAt() {
        return savedAt;
    }

    public List<String> getQuestionIds() {
        return questionIds;
    }

    public Map<String, String> getAnswers() {
        return answers;
    }

    public int getAnsweredCount() {
        return answers.size();
    }

    public String describe() {
        return "考生 " + studentName + " · " + mode.getLabel()
                + " · 已答 " + answers.size() + "/" + questionIds.size()
                + " 题 · 保存于 " + savedAt.format(SAVED_FORMAT);
    }
}
