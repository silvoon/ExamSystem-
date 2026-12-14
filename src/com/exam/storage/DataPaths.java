package com.exam.storage;

import com.exam.util.DataAccessException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 统一管理项目中的路径：
 * <ul>
 *   <li>题库：resources/questions.txt</li>
 *   <li>数据：data/history.txt、data/progress.txt</li>
 * </ul>
 *
 * <p>支持通过启动参数 --bank、--data 覆盖，也支持 -Dexam.home 指定项目根目录。
 * 从 jar 包启动时，若项目目录下没有题库文件，会退回到 jar 内置题库。</p>
 */
public final class DataPaths {

    private final Path home;
    private final Path bankFile;
    private final Path dataDir;

    private DataPaths(Path home, Path bankFile, Path dataDir) {
        this.home = home;
        this.bankFile = bankFile;
        this.dataDir = dataDir;
    }

    public static DataPaths create(String bankOverride, String dataOverride) {
        Path home = detectHome(System.getProperty("exam.home"));
        Path bank = TextPath.resolve(home, bankOverride, "resources/questions.txt");
        Path data = TextPath.resolve(home, dataOverride, "data");
        return new DataPaths(home, bank, data);
    }

    public static DataPaths createDefault() {
        return create(null, null);
    }

    private static Path detectHome(String explicit) {
        if (explicit != null && !explicit.trim().isEmpty()) {
            return Paths.get(explicit.trim()).toAbsolutePath().normalize();
        }
        Path current = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
        for (int i = 0; i < 6 && current != null; i++) {
            if (Files.isRegularFile(current.resolve("resources/questions.txt"))
                    || Files.isDirectory(current.resolve("src/com/exam"))) {
                return current;
            }
            current = current.getParent();
        }
        return Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
    }

    public Path getHome() {
        return home;
    }

    public Path getBankFile() {
        return bankFile;
    }

    public Path getDataDir() {
        return dataDir;
    }

    public Path getHistoryFile() {
        return dataDir.resolve("history.txt");
    }

    public Path getProgressFile() {
        return dataDir.resolve("progress.txt");
    }

    public void ensureDataDir() throws DataAccessException {
        try {
            Files.createDirectories(dataDir);
        } catch (IOException ex) {
            throw new DataAccessException("无法创建数据目录：" + dataDir + "（" + ex.getMessage() + "）", ex);
        }
    }

    public String describe() {
        return "题库：" + bankFile + "    数据目录：" + dataDir;
    }

    /** 简单的路径解析辅助类，避免 create() 中写太多分支。 */
    private static final class TextPath {
        static Path resolve(Path home, String override, String defaultValue) {
            if (override != null && !override.trim().isEmpty()) {
                return Paths.get(override.trim()).toAbsolutePath().normalize();
            }
            return home.resolve(defaultValue).toAbsolutePath().normalize();
        }
    }
}
