package com.exam.ui.swing;

import com.exam.bank.QuestionBank;
import com.exam.storage.DataPaths;
import com.exam.storage.HistoryRepository;
import com.exam.storage.ProgressRepository;
import com.exam.util.TextUtils;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.util.Random;

/**
 * 主窗口：顶部品牌栏 + 四个功能页（考试、题库、历史、说明）+ 底部状态栏。
 */
public class MainFrame extends JFrame {

    private final ExamPanel examPanel;
    private final HistoryPanel historyPanel;
    private final JTabbedPane tabs;
    private final JLabel statusLabel;

    public MainFrame(QuestionBank bank, String bankSource, DataPaths paths,
                     HistoryRepository historyRepository, ProgressRepository progressRepository,
                     Random random) {
        setTitle("在线考试系统（单机版） - 计算机组成原理");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        setSize(1200, 820);
        setMinimumSize(new Dimension(1020, 720));
        setLocationRelativeTo(null);
        setIconImage(createAppIcon());
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BG);

        add(new HeaderPanel(bank), BorderLayout.NORTH);

        tabs = new JTabbedPane();
        tabs.setFont(Theme.font(Font.BOLD, 15));
        tabs.setBackground(Theme.BG);
        tabs.setForeground(Theme.TEXT);
        tabs.setBorder(BorderFactory.createEmptyBorder());

        historyPanel = new HistoryPanel(historyRepository, paths);
        examPanel = new ExamPanel(bank, paths, historyRepository, progressRepository, random,
                this::onHistoryChanged, this::showHistoryTab);
        BankPanel bankPanel = new BankPanel(bank);
        HelpPanel helpPanel = new HelpPanel();

        tabs.addTab("  参加考试  ", examPanel);
        tabs.addTab("  题库浏览  ", bankPanel);
        tabs.addTab("  历史成绩  ", historyPanel);
        tabs.addTab("  使用说明  ", helpPanel);
        add(tabs, BorderLayout.CENTER);

        statusLabel = new JLabel();
        statusLabel.setFont(Theme.font(Font.PLAIN, 12));
        statusLabel.setForeground(Theme.MUTED);
        statusLabel.setText("题库：" + TextUtils.truncate(bankSource, 72)
                + "    数据：" + TextUtils.truncate(paths.getDataDir().toString(), 60));
        statusLabel.setToolTipText("<html>题库：" + TextUtils.htmlEscape(bankSource)
                + "<br>数据目录：" + TextUtils.htmlEscape(paths.getDataDir().toString()) + "</html>");
        JPanel status = new JPanel(new BorderLayout());
        status.setOpaque(false);
        status.setBorder(Theme.padding(8, 26, 8, 26));
        JLabel right = Theme.label("Java SE 11+  ·  文件持久化  ·  单机版", Font.PLAIN, 12, Theme.MUTED);
        right.setHorizontalAlignment(SwingConstants.RIGHT);
        status.add(statusLabel, BorderLayout.WEST);
        status.add(right, BorderLayout.EAST);
        add(status, BorderLayout.SOUTH);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (examPanel.confirmExit()) {
                    dispose();
                    System.exit(0);
                }
            }
        });
    }

    private void onHistoryChanged() {
        historyPanel.reload();
    }

    private void showHistoryTab() {
        tabs.setSelectedIndex(2);
    }

    private static BufferedImage createAppIcon() {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Theme.PRIMARY);
        g2.fillRoundRect(2, 2, 60, 60, 16, 16);
        g2.setColor(Color.WHITE);
        g2.setFont(Theme.font(Font.BOLD, 38));
        FontMetrics metrics = g2.getFontMetrics();
        String text = "考";
        int x = (64 - metrics.stringWidth(text)) / 2;
        int y = (64 - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.drawString(text, x, y);
        g2.dispose();
        return image;
    }

    /** 顶部渐变品牌栏。 */
    private static final class HeaderPanel extends JPanel {

        HeaderPanel(QuestionBank bank) {
            setLayout(new BorderLayout());
            setOpaque(false);
            setPreferredSize(new Dimension(0, 100));
            setBorder(Theme.padding(16, 28, 16, 28));

            JPanel left = new JPanel(new BorderLayout(14, 0));
            left.setOpaque(false);
            LogoLabel logo = new LogoLabel();
            left.add(logo, BorderLayout.WEST);

            JPanel texts = new JPanel();
            texts.setOpaque(false);
            texts.setLayout(new javax.swing.BoxLayout(texts, javax.swing.BoxLayout.Y_AXIS));
            JLabel title = new JLabel("在线考试系统（单机版）");
            title.setFont(Theme.font(Font.BOLD, 25));
            title.setForeground(Color.WHITE);
            JLabel subtitle = new JLabel("计算机组成原理  ·  随机抽题  ·  自动判分  ·  成绩单与历史成绩");
            subtitle.setFont(Theme.font(Font.PLAIN, 13));
            subtitle.setForeground(new Color(0xDBEAFE));
            texts.add(title);
            texts.add(javax.swing.Box.createVerticalStrut(4));
            texts.add(subtitle);
            left.add(texts, BorderLayout.CENTER);
            add(left, BorderLayout.WEST);

            RoundedPanel badge = new RoundedPanel(new BorderLayout(), new Color(255, 255, 255, 38));
            badge.setBorder(Theme.padding(8, 14, 8, 14));
            JLabel badgeText = new JLabel("纯 Java SE  ·  " + bank.size() + " 道题库");
            badgeText.setFont(Theme.font(Font.PLAIN, 12));
            badgeText.setForeground(Color.WHITE);
            badge.add(badgeText, BorderLayout.CENTER);
            JPanel right = new JPanel(new BorderLayout());
            right.setOpaque(false);
            right.add(badge, BorderLayout.EAST);
            add(right, BorderLayout.EAST);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, Theme.HEADER_DARK, getWidth(), getHeight(), Theme.HEADER_LIGHT));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.dispose();
            super.paintComponent(graphics);
        }
    }

    /** 左上角圆形 Logo。 */
    private static final class LogoLabel extends JLabel {

        LogoLabel() {
            setPreferredSize(new Dimension(56, 56));
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(255, 255, 255, 48));
            g2.fillOval(0, 0, 56, 56);
            g2.setColor(Color.WHITE);
            g2.setFont(Theme.font(Font.BOLD, 28));
            FontMetrics metrics = g2.getFontMetrics();
            String text = "考";
            int x = (56 - metrics.stringWidth(text)) / 2;
            int y = (56 - metrics.getHeight()) / 2 + metrics.getAscent();
            g2.drawString(text, x, y);
            g2.dispose();
        }
    }
}
