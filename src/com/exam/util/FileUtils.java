package com.exam.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/** 文件读写工具：统一使用 UTF-8，并尽量采用“临时文件 + 原子替换”避免写坏数据。 */
public final class FileUtils {

    private FileUtils() {
    }

    public static List<String> readAllLines(Path file) throws IOException {
        return Files.readAllLines(file, StandardCharsets.UTF_8);
    }

    public static String readString(Path file) throws IOException {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    /**
     * 将文本写入文件。先写同目录临时文件，再替换目标文件，降低写入中断导致数据损坏的风险。
     */
    public static void writeUtf8Atomic(Path target, String content) throws IOException {
        Path parent = target.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Path temp = target.resolveSibling(target.getFileName().toString() + ".tmp");
        Files.write(temp, content.getBytes(StandardCharsets.UTF_8));
        try {
            Files.move(temp, target,
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /** 文件名中不允许出现的字符替换为下划线。 */
    public static String safeFileName(String value) {
        if (value == null || value.trim().isEmpty()) {
            return "未命名";
        }
        return value.trim().replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]", "_");
    }
}
