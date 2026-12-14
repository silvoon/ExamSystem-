package com.exam.storage;

import com.exam.model.ExamMode;
import com.exam.util.DataAccessException;
import com.exam.util.FileUtils;

import java.io.IOException;
import java.io.Reader;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;

/**
 * 未完成考试的存档/读档。
 *
 * <p>使用 Properties 文本格式保存，键值对包含考生、模式、剩余时间、题目编号和答案。
 * 每次作答后自动保存；正常交卷后删除存档。</p>
 */
public class ProgressRepository {

    private final Path file;

    public ProgressRepository(Path file) {
        this.file = file;
    }

    public Path getFile() {
        return file;
    }

    public boolean exists() {
        return Files.isRegularFile(file);
    }

    public Optional<ProgressData> load() throws DataAccessException {
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        if (!Files.isRegularFile(file)) {
            throw new DataAccessException("进度路径不是文件：" + file);
        }
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException ex) {
            throw new DataAccessException("读取考试进度失败：" + ex.getMessage(), ex);
        }
        try {
            String student = required(properties, "student");
            ExamMode mode = ExamMode.fromName(required(properties, "mode"));
            int choiceCount = parseInt(required(properties, "choiceCount"), "choiceCount");
            int fillCount = parseInt(required(properties, "fillCount"), "fillCount");
            int durationMinutes = parseInt(required(properties, "durationMinutes"), "durationMinutes");
            int remainingSeconds = parseInt(required(properties, "remainingSeconds"), "remainingSeconds");
            int usedSeconds = parseInt(required(properties, "usedSeconds"), "usedSeconds");
            int currentIndex = parseInt(properties.getProperty("currentIndex", "0"), "currentIndex");
            LocalDateTime savedAt = LocalDateTime.now();
            String savedAtText = properties.getProperty("savedAt");
            if (savedAtText != null && !savedAtText.trim().isEmpty()) {
                savedAt = LocalDateTime.parse(savedAtText.trim());
            }

            int questionCount = parseInt(required(properties, "questionCount"), "questionCount");
            List<String> ids = new ArrayList<>();
            Map<String, String> answers = new LinkedHashMap<>();
            for (int i = 1; i <= questionCount; i++) {
                String id = properties.getProperty("question." + i);
                if (id == null || id.trim().isEmpty()) {
                    throw new IllegalArgumentException("缺少第 " + i + " 道题的编号");
                }
                ids.add(id.trim());
                String answer = properties.getProperty("answer." + id.trim());
                if (answer != null && !answer.trim().isEmpty()) {
                    answers.put(id.trim(), answer.trim());
                }
            }
            return Optional.of(new ProgressData(student, mode, choiceCount, fillCount,
                    durationMinutes, remainingSeconds, usedSeconds, currentIndex,
                    savedAt, ids, answers));
        } catch (RuntimeException ex) {
            throw new DataAccessException("进度文件格式不正确：" + file + "（" + ex.getMessage() + "）", ex);
        }
    }

    public void save(ProgressData progress) throws DataAccessException {
        if (progress == null) {
            throw new DataAccessException("进度数据不能为空。");
        }
        Properties properties = new Properties();
        properties.setProperty("student", progress.getStudentName());
        properties.setProperty("mode", progress.getMode().name());
        properties.setProperty("choiceCount", String.valueOf(progress.getChoiceCount()));
        properties.setProperty("fillCount", String.valueOf(progress.getFillCount()));
        properties.setProperty("durationMinutes", String.valueOf(progress.getDurationMinutes()));
        properties.setProperty("remainingSeconds", String.valueOf(progress.getRemainingSeconds()));
        properties.setProperty("usedSeconds", String.valueOf(progress.getUsedSeconds()));
        properties.setProperty("currentIndex", String.valueOf(progress.getCurrentIndex()));
        properties.setProperty("savedAt", progress.getSavedAt().toString());
        properties.setProperty("questionCount", String.valueOf(progress.getQuestionIds().size()));
        List<String> ids = progress.getQuestionIds();
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.get(i);
            properties.setProperty("question." + (i + 1), id);
            String answer = progress.getAnswers().get(id);
            if (answer != null) {
                properties.setProperty("answer." + id, answer);
            }
        }
        StringWriter buffer = new StringWriter();
        try (Writer writer = buffer) {
            properties.store(writer, "ExamSystem progress - saved automatically");
        } catch (IOException ex) {
            throw new DataAccessException("生成进度文件失败：" + ex.getMessage(), ex);
        }
        try {
            FileUtils.writeUtf8Atomic(file, buffer.toString());
        } catch (IOException ex) {
            throw new DataAccessException("保存考试进度失败：" + ex.getMessage(), ex);
        }
    }

    public void clear() throws DataAccessException {
        try {
            Files.deleteIfExists(file);
        } catch (IOException ex) {
            throw new DataAccessException("删除考试进度失败：" + ex.getMessage(), ex);
        }
    }

    private static String required(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("缺少字段 " + key);
        }
        return value.trim();
    }

    private static int parseInt(String value, String field) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("字段 " + field + " 不是整数：" + value);
        }
    }
}
