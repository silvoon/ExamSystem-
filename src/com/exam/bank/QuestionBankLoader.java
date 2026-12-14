package com.exam.bank;

import com.exam.model.ChoiceQuestion;
import com.exam.model.FillBlankQuestion;
import com.exam.model.Question;
import com.exam.model.QuestionType;
import com.exam.util.AnswerNormalizer;
import com.exam.util.FileUtils;
import com.exam.util.QuestionBankException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 题库文本解析器。
 *
 * <p>题库格式示例：</p>
 * <pre>
 * [单选] C001
 * 题干……
 * A. 选项一
 * B. 选项二
 * C. 选项三
 * D. 选项四
 * 答案: D
 * 分值: 2
 * 解析: ……
 *
 * [填空] F001
 * 题干……
 * 答案: 移 | 移码
 * 分值: 2
 * 解析: ……
 * </pre>
 *
 * <p>以 # 开头的是注释，空行会被忽略。解析失败时给出文件名和行号，方便修改题库。</p>
 */
public class QuestionBankLoader {

    private static final Pattern HEADER = Pattern.compile("^\\[(单选|填空)\\]\\s*(\\S+)\\s*$");
    private static final Pattern OPTION = Pattern.compile("^([A-D])[.．、]\\s*(.+)$");

    public QuestionBank load(Path file) throws QuestionBankException {
        if (file == null) {
            throw new QuestionBankException("题库文件路径不能为空。");
        }
        if (!Files.isRegularFile(file)) {
            throw new QuestionBankException("题库文件不存在：" + file.toAbsolutePath());
        }
        try {
            return parse(FileUtils.readAllLines(file), file.toAbsolutePath().toString());
        } catch (IOException ex) {
            throw new QuestionBankException("读取题库文件失败：" + file.toAbsolutePath()
                    + "（" + ex.getMessage() + "）", ex);
        }
    }

    public QuestionBank loadFromResource(String resourceName, String displayName)
            throws QuestionBankException {
        try (InputStream input = QuestionBankLoader.class.getResourceAsStream(resourceName)) {
            if (input == null) {
                throw new QuestionBankException("找不到内置题库资源：" + resourceName);
            }
            List<String> lines = new ArrayList<>();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(input, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    lines.add(line);
                }
            }
            return parse(lines, displayName);
        } catch (IOException ex) {
            throw new QuestionBankException("读取内置题库失败：" + ex.getMessage(), ex);
        }
    }

    private QuestionBank parse(List<String> lines, String source) throws QuestionBankException {
        QuestionBank bank = new QuestionBank();
        Draft draft = null;
        for (int i = 0; i < lines.size(); i++) {
            int lineNo = i + 1;
            String line = lines.get(i);
            if (lineNo == 1 && line.startsWith("\uFEFF")) {
                line = line.substring(1);
            }
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (line.startsWith("[")) {
                if (draft != null) {
                    bank.add(draft.build(source));
                }
                draft = Draft.fromHeader(line, lineNo, source);
                continue;
            }
            if (draft == null) {
                throw new QuestionBankException(source + " 第 " + lineNo
                        + " 行：题目内容必须写在 [单选] 或 [填空] 标题之后。");
            }
            draft.accept(line, lineNo, source);
        }
        if (draft != null) {
            bank.add(draft.build(source));
        }
        if (bank.isEmpty()) {
            throw new QuestionBankException(source + " 中没有解析到任何题目。");
        }
        return bank;
    }

    /** 解析过程中暂存一道题的数据。 */
    private static final class Draft {

        private final QuestionType type;
        private final String id;
        private final int headerLine;
        private final List<String> stemParts = new ArrayList<>();
        private final Map<String, String> options = new LinkedHashMap<>();
        private final StringBuilder explanation = new StringBuilder();
        private String answer = "";
        private double score = 2.0;
        private boolean answerSeen;
        private String lastOptionLetter;

        private Draft(QuestionType type, String id, int headerLine) {
            this.type = type;
            this.id = id;
            this.headerLine = headerLine;
        }

        static Draft fromHeader(String line, int lineNo, String source) throws QuestionBankException {
            Matcher matcher = HEADER.matcher(line);
            if (!matcher.matches()) {
                throw new QuestionBankException(source + " 第 " + lineNo
                        + " 行：题目头格式错误，应为 [单选] C001 或 [填空] F001。");
            }
            QuestionType type = "单选".equals(matcher.group(1))
                    ? QuestionType.CHOICE : QuestionType.FILL_BLANK;
            return new Draft(type, matcher.group(2), lineNo);
        }

        void accept(String line, int lineNo, String source) throws QuestionBankException {
            String answerValue = valueAfter(line, "答案");
            if (answerValue != null) {
                if (answerSeen) {
                    throw error(lineNo, source, "同一道题出现了多个“答案”行。");
                }
                if (answerValue.isEmpty()) {
                    throw error(lineNo, source, "答案不能为空。");
                }
                answer = answerValue;
                answerSeen = true;
                return;
            }

            String scoreValue = valueAfter(line, "分值");
            if (scoreValue != null) {
                try {
                    score = Double.parseDouble(scoreValue);
                } catch (NumberFormatException ex) {
                    throw error(lineNo, source, "分值不是合法数字：" + scoreValue);
                }
                if (score <= 0) {
                    throw error(lineNo, source, "分值必须大于 0。");
                }
                return;
            }

            String explanationValue = valueAfter(line, "解析");
            if (explanationValue != null) {
                if (explanation.length() > 0) {
                    explanation.append(' ');
                }
                explanation.append(explanationValue);
                return;
            }

            if (answerSeen) {
                if (explanation.length() > 0) {
                    explanation.append(' ').append(line);
                    return;
                }
                throw error(lineNo, source, "答案之后出现了无法识别的内容：" + line);
            }

            if (type == QuestionType.CHOICE) {
                Matcher option = OPTION.matcher(line);
                if (option.matches()) {
                    String letter = option.group(1);
                    String text = option.group(2).trim();
                    if (text.isEmpty()) {
                        throw error(lineNo, source, "选项 " + letter + " 内容为空。");
                    }
                    if (options.containsKey(letter)) {
                        throw error(lineNo, source, "选项 " + letter + " 重复。");
                    }
                    options.put(letter, text);
                    lastOptionLetter = letter;
                    return;
                }
                if (options.isEmpty()) {
                    stemParts.add(line);
                } else if (lastOptionLetter != null) {
                    // 长选项在题库中手动换行时，续行并入上一个选项。
                    options.put(lastOptionLetter, options.get(lastOptionLetter) + " " + line);
                } else {
                    throw error(lineNo, source, "无法识别的选项行：" + line);
                }
            } else {
                stemParts.add(line);
            }
        }

        Question build(String source) throws QuestionBankException {
            String stem = String.join(" ", stemParts).trim();
            if (stem.isEmpty()) {
                throw new QuestionBankException(source + " 第 " + headerLine
                        + " 行题目（" + id + "）缺少题干。");
            }
            if (!answerSeen) {
                throw new QuestionBankException(source + " 第 " + headerLine
                        + " 行题目（" + id + "）缺少“答案:”行。");
            }
            String detail = explanation.toString().trim();
            try {
                if (type == QuestionType.CHOICE) {
                    if (options.size() != 4) {
                        throw new QuestionBankException(source + " 第 " + headerLine
                                + " 行题目（" + id + "）必须有 A/B/C/D 四个选项，当前只有 "
                                + options.size() + " 个。");
                    }
                    String letter = AnswerNormalizer.normalizeChoice(answer);
                    if (letter.isEmpty()) {
                        throw new QuestionBankException(source + " 第 " + headerLine
                                + " 行题目（" + id + "）的答案必须是 A/B/C/D：" + answer);
                    }
                    return new ChoiceQuestion(id, stem, score, detail, options, letter);
                }
                List<String> answers = new ArrayList<>();
                for (String part : answer.split("[|｜]")) {
                    if (!part.trim().isEmpty()) {
                        answers.add(part.trim());
                    }
                }
                if (answers.isEmpty()) {
                    throw new QuestionBankException(source + " 第 " + headerLine
                            + " 行题目（" + id + "）缺少有效答案。");
                }
                return new FillBlankQuestion(id, stem, score, detail, answers);
            } catch (IllegalArgumentException ex) {
                throw new QuestionBankException(source + " 第 " + headerLine
                        + " 行题目（" + id + "）数据不合法：" + ex.getMessage(), ex);
            }
        }

        private static String valueAfter(String line, String label) {
            if (line.startsWith(label + ":") || line.startsWith(label + "：")) {
                return line.substring(label.length() + 1).trim();
            }
            return null;
        }

        private QuestionBankException error(int lineNo, String source, String message) {
            return new QuestionBankException(source + " 第 " + lineNo
                    + " 行（题目 " + id + "）：" + message);
        }
    }
}
