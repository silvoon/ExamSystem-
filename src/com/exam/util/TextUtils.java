package com.exam.util;

/** 轻量文本工具。 */
public final class TextUtils {

    private TextUtils() {
    }

    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public static String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    public static String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        String text = value.replaceAll("\\s+", " ").trim();
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, Math.max(0, maxLength - 1)) + "…";
    }

    /** 把普通文本转成可以安全放进 Swing HTML 标签的形式。 */
    public static String htmlEscape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;")
                .replace("\n", "<br>");
    }

    /** 把多行文本包成 Swing 可自动换行的 HTML。 */
    public static String htmlWithWidth(String value, int widthPx) {
        return "<html><body style='width:" + widthPx + "px;'>" + htmlEscape(value) + "</body></html>";
    }
}
