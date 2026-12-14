package com.exam.util;

import com.exam.model.ExamResult;
import com.exam.model.QuestionResult;

import java.util.Locale;

/**
 * 把考试结果渲染成便于阅读、导出的纯文本成绩单。
 * 控制台、Swing 成绩单页和历史记录详情共用这一份格式。
 */
public final class ReportFormatter {

    private static final String LINE = "================================================================";
    private static final String THIN = "----------------------------------------------------------------";

    private ReportFormatter() {
    }

    public static String format(ExamResult result) {
        StringBuilder out = new StringBuilder(4096);
        out.append(LINE).append('\n');
        out.append("                    在线考试系统 · 成绩单\n");
        out.append(LINE).append('\n');
        out.append("成绩单编号：").append(result.getId()).append('\n');
        out.append("考生姓名：").append(result.getStudentName()).append('\n');
        out.append("考试模式：").append(result.getModeLabel())
                .append("（共 ").append(result.getTotalCount()).append(" 题）\n");
        out.append("交卷时间：").append(result.getSubmittedAtDisplay()).append('\n');
        out.append("考试用时：").append(result.getUsedDisplay()).append(" / ");
        if (result.getTotalDurationSeconds() <= 0) {
            out.append("不限时");
        } else {
            out.append("限时 ").append(result.getLimitDisplay());
        }
        out.append('\n');
        out.append(THIN).append('\n');
        out.append(String.format(Locale.ROOT, "总    分：%s / %s%18s得分率：%s",
                DurationUtils.formatScore(result.getScore()),
                DurationUtils.formatScore(result.getFullScore()), "",
                result.getPercentDisplay())).append('\n');
        out.append("正确题数：").append(result.getCorrectCount())
                .append(" / ").append(result.getTotalCount())
                .append("       错误：").append(result.getWrongCount())
                .append("       未答：").append(result.getUnansweredCount()).append('\n');
        out.append("等    级：").append(result.getGrade())
                .append("              结果：").append(result.getResultLabel()).append('\n');
        out.append(THIN).append('\n');
        out.append("逐题作答详情\n");
        out.append(THIN).append('\n');

        int index = 1;
        for (QuestionResult detail : result.getDetails()) {
            String status = detail.getStatusText();
            out.append(String.format(Locale.ROOT, "%2d. [%s] %s    %s  +%s%n",
                    index,
                    detail.getType().getShortLabel(),
                    detail.getQuestionId(),
                    status,
                    DurationUtils.formatScore(detail.getEarnedScore())));
            out.append("    题干：").append(detail.getStem()).append('\n');
            out.append("    你的答案：").append(detail.getUserAnswerDisplay()).append('\n');
            out.append("    正确答案：").append(detail.getCorrectAnswer()).append('\n');
            if (!detail.isCorrect() && !detail.getExplanation().isEmpty()) {
                out.append("    解析：").append(detail.getExplanation()).append('\n');
            }
            out.append('\n');
            index++;
        }
        out.append(LINE).append('\n');
        out.append("成绩单由“在线考试系统（单机版）”自动生成，数据保存在 data 目录。\n");
        out.append(LINE).append('\n');
        return out.toString();
    }
}
