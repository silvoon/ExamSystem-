package com.exam.util;

import java.text.Normalizer;
import java.util.Locale;

/**
 * 答案归一化工具。
 *
 * <p>填空题判分时允许用户使用全角/半角、大小写、空格、常见符号的不同写法。
 * 例如 "Cache-主存" 与 "cache主存"、"528×10⁶" 与 "528*10^6" 会被视为同一个答案。
 * 注意：小数点会被保留，以免把 1.5 与 15 误判为相同。</p>
 */
public final class AnswerNormalizer {

    private AnswerNormalizer() {
    }

    /**
     * 归一化一个填空答案或用户输入。
     */
    public static String normalize(String value) {
        if (value == null) {
            return "";
        }
        String text = Normalizer.normalize(value, Normalizer.Form.NFKC);
        text = text.toLowerCase(Locale.ROOT);
        text = text.replace('×', '*')
                .replace('✕', '*')
                .replace('✖', '*')
                .replace('→', '>')
                .replace('⇒', '>')
                .replace('－', '-')
                .replace('—', '-')
                .replace('–', '-');
        StringBuilder result = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (Character.isWhitespace(ch)) {
                continue;
            }
            switch (ch) {
                case '*':
                case '^':
                case '/':
                case '\\':
                case '-':
                case '>':
                case ',':
                case '，':
                case ';':
                case '；':
                case '。':
                case '、':
                    // 这些符号在不同写法中可能省略，比较时忽略。
                    continue;
                default:
                    result.append(ch);
            }
        }
        return result.toString();
    }

    /**
     * 从用户的单选题输入中提取选项字母。输入 "A"、"a"、"A." 都返回 "A"；
     * 无法识别时返回空字符串。
     */
    public static String normalizeChoice(String value) {
        if (value == null) {
            return "";
        }
        String text = value.trim().toUpperCase(Locale.ROOT);
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch >= 'A' && ch <= 'D') {
                return String.valueOf(ch);
            }
        }
        return "";
    }
}
