package com.exam.test;

import com.exam.bank.QuestionBank;
import com.exam.bank.QuestionBankLoader;
import com.exam.exam.ExamService;
import com.exam.model.ChoiceQuestion;
import com.exam.model.ExamConfig;
import com.exam.model.ExamMode;
import com.exam.model.ExamPaper;
import com.exam.model.ExamResult;
import com.exam.model.FillBlankQuestion;
import com.exam.model.Question;
import com.exam.model.QuestionResult;
import com.exam.model.QuestionType;
import com.exam.storage.DataPaths;
import com.exam.storage.HistoryRepository;
import com.exam.storage.ProgressData;
import com.exam.storage.ProgressRepository;
import com.exam.util.InvalidInputException;
import com.exam.util.QuestionBankException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * 不依赖 JUnit 的自动化测试入口（纯 Java SE，方便课程作业直接运行）。
 *
 * <p>运行方式：</p>
 * <pre>java -cp out com.exam.test.ExamSystemTest</pre>
 */
public final class ExamSystemTest {

    private static int passed;
    private static int failed;

    private ExamSystemTest() {
    }

    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("  在线考试系统 · 自动化测试");
        System.out.println("========================================");

        try {
            testQuestionBank();
            testChoiceAndFillGrading();
            testSearchAndRandomSelection();
            testExamFlowAndGrading();
            testHistoryPersistence();
            testProgressPersistence();
            testConfigValidation();
            testMalformedBank();
            testReportContent();
        } catch (Throwable ex) {
            failed++;
            System.out.println("[FAIL] 测试过程中出现未捕获异常：" + ex);
            ex.printStackTrace(System.out);
        }

        System.out.println("----------------------------------------");
        System.out.println("通过：" + passed + "    失败：" + failed);
        System.out.println("========================================");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testQuestionBank() throws Exception {
        QuestionBank bank = loadBank();
        check(bank.size() == 100, "题库应有 100 道题，实际 " + bank.size());
        check(bank.count(QuestionType.CHOICE) == 50, "选择题应为 50 道");
        check(bank.count(QuestionType.FILL_BLANK) == 50, "填空题应为 50 道");
        check(Math.abs(bank.totalScore() - 200.0) < 0.001, "题库总分应为 200");
        Set<String> ids = new HashSet<>();
        for (Question question : bank.getQuestions()) {
            check(ids.add(question.getId()), "题目编号重复：" + question.getId());
            check(!question.getStem().isEmpty(), "题干为空：" + question.getId());
            check(question.getScore() > 0, "分值非法：" + question.getId());
        }
        check(bank.findById("C001").isPresent(), "应能按编号找到 C001");
        check(bank.findById("C033").isPresent(), "修正后的 C033 应存在");
        check(bank.findById("C033").get().getStem().contains("高级语言源程序"),
                "C033 应使用修正后的编译过程题目");
        System.out.println("[PASS] 题库加载、编号唯一性、总分统计");
    }

    private static void testChoiceAndFillGrading() throws Exception {
        QuestionBank bank = loadBank();
        Question c001 = bank.findById("C001").orElseThrow();
        check(c001 instanceof ChoiceQuestion, "C001 应为单选题");
        check(c001.checkAnswer("D"), "C001 正确答案应为 D");
        check(c001.checkAnswer("d"), "选择题应忽略大小写");
        check(!c001.checkAnswer("A"), "C001 错误答案不应判对");
        check(!c001.checkAnswer(""), "空答案不应判对");
        check(c001.getCorrectAnswerDisplay().startsWith("D."), "正确答案展示应包含字母");

        Question f001 = bank.findById("F001").orElseThrow();
        check(f001 instanceof FillBlankQuestion, "F001 应为填空题");
        check(f001.checkAnswer("移"), "F001 应接受“移”");
        check(f001.checkAnswer("移码"), "F001 应接受“移码”");
        check(!f001.checkAnswer("移位"), "F001 不应接受“移位”");
        check(bank.findById("F006").orElseThrow().checkAnswer("3→1→4→2"), "F006 箭头答案应判对");
        check(bank.findById("F006").orElseThrow().checkAnswer("3-1-4-2"), "F006 连字符答案应判对");
        check(bank.findById("F009").orElseThrow().checkAnswer("528*10^6"), "F009 应接受等价写法");
        check(bank.findById("F009").orElseThrow().checkAnswer("528×10⁶"), "F009 应接受原答案");
        check(bank.findById("F030").orElseThrow().checkAnswer("回写法"), "F030 应接受同义答案");
        System.out.println("[PASS] 选择题 / 填空题判分规则");
    }

    private static void testSearchAndRandomSelection() throws Exception {
        QuestionBank bank = loadBank();
        List<Question> cache = bank.search("Cache", null);
        check(!cache.isEmpty(), "搜索 Cache 应有结果");
        List<Question> onlyChoice = bank.search("", QuestionType.CHOICE);
        check(onlyChoice.size() == 50, "按题型筛选应返回 50 道选择题");
        check(bank.search("不存在的关键字xyz", null).isEmpty(), "无匹配关键字应返回空列表");

        Random random = new Random(20261210L);
        List<Question> selected = bank.randomQuestions(10, 5, random);
        check(selected.size() == 15, "应抽取 15 道题");
        Set<String> ids = new HashSet<>();
        int choice = 0;
        int fill = 0;
        for (Question question : selected) {
            check(ids.add(question.getId()), "随机抽题不应重复：" + question.getId());
            if (question.getType() == QuestionType.CHOICE) {
                choice++;
            } else {
                fill++;
            }
        }
        check(choice == 10 && fill == 5, "抽题题型数量应正确");

        boolean tooMany = false;
        try {
            bank.randomQuestions(51, 0, random);
        } catch (QuestionBankException ex) {
            tooMany = true;
            check(ex.getMessage().contains("数量不足"), "题量不足的提示应清楚");
        }
        check(tooMany, "超出题库容量应抛出异常");
        System.out.println("[PASS] 关键字筛选、题型筛选、随机抽题");
    }

    private static void testExamFlowAndGrading() throws Exception {
        QuestionBank bank = loadBank();
        ExamService service = new ExamService();
        ExamConfig config = new ExamConfig("测试同学", ExamMode.MIXED, 10, 5, 20);
        ExamPaper paper = service.createPaper(bank, config, new Random(7L));
        check(paper.size() == 15, "试卷应有 15 道题");
        check(paper.getRemainingSeconds() > 0, "限时试卷的剩余时间应大于 0");
        check(paper.getAnsweredCount() == 0, "新试卷应没有已答题目");

        for (Question question : paper.getQuestions()) {
            String answer;
            if (question instanceof ChoiceQuestion) {
                answer = ((ChoiceQuestion) question).getAnswerLetter();
            } else {
                answer = ((FillBlankQuestion) question).getAcceptedAnswers().get(0);
            }
            paper.answer(question.getId(), answer);
        }
        check(paper.getAnsweredCount() == 15, "全部作答后已答数量应为 15");
        ExamResult result = service.grade(paper);
        check(result.getTotalCount() == 15, "结果应包含 15 道题");
        check(result.getCorrectCount() == 15, "全部答对应有 15 题正确");
        check(Math.abs(result.getScore() - 30.0) < 0.001, "全对应得 30 分");
        check(Math.abs(result.getPercent() - 100.0) < 0.001, "全对得分率应为 100%");
        check("优秀".equals(result.getGrade()), "全对等级应为优秀");
        check(result.isPassed(), "全对应通过");
        check(result.getUnansweredCount() == 0, "全对未答数应为 0");

        ExamPaper wrong = service.createPaper(bank, config, new Random(8L));
        Question first = wrong.getQuestion(0);
        wrong.answer(first.getId(), first instanceof ChoiceQuestion ? "Z" : "肯定错误的答案");
        ExamResult partial = service.grade(wrong);
        check(partial.getCorrectCount() == 0, "全部不答应为 0 分");
        check(partial.getScore() == 0.0, "未答/错答不得分");
        check(partial.getWrongCount() == 15, "错误题数应为 15");
        check(partial.getUnansweredCount() == 14, "除第一题外其余应为未答");
        System.out.println("[PASS] 抽题 → 作答 → 自动判分流程");
    }

    private static void testHistoryPersistence() throws Exception {
        Path temp = Files.createTempDirectory("exam-history-test-");
        try {
            HistoryRepository repository = new HistoryRepository(temp.resolve("history.txt"));
            check(repository.loadAll().isEmpty(), "新历史文件应为空");

            ExamResult first = sampleResult("张三", 2026, 3, 2, 1, 1, 1);
            ExamResult second = sampleResult("李四", 2026, 3, 1, 1, 2, 3);
            repository.append(first);
            repository.append(second);
            List<ExamResult> loaded = repository.loadAll();
            check(loaded.size() == 2, "历史记录应有 2 条，实际 " + loaded.size());
            check(loaded.get(0).getStudentName().equals("张三"), "第一条记录考生应为张三");
            check(loaded.get(1).getStudentName().equals("李四"), "第二条记录考生应为李四");
            check(loaded.get(0).getId().equals(first.getId()), "记录编号应保持一致");
            check(loaded.get(0).getDetails().size() == 3, "记录明细应保留");
            check(repository.getLastWarnings().isEmpty(), "正常历史文件不应有警告");

            // 字段转义：题干中的制表符和换行、答案中的反斜杠。
            QuestionResult tricky = new QuestionResult("C999", QuestionType.CHOICE,
                    "题干\t含制表符\n和换行", "A. x\\y", "B. z", false, 0, 2,
                    "解析\t带换行\n也带反斜杠 \\");
            ExamResult trickyResult = new ExamResult("TRICKY-1", "转义测试", ExamMode.CHOICE_ONLY,
                    LocalDateTime.of(2026, 12, 10, 20, 0, 0), 60, 120,
                    Collections.singletonList(tricky));
            repository.saveAll(Arrays.asList(loaded.get(0), loaded.get(1), trickyResult));
            List<ExamResult> loadedAgain = repository.loadAll();
            check(loadedAgain.size() == 3, "转义记录应能读回");
            QuestionResult loadedTricky = loadedAgain.get(2).getDetails().get(0);
            check(loadedTricky.getStem().contains("\t") && loadedTricky.getStem().contains("\n"),
                    "题干中的制表符和换行应被正确还原");
            check(loadedTricky.getUserAnswer().contains("\\"), "答案中的反斜杠应被正确还原");

            repository.clear();
            check(repository.loadAll().isEmpty(), "清空后历史应为空");
        } finally {
            deleteRecursively(temp);
        }
        System.out.println("[PASS] 历史成绩保存、读取、转义与清空");
    }

    private static void testProgressPersistence() throws Exception {
        Path temp = Files.createTempDirectory("exam-progress-test-");
        try {
            QuestionBank bank = loadBank();
            ExamService service = new ExamService();
            ExamConfig config = new ExamConfig("进度同学", ExamMode.MIXED, 6, 3, 25);
            ExamPaper paper = service.createPaper(bank, config, new Random(11L));
            paper.answer(paper.getQuestion(0).getId(), "A");
            paper.answer(paper.getQuestion(1).getId(), "B. 含等号=和中文");
            ProgressRepository repository = new ProgressRepository(temp.resolve("progress.txt"));
            ProgressData data = ProgressData.fromPaper(paper, 2);
            repository.save(data);
            check(repository.exists(), "进度文件应已创建");
            ProgressData loaded = repository.load().orElseThrow();
            check(loaded.getStudentName().equals("进度同学"), "考生姓名应保持一致");
            check(loaded.getQuestionIds().equals(data.getQuestionIds()), "题目顺序应保持一致");
            check(loaded.getAnswers().size() == 2, "已答数量应保持一致");
            check(loaded.getAnswers().get(paper.getQuestion(1).getId()).contains("等号"),
                    "答案中的特殊字符应保持一致");
            check(loaded.getCurrentIndex() == 2, "当前题号应保持一致");

            ExamPaper resumed = service.resume(bank, loaded);
            check(resumed.size() == 9, "恢复后的试卷应有 9 道题");
            check(resumed.getAnswer(paper.getQuestion(0).getId()).equals("A"),
                    "恢复后的答案应保留");
            check(resumed.getConfig().getStudentName().equals("进度同学"), "恢复后的配置应保留");

            repository.clear();
            check(!repository.exists(), "清除后进度文件应被删除");
        } finally {
            deleteRecursively(temp);
        }
        System.out.println("[PASS] 考试进度存档、读档与恢复");
    }

    private static void testConfigValidation() throws Exception {
        expectInvalid(() -> new ExamConfig("", ExamMode.CHOICE_ONLY, 10, 0, 20), "空姓名");
        expectInvalid(() -> new ExamConfig("姓名姓名姓名姓名姓名姓名姓名姓名姓名姓名姓名",
                ExamMode.CHOICE_ONLY, 10, 0, 20), "姓名过长");
        expectInvalid(() -> new ExamConfig("张三", ExamMode.CHOICE_ONLY, 10, 5, 20), "纯选择模式带填空题");
        expectInvalid(() -> new ExamConfig("张三", ExamMode.CHOICE_ONLY, 0, 0, 20), "选择题数量为 0");
        expectInvalid(() -> new ExamConfig("张三", ExamMode.MIXED, 10, 0, 20), "混合模式没有填空题");
        expectInvalid(() -> new ExamConfig("张三", ExamMode.CHOICE_ONLY, 10, 0, 3), "限时过短");
        expectInvalid(() -> new ExamConfig("张三", ExamMode.CHOICE_ONLY, 10, 0, 181), "限时过长");
        ExamConfig unlimited = new ExamConfig("张三", ExamMode.CHOICE_ONLY, 10, 0, 0);
        check(unlimited.getDurationSeconds() == 0, "0 分钟应表示不限时");
        System.out.println("[PASS] 考试配置输入校验");
    }

    private static void testMalformedBank() throws Exception {
        Path temp = Files.createTempFile("exam-bank-", ".txt");
        try {
            Files.write(temp, Arrays.asList(
                    "# 测试题库",
                    "[单选] X001",
                    "缺少选项的题目",
                    "A. 选项一",
                    "B. 选项二",
                    "答案: A"
            ), StandardCharsets.UTF_8);
            boolean thrown = false;
            try {
                new QuestionBankLoader().load(temp);
            } catch (QuestionBankException ex) {
                thrown = true;
                check(ex.getMessage().contains("X001"), "错误信息应包含题目编号");
            }
            check(thrown, "缺少选项的题库应抛出 QuestionBankException");
        } finally {
            Files.deleteIfExists(temp);
        }
        System.out.println("[PASS] 损坏题库的异常处理");
    }

    private static void testReportContent() throws Exception {
        ExamResult result = sampleResult("报告同学", 2026, 3, 1, 1, 1, 2);
        String report = result.formatReport();
        check(report.contains("成绩单"), "成绩单应包含标题");
        check(report.contains("报告同学"), "成绩单应包含考生姓名");
        check(report.contains("正确答案"), "成绩单应包含正确答案");
        check(report.contains("逐题作答详情"), "成绩单应包含逐题详情");
        check(report.contains(result.getScoreDisplay()), "成绩单应包含得分");
        System.out.println("[PASS] 成绩单文本渲染");
    }

    // ------------------------------------------------------------------
    // 工具方法
    // ------------------------------------------------------------------

    private static QuestionBank loadBank() throws Exception {
        DataPaths paths = DataPaths.createDefault();
        Path bankFile = paths.getBankFile();
        if (!Files.isRegularFile(bankFile)) {
            bankFile = Path.of("resources", "questions.txt").toAbsolutePath();
        }
        return new QuestionBankLoader().load(bankFile);
    }

    private static ExamResult sampleResult(String name, int year, int month, int day,
                                           int correct, int wrong, int unanswered) {
        List<QuestionResult> details = new ArrayList<>();
        int index = 1;
        for (int i = 0; i < correct; i++) {
            details.add(new QuestionResult("C" + String.format("%03d", index),
                    QuestionType.CHOICE, "正确题 " + index, "A. 正确选项", "A. 正确选项",
                    true, 2, 2, "解析 " + index));
            index++;
        }
        for (int i = 0; i < wrong; i++) {
            details.add(new QuestionResult("C" + String.format("%03d", index),
                    QuestionType.CHOICE, "错误题 " + index, "B. 错误选项", "A. 正确选项",
                    false, 0, 2, "解析 " + index));
            index++;
        }
        for (int i = 0; i < unanswered; i++) {
            details.add(new QuestionResult("C" + String.format("%03d", index),
                    QuestionType.CHOICE, "未答题 " + index, "", "A. 正确选项",
                    false, 0, 2, "解析 " + index));
            index++;
        }
        return new ExamResult("TEST-" + name, name, ExamMode.CHOICE_ONLY,
                LocalDateTime.of(year, month, day, 20, 0, 0), 125, 1200, details);
    }

    private static void expectInvalid(ThrowingSupplier supplier, String name) {
        try {
            supplier.get();
            check(false, "应当拒绝非法输入：" + name);
        } catch (InvalidInputException expected) {
            check(true, name);
        } catch (Exception ex) {
            check(false, "应抛出 InvalidInputException 而不是 " + ex.getClass().getSimpleName()
                    + "：" + name);
        }
    }

    private static void check(boolean condition, String description) {
        if (condition) {
            passed++;
        } else {
            failed++;
            System.out.println("[FAIL] " + description);
        }
    }

    private static void deleteRecursively(Path root) {
        try {
            if (root == null || !Files.exists(root)) {
                return;
            }
            Files.walk(root)
                    .sorted((a, b) -> b.getNameCount() - a.getNameCount())
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ignored) {
                            // 测试清理失败不影响测试结论。
                        }
                    });
        } catch (IOException ignored) {
        }
    }

    @FunctionalInterface
    private interface ThrowingSupplier {
        void get() throws Exception;
    }
}
