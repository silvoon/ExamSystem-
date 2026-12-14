package com.exam.model;

import com.exam.util.DurationUtils;
import com.exam.util.ReportFormatter;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/**
 * 一次考试的结果，同时也是写入历史成绩文件的记录。
 * 得分、正确题数等均由逐题结果计算得出，避免维护两套可能不一致的数据。
 */
public class ExamResult {

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ROOT);

    private final String id;
    private final String studentName;
    private final ExamMode mode;
    private final LocalDateTime submittedAt;
    private final int usedSeconds;
    private final int totalDurationSeconds;
    private final List<QuestionResult> details;
    private final double score;
    private final double fullScore;
    private final int correctCount;
    private final int totalCount;

    public ExamResult(String id, String studentName, ExamMode mode, LocalDateTime submittedAt,
                      int usedSeconds, int totalDurationSeconds, List<QuestionResult> details) {
        if (details == null || details.isEmpty()) {
            throw new IllegalArgumentException("考试结果至少需要一道题的作答记录");
        }
        this.id = (id == null || id.trim().isEmpty()) ? generateId() : id.trim();
        this.studentName = studentName == null ? "" : studentName.trim();
        this.mode = mode == null ? ExamMode.CHOICE_ONLY : mode;
        this.submittedAt = submittedAt == null ? LocalDateTime.now() : submittedAt;
        this.usedSeconds = Math.max(0, usedSeconds);
        this.totalDurationSeconds = Math.max(0, totalDurationSeconds);
        List<QuestionResult> copy = new ArrayList<>(details);
        this.details = Collections.unmodifiableList(copy);

        double total = 0;
        double earned = 0;
        int correct = 0;
        for (QuestionResult detail : copy) {
            total += detail.getMaxScore();
            earned += detail.getEarnedScore();
            if (detail.isCorrect()) {
                correct++;
            }
        }
        this.fullScore = round(total);
        this.score = round(earned);
        this.correctCount = correct;
        this.totalCount = copy.size();
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public static String generateId() {
        String time = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT)
                .format(LocalDateTime.now());
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase(Locale.ROOT);
        return time + "-" + suffix;
    }

    public String getId() {
        return id;
    }

    public String getStudentName() {
        return studentName;
    }

    public ExamMode getMode() {
        return mode;
    }

    public String getModeLabel() {
        return mode.getLabel();
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public String getSubmittedAtDisplay() {
        return submittedAt.format(TIME_FORMAT);
    }

    public int getUsedSeconds() {
        return usedSeconds;
    }

    public String getUsedDisplay() {
        return DurationUtils.formatChinese(usedSeconds);
    }

    public int getTotalDurationSeconds() {
        return totalDurationSeconds;
    }

    public String getLimitDisplay() {
        if (totalDurationSeconds <= 0) {
            return "不限时";
        }
        int minutes = totalDurationSeconds / 60;
        return minutes + " 分钟";
    }

    public List<QuestionResult> getDetails() {
        return details;
    }

    public double getScore() {
        return score;
    }

    public double getFullScore() {
        return fullScore;
    }

    public String getScoreDisplay() {
        return DurationUtils.formatScore(score) + " / " + DurationUtils.formatScore(fullScore);
    }

    public int getCorrectCount() {
        return correctCount;
    }

    public int getWrongCount() {
        return totalCount - correctCount;
    }

    public int getTotalCount() {
        return totalCount;
    }

    public int getAnsweredCount() {
        int answered = 0;
        for (QuestionResult detail : details) {
            if (detail.isAnswered()) {
                answered++;
            }
        }
        return answered;
    }

    public int getUnansweredCount() {
        return totalCount - getAnsweredCount();
    }

    public double getPercent() {
        if (fullScore <= 0) {
            return 0;
        }
        return score * 100.0 / fullScore;
    }

    public String getPercentDisplay() {
        return DurationUtils.formatPercent(getPercent());
    }

    public String getGrade() {
        double percent = getPercent();
        if (percent >= 90) {
            return "优秀";
        }
        if (percent >= 80) {
            return "良好";
        }
        if (percent >= 70) {
            return "中等";
        }
        if (percent >= 60) {
            return "及格";
        }
        return "不及格";
    }

    public boolean isPassed() {
        return getPercent() >= 60;
    }

    public String getResultLabel() {
        return isPassed() ? "通过" : "未通过";
    }

    public String formatReport() {
        return ReportFormatter.format(this);
    }

    @Override
    public String toString() {
        return submittedAt.format(TIME_FORMAT) + " " + studentName + " "
                + DurationUtils.formatScore(score) + "/" + DurationUtils.formatScore(fullScore);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ExamResult)) {
            return false;
        }
        return id.equals(((ExamResult) other).id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
