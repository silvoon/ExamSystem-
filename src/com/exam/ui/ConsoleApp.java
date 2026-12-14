package com.exam.ui;

import com.exam.bank.QuestionBank;
import com.exam.exam.ExamService;
import com.exam.model.ChoiceQuestion;
import com.exam.model.ExamConfig;
import com.exam.model.ExamMode;
import com.exam.model.ExamPaper;
import com.exam.model.ExamResult;
import com.exam.model.Question;
import com.exam.model.QuestionType;
import com.exam.storage.DataPaths;
import com.exam.storage.HistoryRepository;
import com.exam.storage.ProgressData;
import com.exam.storage.ProgressRepository;
import com.exam.util.AnswerNormalizer;
import com.exam.util.DataAccessException;
import com.exam.util.DurationUtils;
import com.exam.util.ExamException;
import com.exam.util.FileUtils;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Scanner;

/**
 * 控制台菜单版界面。
 *
 * <p>对于课程作业，控制台版是最容易演示的入口：所有核心功能（抽题、答题、
 * 自动判分、成绩单、历史成绩、题库筛选、进度存档）都可以在终端完成。</p>
 */
public class ConsoleApp {

    private static final int PAGE_SIZE = 5;

    private final QuestionBank bank;
    private final ExamService examService;
    private final DataPaths paths;
    private final HistoryRepository historyRepository;
    private final ProgressRepository progressRepository;
    private final Random random;
    private final Scanner scanner;
    private final String bankSource;
    private boolean running = true;

    public ConsoleApp(QuestionBank bank, DataPaths paths, HistoryRepository historyRepository,
                      ProgressRepository progressRepository, Random random) {
        this(bank, paths, historyRepository, progressRepository, random, paths.getBankFile().toString());
    }

    public ConsoleApp(QuestionBank bank, DataPaths paths, HistoryRepository historyRepository,
                      ProgressRepository progressRepository, Random random, String bankSource) {
        this.bank = bank;
        this.paths = paths;
        this.historyRepository = historyRepository;
        this.progressRepository = progressRepository;
        this.examService = new ExamService();
        this.random = random == null ? new Random() : random;
        this.bankSource = bankSource == null ? paths.getBankFile().toString() : bankSource;
        this.scanner = new Scanner(System.in, java.nio.charset.StandardCharsets.UTF_8.name());
    }

    public void run() {
        printBanner();
        try {
            while (running) {
                printMainMenu();
                int choice = readInt("请选择功能", 0, 6, -1);
                switch (choice) {
                    case 1:
                        startNewExam();
                        break;
                    case 2:
                        resumeExam();
                        break;
                    case 3:
                        browseBank();
                        break;
                    case 4:
                        showHistory();
                        break;
                    case 5:
                        exportHistory();
                        break;
                    case 6:
                        showHelp();
                        break;
                    case 0:
                        running = false;
                        break;
                    default:
                        break;
                }
            }
            System.out.println("\n感谢使用，再见！");
        } catch (InputClosedException ex) {
            System.out.println("\n输入流已结束，程序退出。");
        } finally {
            scanner.close();
        }
    }

    private void printBanner() {
        System.out.println();
        System.out.println("================================================================");
        System.out.println("             在线考试系统（单机版）· 计算机组成原理");
        System.out.println("================================================================");
        System.out.println("  " + bank.getStats());
        System.out.println("  题库：" + bankSource);
        System.out.println("  数据目录：" + paths.getDataDir());
        System.out.println("================================================================");
    }

    private void printMainMenu() {
        System.out.println();
        System.out.println("------------------------------ 主菜单 ------------------------------");
        System.out.println("  1. 开始新考试");
        System.out.println("  2. 继续上次考试" + (progressRepository.exists() ? "  （检测到存档）" : ""));
        System.out.println("  3. 浏览 / 筛选题库");
        System.out.println("  4. 查看历史成绩");
        System.out.println("  5. 导出历史成绩单");
        System.out.println("  6. 使用说明");
        System.out.println("  0. 退出系统");
        System.out.println("--------------------------------------------------------------------");
    }

    // ------------------------------------------------------------------
    // 开始考试
    // ------------------------------------------------------------------

    private void startNewExam() {
        if (progressRepository.exists()) {
            try {
                ProgressData old = progressRepository.load().orElse(null);
                if (old != null) {
                    System.out.println("\n检测到未完成的考试：" + old.describe());
                    if (readYesNo("是否继续上次考试", true)) {
                        resumeExam();
                        return;
                    }
                    if (readYesNo("是否放弃该存档并开始新考试", false)) {
                        progressRepository.clear();
                        System.out.println("旧存档已删除。");
                    } else {
                        return;
                    }
                }
            } catch (ExamException ex) {
                System.out.println("\n[提示] 读取旧存档失败：" + ex.getMessage());
                if (readYesNo("是否删除损坏的存档", true)) {
                    try {
                        progressRepository.clear();
                    } catch (DataAccessException ignored) {
                        System.out.println("[警告] 删除存档失败，请检查 data 目录权限。");
                    }
                }
            }
        }

        String name = readLine("\n请输入考生姓名（1-20 个字符）：");
        if (name == null) {
            return;
        }
        if (name.isEmpty()) {
            name = "匿名同学";
        }

        System.out.println("\n请选择考试模式：");
        System.out.println("  1. 纯选择题模式（默认 10 道选择题）");
        System.out.println("  2. 混合模式（10 道选择题 + 5 道填空题）");
        int modeChoice = readInt("模式", 1, 2, 1);
        ExamMode mode = modeChoice == 2 ? ExamMode.MIXED : ExamMode.CHOICE_ONLY;

        int maxChoice = bank.count(QuestionType.CHOICE);
        int defaultChoice = Math.min(10, maxChoice);
        int choiceCount = readInt("选择题数量（1-" + maxChoice + "，默认 " + defaultChoice + "）",
                1, maxChoice, defaultChoice);

        int fillCount = 0;
        if (mode == ExamMode.MIXED) {
            int maxFill = bank.count(QuestionType.FILL_BLANK);
            int defaultFill = Math.min(5, maxFill);
            fillCount = readInt("填空题数量（1-" + maxFill + "，默认 " + defaultFill + "）",
                    1, maxFill, defaultFill);
        }

        int defaultDuration = mode == ExamMode.MIXED ? 30 : 20;
        int duration = readInt("限时分钟（0=不限时，5-180，默认 " + defaultDuration + "）",
                0, 180, defaultDuration);
        if (duration > 0 && duration < 5) {
            System.out.println("限时太短，已按 5 分钟处理。");
            duration = 5;
        }

        try {
            ExamConfig config = new ExamConfig(name, mode, choiceCount, fillCount, duration);
            examService.checkCounts(bank, config);
            ExamPaper paper = examService.createPaper(bank, config, random);
            double fullScore = 0;
            for (Question question : paper.getQuestions()) {
                fullScore += question.getScore();
            }
            System.out.println("\n考试已生成：" + config.describe()
                    + "，共 " + paper.size() + " 题，满分 "
                    + DurationUtils.formatScore(fullScore) + " 分。");
            System.out.println("输入 A/B/C/D 作答选择题；填空题直接输入答案。");
            System.out.println("命令：#s 跳过本题  #q 保存并退出  #? 查看帮助");
            runExam(paper, 0);
        } catch (ExamException ex) {
            System.out.println("\n[错误] 无法开始考试：" + ex.getMessage());
        }
    }

    private void resumeExam() {
        ProgressData progress;
        try {
            progress = progressRepository.load().orElse(null);
        } catch (DataAccessException ex) {
            System.out.println("\n[错误] 读取进度失败：" + ex.getMessage());
            return;
        }
        if (progress == null) {
            System.out.println("\n没有找到未完成的考试存档。");
            return;
        }
        System.out.println("\n发现存档：" + progress.describe());
        if (!readYesNo("是否恢复这场考试", true)) {
            return;
        }
        try {
            ExamPaper paper = examService.resume(bank, progress);
            if (paper.isExpired()) {
                System.out.println("存档中的剩余时间已用完，将按已作答内容直接判分。");
                submitPaper(paper, true);
                return;
            }
            System.out.println("已恢复考试，继续作答。");
            runExam(paper, progress.getCurrentIndex());
        } catch (ExamException ex) {
            System.out.println("\n[错误] 无法恢复考试：" + ex.getMessage());
        }
    }

    private void runExam(ExamPaper paper, int startIndex) {
        int index = Math.max(0, Math.min(startIndex, paper.size() - 1));
        while (index < paper.size()) {
            if (paper.isExpired()) {
                System.out.println("\n考试时间到，系统自动交卷。");
                submitPaper(paper, true);
                return;
            }
            printQuestion(paper, index);
            String prompt = buildAnswerPrompt(paper.getQuestion(index));
            String input = readLine(prompt);
            if (input == null) {
                return;
            }
            if ("#?".equals(input)) {
                printExamCommands();
                continue;
            }
            if ("#q".equals(input)) {
                saveProgress(paper, index, true);
                return;
            }
            if ("#s".equals(input) || input.isEmpty()) {
                System.out.println("已跳过本题。");
                index++;
                continue;
            }
            Question question = paper.getQuestion(index);
            if (question.getType() == QuestionType.CHOICE) {
                if (AnswerNormalizer.normalizeChoice(input).isEmpty()) {
                    System.out.println("输入不合法，请输入 A、B、C 或 D。");
                    continue;
                }
                paper.answer(question.getId(), input);
            } else {
                paper.answer(question.getId(), input);
            }
            System.out.println("已记录答案。");
            saveProgress(paper, index + 1, false);
            index++;
        }
        submitPaper(paper);
    }

    private String buildAnswerPrompt(Question question) {
        if (question.getType() == QuestionType.CHOICE) {
            return "请输入答案（A/B/C/D，#s 跳过，#q 保存退出）：";
        }
        return "请输入填空答案（#s 跳过，#q 保存退出）：";
    }

    private void printQuestion(ExamPaper paper, int index) {
        Question question = paper.getQuestion(index);
        System.out.println();
        System.out.println("----------------------------------------------------------------");
        StringBuilder meta = new StringBuilder();
        meta.append(String.format(Locale.ROOT, "第 %d / %d 题    [%s]    %s 分",
                index + 1, paper.size(), question.getType().getLabel(),
                DurationUtils.formatScore(question.getScore())));
        int remaining = paper.getRemainingSeconds();
        if (remaining >= 0) {
            meta.append("    剩余 ").append(DurationUtils.formatClock(remaining));
        }
        System.out.println(meta);
        System.out.println("已答 " + paper.getAnsweredCount() + " / " + paper.size() + " 题");
        System.out.println("----------------------------------------------------------------");
        System.out.println(question.getStem());
        if (question instanceof ChoiceQuestion) {
            for (String letter : new String[]{"A", "B", "C", "D"}) {
                System.out.println(letter + ". " + ((ChoiceQuestion) question).getOption(letter));
            }
        } else {
            System.out.println("（请在横线处填写答案）");
        }
        System.out.println("----------------------------------------------------------------");
    }

    private void printExamCommands() {
        System.out.println("    A/B/C/D  选择题作答");
        System.out.println("    文字     填空题作答");
        System.out.println("    #s       跳过本题");
        System.out.println("    #q       保存进度并退出本次考试");
        System.out.println("    #?       显示本帮助");
    }

    private void submitPaper(ExamPaper paper) {
        submitPaper(paper, false);
    }

    private void submitPaper(ExamPaper paper, boolean autoSubmit) {
        int unanswered = paper.getUnansweredCount();
        if (unanswered > 0) {
            System.out.println("\n还有 " + unanswered + " 道题未作答。");
        }
        if (!autoSubmit && !readYesNo("确认交卷并自动判分", true)) {
            return;
        }
        ExamResult result = examService.grade(paper);
        System.out.println("\n交卷成功，正在判分……");
        System.out.println();
        System.out.println(result.formatReport());

        try {
            historyRepository.append(result);
            System.out.println("[提示] 成绩已保存到历史记录：" + historyRepository.getFile());
        } catch (DataAccessException ex) {
            System.out.println("[警告] 成绩保存失败：" + ex.getMessage());
            System.out.println("        你仍然可以使用“导出成绩单”保存本次结果。");
        }
        try {
            progressRepository.clear();
        } catch (DataAccessException ex) {
            System.out.println("[警告] 清理考试进度失败：" + ex.getMessage());
        }

        if (readYesNo("是否把本次成绩单导出为 txt 文件", true)) {
            exportResult(result, "本次");
        }
        pause();
    }

    // ------------------------------------------------------------------
    // 题库浏览
    // ------------------------------------------------------------------

    private void browseBank() {
        System.out.println("\n题库筛选：");
        System.out.println("  1. 全部题目   2. 只看选择题   3. 只看填空题");
        int typeChoice = readInt("筛选类型", 1, 3, 1);
        QuestionType type = typeChoice == 2 ? QuestionType.CHOICE
                : typeChoice == 3 ? QuestionType.FILL_BLANK : null;
        String keyword = readLine("关键字（直接回车表示不筛选）：");
        if (keyword == null) {
            return;
        }
        List<Question> result = new ArrayList<>(bank.search(keyword, type));
        if (result.isEmpty()) {
            System.out.println("没有匹配的题目。");
            return;
        }
        System.out.println("\n排序：1. 按编号   2. 按分值   3. 按题干");
        int sortChoice = readInt("排序方式", 1, 3, 1);
        if (sortChoice == 2) {
            result.sort(Comparator.comparingDouble(Question::getScore)
                    .thenComparing(Question::getId));
        } else if (sortChoice == 3) {
            result.sort(Comparator.comparing(Question::getStem));
        } else {
            result.sort(Comparator.comparing(Question::getId));
        }
        System.out.println("共找到 " + result.size() + " 道题。按 a 显示/隐藏答案，n 下一页，p 上一页，0 返回。");

        int page = 0;
        boolean showAnswers = false;
        while (true) {
            int pageCount = (result.size() + PAGE_SIZE - 1) / PAGE_SIZE;
            page = Math.max(0, Math.min(page, pageCount - 1));
            System.out.println();
            System.out.println("==================== 第 " + (page + 1) + " / " + pageCount + " 页 ====================");
            int start = page * PAGE_SIZE;
            int end = Math.min(start + PAGE_SIZE, result.size());
            for (int i = start; i < end; i++) {
                Question question = result.get(i);
                System.out.println();
                System.out.println((i + 1) + ". " + question.getId() + "  ["
                        + question.getType().getLabel() + "]  "
                        + DurationUtils.formatScore(question.getScore()) + " 分");
                System.out.println(question.getStem());
                if (question instanceof ChoiceQuestion) {
                    ChoiceQuestion choice = (ChoiceQuestion) question;
                    for (String letter : new String[]{"A", "B", "C", "D"}) {
                        System.out.println("   " + letter + ". " + choice.getOption(letter));
                    }
                }
                if (showAnswers) {
                    System.out.println("   答案：" + question.getCorrectAnswerDisplay());
                    if (!question.getExplanation().isEmpty()) {
                        System.out.println("   解析：" + question.getExplanation());
                    }
                }
            }
            String command = readLine("\n[n]下一页 [p]上一页 [a]" + (showAnswers ? "隐藏" : "显示")
                    + "答案 [0]返回：");
            if (command == null) {
                return;
            }
            command = command.toLowerCase(Locale.ROOT);
            if ("n".equals(command)) {
                if (page < pageCount - 1) {
                    page++;
                } else {
                    System.out.println("已经是最后一页。");
                }
            } else if ("p".equals(command)) {
                if (page > 0) {
                    page--;
                } else {
                    System.out.println("已经是第一页。");
                }
            } else if ("a".equals(command)) {
                showAnswers = !showAnswers;
            } else if ("0".equals(command) || "q".equals(command) || command.isEmpty()) {
                return;
            } else {
                System.out.println("未知命令。");
            }
        }
    }

    // ------------------------------------------------------------------
    // 历史成绩
    // ------------------------------------------------------------------

    private void showHistory() {
        List<ExamResult> results;
        try {
            results = historyRepository.loadAll();
        } catch (DataAccessException ex) {
            System.out.println("\n[错误] 读取历史成绩失败：" + ex.getMessage());
            return;
        }
        printHistoryWarnings();
        if (results.isEmpty()) {
            System.out.println("\n暂无历史成绩，先完成一场考试吧。");
            return;
        }
        sortHistory(results);
        printHistoryList(results);
        while (true) {
            String command = readLine("\n输入序号查看成绩单，e 导出，c 清空历史，0 返回：");
            if (command == null) {
                return;
            }
            if ("0".equals(command) || "q".equals(command) || command.isEmpty()) {
                return;
            }
            if ("c".equalsIgnoreCase(command)) {
                if (readYesNo("确定要清空全部历史成绩吗（不可恢复）", false)) {
                    try {
                        historyRepository.clear();
                        System.out.println("历史成绩已清空。");
                    } catch (DataAccessException ex) {
                        System.out.println("[错误] 清空失败：" + ex.getMessage());
                    }
                }
                return;
            }
            if ("e".equalsIgnoreCase(command)) {
                Integer index = readHistoryIndex(results.size());
                if (index != null) {
                    exportResult(results.get(index - 1), "历史");
                }
                continue;
            }
            try {
                int index = Integer.parseInt(command);
                if (index < 1 || index > results.size()) {
                    System.out.println("序号超出范围。");
                    continue;
                }
                ExamResult result = results.get(index - 1);
                System.out.println();
                System.out.println(result.formatReport());
                if (readYesNo("是否导出这份成绩单", false)) {
                    exportResult(result, "历史");
                }
            } catch (NumberFormatException ex) {
                System.out.println("请输入序号或命令。");
            }
        }
    }

    private Integer readHistoryIndex(int size) {
        int index = readInt("要导出的序号（1-" + size + "）", 1, size, -1);
        return index < 0 ? null : index;
    }

    private void printHistoryWarnings() {
        List<String> warnings = historyRepository.getLastWarnings();
        if (!warnings.isEmpty()) {
            System.out.println("[提示] 历史文件中有 " + warnings.size()
                    + " 处损坏内容已跳过，详细信息已记录在程序提示中。");
        }
    }

    private void sortHistory(List<ExamResult> results) {
        System.out.println("\n排序：1. 交卷时间（最新优先）  2. 得分（高到低）  3. 考生姓名");
        int sort = readInt("排序方式", 1, 3, 1);
        Comparator<ExamResult> byTime = Comparator.comparing(ExamResult::getSubmittedAt).reversed();
        if (sort == 2) {
            results.sort(Comparator.comparingDouble(ExamResult::getScore).reversed().thenComparing(byTime));
        } else if (sort == 3) {
            results.sort(Comparator.comparing(ExamResult::getStudentName).thenComparing(byTime));
        } else {
            results.sort(byTime);
        }
    }

    private void printHistoryList(List<ExamResult> results) {
        System.out.println();
        System.out.println("============================== 历史成绩 ==============================");
        System.out.println(String.format(Locale.ROOT, "%-4s %-19s %-10s %-10s %-14s %-8s %-6s",
                "序号", "交卷时间", "考生", "模式", "得分", "正确率", "等级"));
        System.out.println("--------------------------------------------------------------------");
        for (int i = 0; i < results.size(); i++) {
            ExamResult result = results.get(i);
            System.out.println(String.format(Locale.ROOT, "%-4d %-19s %-10s %-10s %-14s %-8s %-6s",
                    i + 1,
                    result.getSubmittedAtDisplay(),
                    result.getStudentName(),
                    result.getMode() == ExamMode.MIXED ? "混合" : "选择题",
                    result.getScoreDisplay(),
                    result.getPercentDisplay(),
                    result.getGrade()));
        }
        System.out.println("--------------------------------------------------------------------");
    }

    private void exportHistory() {
        try {
            List<ExamResult> results = historyRepository.loadAll();
            if (results.isEmpty()) {
                System.out.println("\n暂无历史成绩可导出。");
                return;
            }
            sortHistory(results);
            printHistoryList(results);
            Integer index = readHistoryIndex(results.size());
            if (index != null) {
                exportResult(results.get(index - 1), "历史");
            }
        } catch (DataAccessException ex) {
            System.out.println("\n[错误] 读取历史成绩失败：" + ex.getMessage());
        }
    }

    private void exportResult(ExamResult result, String prefix) {
        String defaultName = "成绩单_" + FileUtils.safeFileName(result.getStudentName())
                + "_" + result.getId() + ".txt";
        Path defaultPath = paths.getHome().resolve("exports").resolve(defaultName);
        String input = readLine("导出路径（直接回车使用 " + defaultPath + "）：");
        if (input == null) {
            return;
        }
        Path target = input.isEmpty() ? defaultPath : Paths.get(input);
        if (target.getFileName() == null || !target.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".txt")) {
            target = target.resolveSibling(target.getFileName() + ".txt");
        }
        try {
            FileUtils.writeUtf8Atomic(target, result.formatReport());
            System.out.println("成绩单已导出：" + target.toAbsolutePath());
        } catch (IOException ex) {
            System.out.println("[错误] 导出失败：" + ex.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // 说明与输入工具
    // ------------------------------------------------------------------

    private void showHelp() {
        System.out.println();
        System.out.println("============================== 使用说明 ==============================");
        System.out.println("1. 开始新考试：输入姓名、模式、抽题数量和限时，系统随机抽题。");
        System.out.println("2. 答题：选择题输入 A/B/C/D；填空题直接输入文字。答案不区分大小写，");
        System.out.println("   并会忽略空格、全角半角、常见符号差异（例如 528×10⁶ 与 528*10^6）。");
        System.out.println("3. 每答一题都会自动保存进度；输入 #q 可保存并退出，下次从主菜单继续。");
        System.out.println("4. 交卷后自动判分，生成成绩单并写入 data/history.txt。");
        System.out.println("5. 题库可在 resources/questions.txt 中修改，格式见文件开头注释。");
        System.out.println("6. 数据文件为 UTF-8 文本，可直接用 VSCode 查看；请勿在程序运行时手工修改。");
        System.out.println("7. 图形界面：运行 run-gui.bat，或在 VSCode 中按 F5 选择“运行 GUI 考试系统”。");
        System.out.println("====================================================================");
        pause();
    }

    private void saveProgress(ExamPaper paper, int currentIndex, boolean verbose) {
        try {
            progressRepository.save(ProgressData.fromPaper(paper, currentIndex));
            if (verbose) {
                System.out.println("进度已保存，下次可从主菜单继续。");
            }
        } catch (DataAccessException ex) {
            System.out.println("[警告] 保存进度失败：" + ex.getMessage());
        }
    }

    private void pause() {
        String line = readLine("按回车返回主菜单……");
        if (line == null) {
            running = false;
        }
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        System.out.flush();
        if (!scanner.hasNextLine()) {
            throw new InputClosedException();
        }
        return scanner.nextLine().trim();
    }

    private int readInt(String prompt, int min, int max, int defaultValue) {
        while (true) {
            String input = readLine(prompt + "：");
            if (input == null) {
                return defaultValue;
            }
            if (input.isEmpty()) {
                return defaultValue;
            }
            try {
                int value = Integer.parseInt(input);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("请输入 " + min + "～" + max + " 之间的数字。");
            } catch (NumberFormatException ex) {
                System.out.println("输入不是数字，请重新输入。");
            }
        }
    }

    private boolean readYesNo(String prompt, boolean defaultValue) {
        while (true) {
            String input = readLine(prompt + (defaultValue ? " [Y/n]：" : " [y/N]："));
            if (input == null) {
                return defaultValue;
            }
            if (input.isEmpty()) {
                return defaultValue;
            }
            String value = input.toLowerCase(Locale.ROOT);
            if (value.equals("y") || value.equals("yes") || value.equals("是")) {
                return true;
            }
            if (value.equals("n") || value.equals("no") || value.equals("否")) {
                return false;
            }
            System.out.println("请输入 y 或 n。");
        }
    }

    /** 输入流结束（例如管道输入用完）时用于跳出主循环。 */
    private static final class InputClosedException extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}
