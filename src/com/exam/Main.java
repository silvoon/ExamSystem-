package com.exam;

import com.exam.bank.QuestionBank;
import com.exam.bank.QuestionBankLoader;
import com.exam.storage.DataPaths;
import com.exam.storage.HistoryRepository;
import com.exam.storage.ProgressRepository;
import com.exam.ui.ConsoleApp;
import com.exam.ui.swing.MainFrame;
import com.exam.ui.swing.Theme;
import com.exam.util.ExamException;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.GraphicsEnvironment;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/**
 * 程序入口。
 *
 * <p>默认启动 Swing 图形界面；使用 --console 参数启动控制台菜单版。
 * 这样既方便课堂演示图形界面，也保留一个纯终端、易于评分的版本。</p>
 *
 * <p>常用参数：</p>
 * <pre>
 *   --console          启动控制台版
 *   --gui              启动图形界面（默认）
 *   --bank &lt;文件&gt;      指定题库文件
 *   --data &lt;目录&gt;      指定数据目录
 *   --seed &lt;整数&gt;      指定随机种子（便于复现实验）
 *   --help             显示帮助
 * </pre>
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        Options options;
        try {
            options = Options.parse(args);
        } catch (IllegalArgumentException ex) {
            System.err.println("参数错误：" + ex.getMessage());
            System.err.println("使用 --help 查看帮助。");
            System.exit(2);
            return;
        }
        if (options.help) {
            printHelp();
            return;
        }

        DataPaths paths = DataPaths.create(options.bankPath, options.dataPath);
        QuestionBank bank;
        String bankSource;
        QuestionBankLoader loader = new QuestionBankLoader();
        try {
            Path bankFile = paths.getBankFile();
            if (Files.isRegularFile(bankFile)) {
                bank = loader.load(bankFile);
                bankSource = bankFile.toAbsolutePath().toString();
            } else {
                bank = loader.loadFromResource("/questions.txt", "jar 内置题库");
                bankSource = "jar 内置题库（resources/questions.txt）";
            }
            paths.ensureDataDir();
        } catch (ExamException ex) {
            showFatal("启动失败：" + ex.getMessage());
            return;
        }

        HistoryRepository historyRepository = new HistoryRepository(paths.getHistoryFile());
        ProgressRepository progressRepository = new ProgressRepository(paths.getProgressFile());
        Random random = options.seed == null ? new Random() : new Random(options.seed);

        boolean console = options.console || GraphicsEnvironment.isHeadless();
        if (console) {
            new ConsoleApp(bank, paths, historyRepository, progressRepository, random, bankSource).run();
            return;
        }

        SwingUtilities.invokeLater(() -> {
            try {
                Theme.install();
                MainFrame frame = new MainFrame(bank, bankSource, paths,
                        historyRepository, progressRepository, random);
                frame.setVisible(true);
            } catch (RuntimeException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(null,
                        "图形界面启动失败：" + ex.getMessage()
                                + "\n\n可以改用控制台版：java -cp out com.exam.Main --console",
                        "启动失败", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private static void showFatal(String message) {
        System.err.println(message);
        if (!GraphicsEnvironment.isHeadless()) {
            try {
                JOptionPane.showMessageDialog(null, message, "在线考试系统", JOptionPane.ERROR_MESSAGE);
            } catch (RuntimeException ignored) {
                // 无图形环境时已经输出到标准错误。
            }
        }
    }

    private static void printHelp() {
        System.out.println("在线考试系统（单机版）· 计算机组成原理");
        System.out.println();
        System.out.println("用法：java -cp out com.exam.Main [选项]");
        System.out.println();
        System.out.println("  --console        启动控制台菜单版");
        System.out.println("  --gui            启动 Swing 图形界面（默认）");
        System.out.println("  --bank <文件>    指定题库文件，默认 resources/questions.txt");
        System.out.println("  --data <目录>    指定数据目录，默认 data");
        System.out.println("  --seed <整数>    指定随机种子，便于复现抽题结果");
        System.out.println("  --help           显示本帮助");
        System.out.println();
        System.out.println("示例：");
        System.out.println("  java -cp out com.exam.Main --gui");
        System.out.println("  java -cp out com.exam.Main --console");
        System.out.println("  java -jar dist/ExamSystem.jar");
    }

    /** 简单的命令行参数解析。 */
    private static final class Options {
        private boolean console;
        private boolean help;
        private String bankPath;
        private String dataPath;
        private Long seed;

        static Options parse(String[] args) {
            Options options = new Options();
            for (int i = 0; i < args.length; i++) {
                String arg = args[i];
                switch (arg) {
                    case "--console":
                        options.console = true;
                        break;
                    case "--gui":
                        options.console = false;
                        break;
                    case "--help":
                    case "-h":
                        options.help = true;
                        break;
                    case "--bank":
                        options.bankPath = requireValue(args, ++i, "--bank");
                        break;
                    case "--data":
                        options.dataPath = requireValue(args, ++i, "--data");
                        break;
                    case "--seed":
                        String seed = requireValue(args, ++i, "--seed");
                        try {
                            options.seed = Long.parseLong(seed);
                        } catch (NumberFormatException ex) {
                            throw new IllegalArgumentException("--seed 必须是整数：" + seed);
                        }
                        break;
                    default:
                        if (arg.startsWith("--bank=")) {
                            options.bankPath = arg.substring("--bank=".length());
                        } else if (arg.startsWith("--data=")) {
                            options.dataPath = arg.substring("--data=".length());
                        } else if (arg.startsWith("--seed=")) {
                            try {
                                options.seed = Long.parseLong(arg.substring("--seed=".length()));
                            } catch (NumberFormatException ex) {
                                throw new IllegalArgumentException("--seed 必须是整数：" + arg);
                            }
                        } else {
                            throw new IllegalArgumentException("未知参数：" + arg);
                        }
                }
            }
            return options;
        }

        private static String requireValue(String[] args, int index, String option) {
            if (index >= args.length || args[index].startsWith("--")) {
                throw new IllegalArgumentException(option + " 需要一个参数值");
            }
            return args[index];
        }
    }
}
