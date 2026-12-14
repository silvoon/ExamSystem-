package com.exam.storage;

import com.exam.model.ExamMode;
import com.exam.model.ExamResult;
import com.exam.model.QuestionResult;
import com.exam.model.QuestionType;
import com.exam.util.DataAccessException;
import com.exam.util.FileUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 历史成绩仓库。
 *
 * <p>数据文件为 UTF-8 文本，一条记录由 RECORD / DETAIL... / END 三类行组成，
 * 既方便程序解析，也方便直接用文本编辑器查看。写入采用临时文件 + 原子替换。</p>
 */
public class HistoryRepository {

    private static final String HEADER =
            "# 在线考试系统历史成绩文件（UTF-8）\n"
                    + "# 请勿手工修改；每条记录格式：RECORD -> DETAIL* -> END\n"
                    + "# 字段之间使用 TAB 分隔，字段内的 TAB/换行已转义。\n";

    private final Path file;
    private final List<String> lastWarnings = new ArrayList<>();

    public HistoryRepository(Path file) {
        this.file = file;
    }

    public Path getFile() {
        return file;
    }

    public List<String> getLastWarnings() {
        return Collections.unmodifiableList(new ArrayList<>(lastWarnings));
    }

    public List<ExamResult> loadAll() throws DataAccessException {
        lastWarnings.clear();
        List<ExamResult> results = new ArrayList<>();
        if (!Files.exists(file)) {
            return results;
        }
        if (!Files.isRegularFile(file)) {
            throw new DataAccessException("历史成绩路径不是文件：" + file);
        }
        List<String> lines;
        try {
            lines = FileUtils.readAllLines(file);
        } catch (IOException ex) {
            throw new DataAccessException("读取历史成绩失败：" + ex.getMessage(), ex);
        }

        PendingRecord pending = null;
        boolean skipping = false;
        int lineNo = 0;
        for (String raw : lines) {
            lineNo++;
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] parts = line.split("\t", -1);
            String tag = parts[0];
            if ("RECORD".equals(tag)) {
                if (pending != null) {
                    warn("第 " + lineNo + " 行：上一条记录缺少 END，已跳过。");
                }
                pending = null;
                skipping = false;
                try {
                    pending = new PendingRecord(parts);
                } catch (RuntimeException ex) {
                    skipping = true;
                    warn("第 " + lineNo + " 行：记录头损坏，已跳过（" + ex.getMessage() + "）。");
                }
            } else if ("DETAIL".equals(tag)) {
                if (skipping) {
                    continue;
                }
                if (pending == null) {
                    warn("第 " + lineNo + " 行：DETAIL 没有对应的 RECORD，已跳过。");
                    continue;
                }
                try {
                    pending.addDetail(parts);
                } catch (RuntimeException ex) {
                    warn("第 " + lineNo + " 行：明细损坏，已跳过（" + ex.getMessage() + "）。");
                }
            } else if ("END".equals(tag)) {
                if (skipping) {
                    skipping = false;
                    continue;
                }
                if (pending == null) {
                    warn("第 " + lineNo + " 行：多余的 END。");
                    continue;
                }
                try {
                    results.add(pending.build());
                } catch (RuntimeException ex) {
                    warn("第 " + lineNo + " 行：记录不完整，已跳过（" + ex.getMessage() + "）。");
                }
                pending = null;
            } else {
                warn("第 " + lineNo + " 行：无法识别的记录类型 " + tag + "。");
            }
        }
        if (pending != null) {
            warn("文件末尾的记录缺少 END，已跳过。");
        }
        return results;
    }

    public void append(ExamResult result) throws DataAccessException {
        if (result == null) {
            throw new DataAccessException("不能保存空成绩。");
        }
        List<ExamResult> all = loadAll();
        all.add(result);
        saveAll(all);
    }

    public void saveAll(List<ExamResult> results) throws DataAccessException {
        StringBuilder out = new StringBuilder(HEADER);
        if (results != null) {
            for (ExamResult result : results) {
                out.append("RECORD\t")
                        .append(escape(result.getId())).append('\t')
                        .append(escape(result.getStudentName())).append('\t')
                        .append(result.getMode().name()).append('\t')
                        .append(result.getSubmittedAt().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)).append('\t')
                        .append(result.getUsedSeconds()).append('\t')
                        .append(result.getTotalDurationSeconds()).append('\n');
                for (QuestionResult detail : result.getDetails()) {
                    out.append("DETAIL\t")
                            .append(escape(detail.getQuestionId())).append('\t')
                            .append(detail.getType().name()).append('\t')
                            .append(escape(detail.getUserAnswer())).append('\t')
                            .append(escape(detail.getCorrectAnswer())).append('\t')
                            .append(detail.isCorrect() ? '1' : '0').append('\t')
                            .append(detail.getEarnedScore()).append('\t')
                            .append(detail.getMaxScore()).append('\t')
                            .append(escape(detail.getStem())).append('\t')
                            .append(escape(detail.getExplanation())).append('\n');
                }
                out.append("END\n");
            }
        }
        try {
            FileUtils.writeUtf8Atomic(file, out.toString());
        } catch (IOException ex) {
            throw new DataAccessException("保存历史成绩失败：" + ex.getMessage(), ex);
        }
    }

    public void clear() throws DataAccessException {
        saveAll(Collections.emptyList());
    }

    private void warn(String message) {
        lastWarnings.add(message);
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder out = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '\\':
                    out.append("\\\\");
                    break;
                case '\t':
                    out.append("\\t");
                    break;
                case '\r':
                    out.append("\\r");
                    break;
                case '\n':
                    out.append("\\n");
                    break;
                default:
                    out.append(ch);
            }
        }
        return out.toString();
    }

    private static String unescape(String value) {
        if (value == null || value.indexOf('\\') < 0) {
            return value == null ? "" : value;
        }
        StringBuilder out = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch != '\\' || i + 1 >= value.length()) {
                out.append(ch);
                continue;
            }
            char next = value.charAt(++i);
            switch (next) {
                case 't':
                    out.append('\t');
                    break;
                case 'r':
                    out.append('\r');
                    break;
                case 'n':
                    out.append('\n');
                    break;
                case '\\':
                    out.append('\\');
                    break;
                default:
                    out.append('\\').append(next);
            }
        }
        return out.toString();
    }

    private static double parseDouble(String value, String field) {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("字段 " + field + " 不是数字：" + value);
        }
    }

    private static int parseInt(String value, String field) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("字段 " + field + " 不是整数：" + value);
        }
    }

    /** 读取过程中的临时记录。 */
    private static final class PendingRecord {
        private final String id;
        private final String student;
        private final ExamMode mode;
        private final LocalDateTime submittedAt;
        private final int usedSeconds;
        private final int totalDurationSeconds;
        private final List<QuestionResult> details = new ArrayList<>();

        PendingRecord(String[] parts) {
            if (parts.length != 7) {
                throw new IllegalArgumentException("RECORD 字段数应为 7，实际 " + parts.length);
            }
            this.id = unescape(parts[1]);
            this.student = unescape(parts[2]);
            this.mode = ExamMode.fromName(parts[3]);
            try {
                this.submittedAt = LocalDateTime.parse(parts[4], DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            } catch (DateTimeParseException ex) {
                throw new IllegalArgumentException("交卷时间格式错误：" + parts[4]);
            }
            this.usedSeconds = parseInt(parts[5], "usedSeconds");
            this.totalDurationSeconds = parseInt(parts[6], "totalDurationSeconds");
        }

        void addDetail(String[] parts) {
            if (parts.length != 10) {
                throw new IllegalArgumentException("DETAIL 字段数应为 10，实际 " + parts.length);
            }
            QuestionType type = QuestionType.fromName(parts[2]);
            String userAnswer = unescape(parts[3]);
            String correctAnswer = unescape(parts[4]);
            boolean correct = "1".equals(parts[5]) || "true".equalsIgnoreCase(parts[5]);
            double earned = parseDouble(parts[6], "earnedScore");
            double max = parseDouble(parts[7], "maxScore");
            String stem = unescape(parts[8]);
            String explanation = unescape(parts[9]);
            details.add(new QuestionResult(unescape(parts[1]), type, stem, userAnswer,
                    correctAnswer, correct, earned, max, explanation));
        }

        ExamResult build() {
            if (details.isEmpty()) {
                throw new IllegalArgumentException("记录没有任何明细");
            }
            return new ExamResult(id, student, mode, submittedAt, usedSeconds,
                    totalDurationSeconds, details);
        }
    }
}
