package com.exam.exam;

import com.exam.bank.QuestionBank;
import com.exam.model.ChoiceQuestion;
import com.exam.model.ExamConfig;
import com.exam.model.ExamPaper;
import com.exam.model.ExamResult;
import com.exam.model.Question;
import com.exam.model.QuestionResult;
import com.exam.model.QuestionType;
import com.exam.storage.ProgressData;
import com.exam.util.AnswerNormalizer;
import com.exam.util.ExamException;
import com.exam.util.InvalidInputException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/**
 * 考试业务服务：负责抽题、判分、恢复进度。
 * 界面层只调用这里的方法，不直接操作题库和判分细节。
 */
public class ExamService {

    public ExamPaper createPaper(QuestionBank bank, ExamConfig config, Random random)
            throws ExamException {
        List<Question> questions = bank.randomQuestions(
                config.getChoiceCount(), config.getFillCount(), random);
        return new ExamPaper(config, questions);
    }

    /**
     * 自动判分。逐题调用 Question.checkAnswer()，利用多态处理不同题型。
     */
    public ExamResult grade(ExamPaper paper) {
        List<QuestionResult> details = new ArrayList<>();
        for (Question question : paper.getQuestions()) {
            String raw = paper.getAnswer(question.getId());
            boolean correct = question.checkAnswer(raw);
            String answerDisplay = formatUserAnswer(question, raw);
            details.add(new QuestionResult(
                    question.getId(),
                    question.getType(),
                    question.getStem(),
                    answerDisplay,
                    question.getCorrectAnswerDisplay(),
                    correct,
                    correct ? question.getScore() : 0,
                    question.getScore(),
                    question.getExplanation()
            ));
        }
        return new ExamResult(ExamResult.generateId(),
                paper.getConfig().getStudentName(),
                paper.getConfig().getMode(),
                LocalDateTime.now(),
                paper.getUsedSeconds(),
                paper.getTotalDurationSeconds(),
                details);
    }

    private String formatUserAnswer(Question question, String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "";
        }
        if (question instanceof ChoiceQuestion) {
            String letter = AnswerNormalizer.normalizeChoice(raw);
            if (!letter.isEmpty()) {
                ChoiceQuestion choice = (ChoiceQuestion) question;
                return letter + ". " + choice.getOption(letter);
            }
        }
        return raw.trim();
    }

    /**
     * 从保存的进度恢复试卷。若题库已被修改、题目不存在，则给出明确提示。
     */
    public ExamPaper resume(QuestionBank bank, ProgressData progress) throws ExamException {
        List<Question> questions = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (String id : progress.getQuestionIds()) {
            Optional<Question> question = bank.findById(id);
            if (question.isPresent()) {
                questions.add(question.get());
            } else {
                missing.add(id);
            }
        }
        if (!missing.isEmpty()) {
            throw new ExamException("题库已更新，以下题目不存在，无法恢复考试：" + String.join("、", missing));
        }
        ExamConfig config = new ExamConfig(progress.getStudentName(), progress.getMode(),
                progress.getChoiceCount(), progress.getFillCount(), progress.getDurationMinutes());
        int choiceCount = 0;
        int fillCount = 0;
        for (Question question : questions) {
            if (question.getType() == QuestionType.CHOICE) {
                choiceCount++;
            } else {
                fillCount++;
            }
        }
        if (choiceCount != config.getChoiceCount() || fillCount != config.getFillCount()) {
            throw new ExamException("进度文件中的题型数量与题目不一致，无法恢复。");
        }
        return new ExamPaper(config, questions, progress.getAnswers(),
                config.getDurationSeconds(), progress.getRemainingSeconds(),
                progress.getUsedSeconds(), progress.getCurrentIndex());
    }

    /** 用于测试或演示：用固定答案快速生成一份结果。 */
    public ExamResult grade(ExamPaper paper, Map<String, String> overrides) {
        if (overrides != null) {
            for (Map.Entry<String, String> entry : overrides.entrySet()) {
                paper.answer(entry.getKey(), entry.getValue());
            }
        }
        return grade(paper);
    }

    /** 校验抽题数量是否超出题库容量，返回 null 表示合法，否则返回错误说明。 */
    public String validateCounts(QuestionBank bank, ExamConfig config) {
        if (config.getChoiceCount() > bank.count(QuestionType.CHOICE)) {
            return "选择题数量不能超过题库中的 " + bank.count(QuestionType.CHOICE) + " 道。";
        }
        if (config.getFillCount() > bank.count(QuestionType.FILL_BLANK)) {
            return "填空题数量不能超过题库中的 " + bank.count(QuestionType.FILL_BLANK) + " 道。";
        }
        return null;
    }

    /** 防止调用方忘记校验。 */
    public void checkCounts(QuestionBank bank, ExamConfig config) throws InvalidInputException {
        String error = validateCounts(bank, config);
        if (error != null) {
            throw new InvalidInputException(error);
        }
    }
}
