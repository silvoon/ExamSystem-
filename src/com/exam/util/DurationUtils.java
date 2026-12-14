package com.exam.util;

import java.util.Locale;

/** 时间与分数的格式化工具。 */
public final class DurationUtils {

    private DurationUtils() {
    }

    /** 以 mm:ss 或 h:mm:ss 显示；-1 表示不限时。 */
    public static String formatClock(int seconds) {
        if (seconds < 0) {
            return "不限时";
        }
        int hours = seconds / 3600;
        int minutes = (seconds % 3600) / 60;
        int secs = seconds % 60;
        if (hours > 0) {
            return String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, secs);
        }
        return String.format(Locale.ROOT, "%02d:%02d", minutes, secs);
    }

    /** 以 "5 分 21 秒" 的形式显示，用于成绩单。 */
    public static String formatChinese(int seconds) {
        if (seconds < 0) {
            return "不限时";
        }
        int minutes = seconds / 60;
        int secs = seconds % 60;
        if (minutes == 0) {
            return secs + " 秒";
        }
        return minutes + " 分 " + secs + " 秒";
    }

    /** 限时分钟数显示。 */
    public static String formatLimit(int minutes) {
        return minutes <= 0 ? "不限时" : minutes + " 分钟";
    }

    /** 分数保留一位小数。 */
    public static String formatScore(double score) {
        return String.format(Locale.ROOT, "%.1f", score);
    }

    /** 百分比保留一位小数。 */
    public static String formatPercent(double percent) {
        return String.format(Locale.ROOT, "%.1f%%", percent);
    }
}
