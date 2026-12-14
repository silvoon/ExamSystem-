package com.exam.ui.swing;

import com.exam.model.ExamResult;
import com.exam.model.QuestionResult;
import com.exam.util.DurationUtils;
import com.exam.util.FileUtils;
import com.exam.util.TextUtils;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFileChooser;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;

/**
 * 成绩单面板：分数环、统计卡、逐题详情表、导出与再考按钮。
 * 考试结束页和历史记录详情共用。
 */
public class ScoreReportPanel extends JPanel {

    private final ExamResult result;
    private JTextArea detailArea;
    private JTable table;

    public ScoreReportPanel(ExamResult result, boolean showActions,
                            Runnable onRetry, Runnable openHistory) {
        this.result = result;
        setLayout(new BorderLayout(0, 14));
        setOpaque(false);
        setBorder(Theme.padding(18, 22, 16, 22));

        add(buildHero(), BorderLayout.NORTH);
        add(buildDetailCard(), BorderLayout.CENTER);
        if (showActions) {
            add(buildActions(onRetry, openHistory), BorderLayout.SOUTH);
        }

        if (table.getRowCount() > 0) {
            table.setRowSelectionInterval(0, 0);
            updateDetail(0);
        }
    }

    private JComponent buildHero() {
        RoundedPanel hero = new RoundedPanel(new BorderLayout(22, 0), Theme.CARD, 18);
        hero.setBorder(Theme.padding(16, 24, 16, 24));

        ScoreRing ring = new ScoreRing(result.getPercent(),
                DurationUtils.formatScore(result.getScore()),
                DurationUtils.formatScore(result.getFullScore()));
        ring.setPreferredSize(new Dimension(140, 140));
        hero.add(ring, BorderLayout.WEST);

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        JLabel name = Theme.label(result.getStudentName(), Font.BOLD, 23, Theme.TEXT);
        JLabel mode = Theme.label(result.getModeLabel() + "  ·  共 "
                + result.getTotalCount() + " 题", Font.PLAIN, 13, Theme.MUTED);
        JLabel time = Theme.label("交卷时间  " + result.getSubmittedAtDisplay(), Font.PLAIN, 12, Theme.MUTED);
        JLabel used = Theme.label("考试用时  " + result.getUsedDisplay()
                + "  /  " + (result.getTotalDurationSeconds() <= 0
                ? "不限时" : "限时 " + result.getLimitDisplay()), Font.PLAIN, 12, Theme.MUTED);
        info.add(name);
        info.add(Box.createVerticalStrut(6));
        info.add(mode);
        info.add(Box.createVerticalStrut(4));
        info.add(time);
        info.add(Box.createVerticalStrut(4));
        info.add(used);
        info.add(Box.createVerticalStrut(10));

        JPanel badges = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        badges.setOpaque(false);
        boolean passed = result.isPassed();
        badges.add(badge("等级  " + result.getGrade(), passed ? Theme.SUCCESS : Theme.DANGER,
                passed ? Theme.SUCCESS_LIGHT : Theme.DANGER_LIGHT));
        badges.add(badge("结果  " + result.getResultLabel(), passed ? Theme.SUCCESS : Theme.DANGER,
                passed ? Theme.SUCCESS_LIGHT : Theme.DANGER_LIGHT));
        badges.add(badge("得分率  " + result.getPercentDisplay(), Theme.PRIMARY, Theme.PRIMARY_LIGHT));
        info.add(badges);
        hero.add(info, BorderLayout.CENTER);

        JPanel stats = new JPanel(new GridLayout(2, 2, 10, 8));
        stats.setOpaque(false);
        stats.setPreferredSize(new Dimension(300, 0));
        stats.add(miniStat("正确题数", result.getCorrectCount() + " / " + result.getTotalCount(), Theme.SUCCESS));
        stats.add(miniStat("错误题数", String.valueOf(result.getWrongCount()), Theme.DANGER));
        stats.add(miniStat("未作答题数", String.valueOf(result.getUnansweredCount()), Theme.WARNING));
        stats.add(miniStat("总分", result.getScoreDisplay(), Theme.PRIMARY));
        hero.add(stats, BorderLayout.EAST);
        return hero;
    }

    private JComponent badge(String text, Color foreground, Color background) {
        RoundedPanel badge = new RoundedPanel(new BorderLayout(), background, 20);
        badge.setBorder(Theme.padding(5, 12, 5, 12));
        JLabel label = Theme.label(text, Font.BOLD, 12, foreground);
        badge.add(label, BorderLayout.CENTER);
        return badge;
    }

    private JComponent miniStat(String caption, String value, Color color) {
        RoundedPanel box = new RoundedPanel(new BorderLayout(), new Color(0xF8FAFC), 12);
        box.setBorder(Theme.padding(8, 12, 8, 12));
        JLabel valueLabel = Theme.label(value, Font.BOLD, 16, color);
        JLabel captionLabel = Theme.label(caption, Font.PLAIN, 11, Theme.MUTED);
        box.add(valueLabel, BorderLayout.CENTER);
        box.add(captionLabel, BorderLayout.SOUTH);
        return box;
    }

    private JComponent buildDetailCard() {
        RoundedPanel card = new RoundedPanel(new BorderLayout(0, 10), Theme.CARD, 16);
        card.setBorder(Theme.padding(14, 18, 14, 18));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(Theme.label("逐题详情", Font.BOLD, 16, Theme.TEXT), BorderLayout.WEST);
        JLabel hint = Theme.label("点击表格行查看完整题干与解析", Font.PLAIN, 11, Theme.MUTED);
        hint.setHorizontalAlignment(SwingConstants.RIGHT);
        header.add(hint, BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        table = new JTable(new DetailTableModel(result.getDetails()));
        table.setFont(Theme.font(Font.PLAIN, 13));
        table.setRowHeight(30);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(0xF1F5F9));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(new Color(0xEFF6FF));
        table.setSelectionForeground(Theme.TEXT);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 32));
        table.getColumnModel().getColumn(0).setPreferredWidth(38);
        table.getColumnModel().getColumn(1).setPreferredWidth(60);
        table.getColumnModel().getColumn(2).setPreferredWidth(62);
        table.getColumnModel().getColumn(3).setPreferredWidth(330);
        table.getColumnModel().getColumn(4).setPreferredWidth(150);
        table.getColumnModel().getColumn(5).setPreferredWidth(150);
        table.getColumnModel().getColumn(6).setPreferredWidth(60);
        table.getColumnModel().getColumn(7).setPreferredWidth(62);
        table.setDefaultRenderer(Object.class, new DetailRenderer());
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && table.getSelectedRow() >= 0) {
                updateDetail(table.getSelectedRow());
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && table.getSelectedRow() >= 0) {
                    updateDetail(table.getSelectedRow());
                }
            }
        });

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        tableScroll.setPreferredSize(new Dimension(0, 180));
        center.add(tableScroll, BorderLayout.CENTER);

        detailArea = new JTextArea();
        detailArea.setEditable(false);
        detailArea.setLineWrap(true);
        detailArea.setWrapStyleWord(true);
        detailArea.setFont(Theme.font(Font.PLAIN, 13));
        detailArea.setForeground(Theme.TEXT);
        detailArea.setBackground(new Color(0xF8FAFC));
        detailArea.setBorder(Theme.padding(10, 12, 10, 12));
        JScrollPane detailScroll = new JScrollPane(detailArea);
        detailScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        detailScroll.setPreferredSize(new Dimension(0, 82));
        center.add(detailScroll, BorderLayout.SOUTH);
        card.add(center, BorderLayout.CENTER);
        return card;
    }

    private JComponent buildActions(Runnable onRetry, Runnable openHistory) {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.setBorder(Theme.padding(0, 0, 4, 0));

        javax.swing.JButton export = Theme.primaryButton("导出成绩单");
        export.addActionListener(e -> exportReport());
        actions.add(export);

        if (onRetry != null) {
            javax.swing.JButton retry = Theme.secondaryButton("再考一次");
            retry.addActionListener(e -> onRetry.run());
            actions.add(retry);
        }
        if (openHistory != null) {
            javax.swing.JButton history = Theme.secondaryButton("查看历史成绩");
            history.addActionListener(e -> openHistory.run());
            actions.add(history);
        }
        return actions;
    }

    private void updateDetail(int row) {
        List<QuestionResult> details = result.getDetails();
        if (row < 0 || row >= details.size()) {
            return;
        }
        QuestionResult detail = details.get(row);
        StringBuilder text = new StringBuilder();
        text.append("题干：").append(detail.getStem()).append("\n\n");
        text.append("你的答案：").append(detail.getUserAnswerDisplay()).append('\n');
        text.append("正确答案：").append(detail.getCorrectAnswer()).append('\n');
        text.append("结果：").append(detail.getStatusText())
                .append("    得分：").append(DurationUtils.formatScore(detail.getEarnedScore()))
                .append(" / ").append(DurationUtils.formatScore(detail.getMaxScore())).append('\n');
        if (!detail.getExplanation().isEmpty()) {
            text.append("\n解析：").append(detail.getExplanation());
        }
        detailArea.setText(text.toString());
        detailArea.setCaretPosition(0);
    }

    private void exportReport() {
        Path defaultDir = Paths.get(System.getProperty("user.dir", "."), "exports");
        JFileChooser chooser = new JFileChooser(defaultDir.toFile());
        chooser.setDialogTitle("导出成绩单");
        chooser.setFileFilter(new FileNameExtensionFilter("文本文件 (*.txt)", "txt"));
        chooser.setSelectedFile(defaultDir.resolve("成绩单_"
                + FileUtils.safeFileName(result.getStudentName()) + "_"
                + result.getId() + ".txt").toFile());
        int option = chooser.showSaveDialog(this);
        if (option != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath();
        if (!target.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".txt")) {
            target = target.resolveSibling(target.getFileName() + ".txt");
        }
        try {
            FileUtils.writeUtf8Atomic(target, result.formatReport());
            JOptionPane.showMessageDialog(this, "成绩单已导出：\n" + target.toAbsolutePath(),
                    "导出成功", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "导出失败：" + ex.getMessage(),
                    "导出失败", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** 分数环。 */
    private static final class ScoreRing extends JComponent {
        private final double percent;
        private final String score;
        private final String fullScore;

        ScoreRing(double percent, String score, String fullScore) {
            this.percent = Math.max(0, Math.min(100, percent));
            this.score = score;
            this.fullScore = fullScore;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int size = Math.min(getWidth(), getHeight()) - 16;
            int x = (getWidth() - size) / 2;
            int y = (getHeight() - size) / 2;
            g2.setStroke(new java.awt.BasicStroke(11, java.awt.BasicStroke.CAP_ROUND,
                    java.awt.BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(0xE2E8F0));
            g2.drawArc(x, y, size, size, 90, -360);
            Color color = percent >= 60 ? Theme.SUCCESS : Theme.DANGER;
            g2.setColor(color);
            g2.drawArc(x, y, size, size, 90, (int) Math.round(-360 * percent / 100.0));

            g2.setColor(Theme.TEXT);
            g2.setFont(Theme.font(Font.BOLD, 30));
            java.awt.FontMetrics big = g2.getFontMetrics();
            int scoreWidth = big.stringWidth(score);
            int scoreY = getHeight() / 2 + 2;
            g2.drawString(score, (getWidth() - scoreWidth) / 2, scoreY);

            g2.setColor(Theme.MUTED);
            g2.setFont(Theme.font(Font.PLAIN, 12));
            java.awt.FontMetrics small = g2.getFontMetrics();
            String total = "满分 " + fullScore;
            g2.drawString(total, (getWidth() - small.stringWidth(total)) / 2,
                    scoreY + 22);
            String rate = DurationUtils.formatPercent(percent);
            g2.setColor(color);
            g2.setFont(Theme.font(Font.BOLD, 12));
            g2.drawString(rate, (getWidth() - g2.getFontMetrics().stringWidth(rate)) / 2,
                    scoreY - 32);
            g2.dispose();
        }
    }

    /** 逐题详情表模型。 */
    private static final class DetailTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {
                "#", "编号", "题型", "题干", "你的答案", "正确答案", "结果", "得分"
        };
        private final List<QuestionResult> details;

        DetailTableModel(List<QuestionResult> details) {
            this.details = details;
        }

        @Override
        public int getRowCount() {
            return details.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            QuestionResult detail = details.get(rowIndex);
            switch (columnIndex) {
                case 0:
                    return rowIndex + 1;
                case 1:
                    return detail.getQuestionId();
                case 2:
                    return detail.getType().getShortLabel();
                case 3:
                    return detail.getShortStem(48);
                case 4:
                    return TextUtils.truncate(detail.getUserAnswerDisplay(), 28);
                case 5:
                    return TextUtils.truncate(detail.getCorrectAnswer(), 28);
                case 6:
                    return detail.getStatusText();
                case 7:
                    return DurationUtils.formatScore(detail.getEarnedScore());
                default:
                    return "";
            }
        }
    }

    /** 表格渲染：正确绿色、错误红色、未答灰色。 */
    private static final class DetailRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component component = super.getTableCellRendererComponent(table, value,
                    isSelected, hasFocus, row, column);
            DetailTableModel model = (DetailTableModel) table.getModel();
            QuestionResult detail = model.details.get(row);
            setHorizontalAlignment(column == 0 || column == 6 || column == 7
                    ? SwingConstants.CENTER : SwingConstants.LEFT);
            setToolTipText(column == 3
                    ? "<html><body style='width:400px'>" + TextUtils.htmlEscape(detail.getStem())
                    + "</body></html>"
                    : null);
            if (isSelected) {
                component.setBackground(new Color(0xEFF6FF));
                component.setForeground(Theme.TEXT);
            } else {
                component.setBackground(row % 2 == 0 ? Theme.CARD : new Color(0xFAFCFE));
                component.setForeground(Theme.TEXT);
            }
            if (column == 6) {
                if (!detail.isAnswered()) {
                    setForeground(Theme.MUTED);
                } else if (detail.isCorrect()) {
                    setForeground(Theme.SUCCESS);
                } else {
                    setForeground(Theme.DANGER);
                }
            }
            if (column == 7 && detail.getEarnedScore() > 0) {
                setForeground(Theme.SUCCESS);
            }
            return component;
        }
    }
}
