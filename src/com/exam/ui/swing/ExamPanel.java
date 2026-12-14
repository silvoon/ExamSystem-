package com.exam.ui.swing;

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
import com.exam.util.TextUtils;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * “参加考试”页：设置、答题、成绩单三个卡片视图。
 */
public class ExamPanel extends JPanel {

    private final QuestionBank bank;
    private final DataPaths paths;
    private final HistoryRepository historyRepository;
    private final ProgressRepository progressRepository;
    private final ExamService examService = new ExamService();
    private final Random random;
    private final Runnable onHistoryChanged;
    private final Runnable openHistory;

    private final CardLayout cards = new CardLayout();
    private final JPanel cardPanel = new JPanel(cards);
    private JPanel setupCard;
    private JPanel examCard;
    private JPanel resultHost;

    // 设置页
    private JTextField nameField;
    private JComboBox<ExamMode> modeBox;
    private JSpinner choiceSpinner;
    private JSpinner fillSpinner;
    private JSpinner durationSpinner;
    private JLabel modeHintLabel;
    private JLabel setupStatsLabel;
    private javax.swing.JButton resumeButton;
    private JLabel resumeInfoLabel;

    // 考试页
    private ExamPaper paper;
    private int currentIndex;
    private JLabel examStudentLabel;
    private JLabel examModeLabel;
    private JLabel timerCaption;
    private JLabel timerLabel;
    private JLabel progressLabel;
    private JProgressBar progressBar;
    private JLabel saveHintLabel;
    private JPanel palettePanel;
    private final List<PaletteButton> paletteButtons = new ArrayList<>();
    private JLabel paletteCountLabel;
    private JLabel questionMetaLabel;
    private JLabel answeredLabel;
    private JLabel stemLabel;
    private JPanel answerPanel;
    private JScrollPane answerScroll;
    private javax.swing.JButton prevButton;
    private javax.swing.JButton nextButton;
    private JLabel questionCounterLabel;
    private Timer timer;
    private ButtonGroup optionGroup;
    private JTextField fillField;
    private boolean loadingQuestion;
    private boolean submitting;
    private ExamResult lastResult;

    public ExamPanel(QuestionBank bank, DataPaths paths, HistoryRepository historyRepository,
                     ProgressRepository progressRepository, Random random,
                     Runnable onHistoryChanged, Runnable openHistory) {
        this.bank = bank;
        this.paths = paths;
        this.historyRepository = historyRepository;
        this.progressRepository = progressRepository;
        this.random = random == null ? new Random() : random;
        this.onHistoryChanged = onHistoryChanged;
        this.openHistory = openHistory;
        setLayout(new BorderLayout());
        setBackground(Theme.BG);
        setBorder(Theme.padding(16, 22, 14, 22));
        cardPanel.setOpaque(false);
        setupCard = buildSetupCard();
        examCard = buildExamCard();
        resultHost = new JPanel(new BorderLayout());
        resultHost.setOpaque(false);
        cardPanel.add(setupCard, "setup");
        cardPanel.add(examCard, "exam");
        cardPanel.add(resultHost, "result");
        add(cardPanel, BorderLayout.CENTER);
        setupCard.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentShown(java.awt.event.ComponentEvent e) {
                refreshSetup();
            }
        });
        refreshSetup();
    }

    // ------------------------------------------------------------------
    // 设置页
    // ------------------------------------------------------------------

    private JPanel buildSetupCard() {
        JPanel wrapper = new SetupScrollPanel();
        wrapper.setLayout(new BorderLayout(0, 12));
        wrapper.setOpaque(false);
        wrapper.add(buildHeroCard(), BorderLayout.NORTH);
        wrapper.add(buildFormCard(), BorderLayout.CENTER);

        JScrollPane scroll = new JScrollPane(wrapper);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        JPanel card = new JPanel(new BorderLayout());
        card.setOpaque(false);
        card.add(scroll, BorderLayout.CENTER);
        return card;
    }

    private JComponent buildHeroCard() {
        RoundedPanel hero = new RoundedPanel(new BorderLayout(22, 0), Theme.CARD, 18);
        hero.setBorder(Theme.padding(16, 26, 16, 26));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel kicker = Theme.label("COMPUTER ORGANIZATION · ONLINE EXAM", Font.BOLD, 11, Theme.PRIMARY);
        JLabel title = Theme.label("开始一场计算机组成原理考试", Font.BOLD, 26, Theme.TEXT);
        JLabel desc = new JLabel("<html><body style='width:600px'>"
                + "系统会从题库中随机抽题，答完后自动判分并生成成绩单。<br>"
                + "答题进度自动保存，历史成绩与成绩单都可以随时回看。</body></html>");
        desc.setFont(Theme.font(Font.PLAIN, 14));
        desc.setForeground(Theme.MUTED);
        kicker.setAlignmentX(Component.LEFT_ALIGNMENT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(kicker);
        text.add(Box.createVerticalStrut(8));
        text.add(title);
        text.add(Box.createVerticalStrut(8));
        text.add(desc);
        text.add(Box.createVerticalStrut(14));

        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        chips.setOpaque(false);
        chips.setAlignmentX(Component.LEFT_ALIGNMENT);
        chips.add(chip("随机抽题"));
        chips.add(chip("自动判分"));
        chips.add(chip("成绩单"));
        chips.add(chip("历史存档"));
        chips.add(chip("断点续考"));
        text.add(chips);
        hero.add(text, BorderLayout.CENTER);

        JPanel stats = new JPanel(new GridLayout(1, 3, 10, 0));
        stats.setOpaque(false);
        stats.add(statBox(String.valueOf(bank.count(QuestionType.CHOICE)), "选择题"));
        stats.add(statBox(String.valueOf(bank.count(QuestionType.FILL_BLANK)), "填空题"));
        stats.add(statBox(String.valueOf(bank.size()), "题库总数"));
        JPanel statWrap = new JPanel(new BorderLayout());
        statWrap.setOpaque(false);
        statWrap.setPreferredSize(new Dimension(300, 0));
        statWrap.add(stats, BorderLayout.CENTER);
        hero.add(statWrap, BorderLayout.EAST);
        return hero;
    }

    private JComponent chip(String text) {
        RoundedPanel chip = new RoundedPanel(new BorderLayout(), new Color(0xEFF6FF), 20);
        chip.setBorder(Theme.padding(5, 11, 5, 11));
        JLabel label = Theme.label(text, Font.PLAIN, 11, Theme.PRIMARY_DARK);
        chip.add(label, BorderLayout.CENTER);
        return chip;
    }

    private JComponent statBox(String number, String caption) {
        RoundedPanel box = new RoundedPanel(new BorderLayout(), new Color(0xF8FAFC), 14);
        box.setBorder(Theme.padding(14, 8, 14, 8));
        JLabel value = Theme.label(number, Font.BOLD, 24, Theme.PRIMARY);
        value.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel label = Theme.label(caption, Font.PLAIN, 12, Theme.MUTED);
        label.setHorizontalAlignment(SwingConstants.CENTER);
        box.add(value, BorderLayout.CENTER);
        box.add(label, BorderLayout.SOUTH);
        return box;
    }

    private JComponent buildFormCard() {
        RoundedPanel form = new RoundedPanel(new GridBagLayout(), Theme.CARD, 18);
        form.setBorder(Theme.padding(18, 26, 16, 26));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 4;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 2, 0);
        JLabel title = Theme.label("考试设置", Font.BOLD, 18, Theme.TEXT);
        form.add(title, gbc);

        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 12, 0);
        JLabel subtitle = Theme.label("填写信息后开始答题，题目由系统随机抽取", Font.PLAIN, 12, Theme.MUTED);
        form.add(subtitle, gbc);

        int row = 2;
        addFormLabel(form, "考生姓名", row);
        nameField = new JTextField();
        nameField.setFont(Theme.font(Font.PLAIN, 15));
        nameField.setPreferredSize(new Dimension(260, 36));
        nameField.setToolTipText("1-20 个字符，例如：张三");
        gbc = fieldConstraints(row, 1, 3);
        form.add(nameField, gbc);
        nameField.addActionListener(e -> startExamFromSetup());

        row++;
        addFormLabel(form, "考试模式", row);
        modeBox = new JComboBox<>(ExamMode.values());
        modeBox.setFont(Theme.font(Font.PLAIN, 14));
        modeBox.setPreferredSize(new Dimension(170, 36));
        gbc = fieldConstraints(row, 1, 1);
        form.add(modeBox, gbc);
        modeHintLabel = Theme.label("", Font.PLAIN, 12, Theme.MUTED);
        gbc = fieldConstraints(row, 2, 2);
        form.add(modeHintLabel, gbc);
        modeBox.addActionListener(e -> onModeChanged());

        row++;
        addFormLabel(form, "抽题数量", row);
        JPanel counts = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        counts.setOpaque(false);
        choiceSpinner = new JSpinner(new SpinnerNumberModel(
                Math.min(10, Math.max(1, bank.count(QuestionType.CHOICE))), 1,
                Math.max(1, bank.count(QuestionType.CHOICE)), 1));
        styleSpinner(choiceSpinner);
        fillSpinner = new JSpinner(new SpinnerNumberModel(
                0, 0, Math.max(0, bank.count(QuestionType.FILL_BLANK)), 1));
        styleSpinner(fillSpinner);
        counts.add(choiceSpinner);
        counts.add(Theme.label("道选择题", Font.PLAIN, 13, Theme.MUTED));
        counts.add(Box.createHorizontalStrut(12));
        counts.add(fillSpinner);
        counts.add(Theme.label("道填空题", Font.PLAIN, 13, Theme.MUTED));
        gbc = fieldConstraints(row, 1, 3);
        form.add(counts, gbc);

        row++;
        addFormLabel(form, "考试限时", row);
        JPanel durationPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        durationPanel.setOpaque(false);
        durationSpinner = new JSpinner(new SpinnerNumberModel(20, 0, 180, 5));
        styleSpinner(durationSpinner);
        durationPanel.add(durationSpinner);
        durationPanel.add(Theme.label("分钟（0 表示不限时）", Font.PLAIN, 13, Theme.MUTED));
        gbc = fieldConstraints(row, 1, 3);
        form.add(durationPanel, gbc);

        row++;
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttons.setOpaque(false);
        javax.swing.JButton start = Theme.primaryButton("开始考试");
        start.setFont(Theme.font(Font.BOLD, 15));
        start.setPreferredSize(new Dimension(136, 42));
        start.addActionListener(e -> startExamFromSetup());
        resumeButton = Theme.secondaryButton("继续上次考试");
        resumeButton.setPreferredSize(new Dimension(150, 42));
        resumeButton.addActionListener(e -> resumeExam());
        buttons.add(start);
        buttons.add(resumeButton);
        gbc = fieldConstraints(row, 1, 3);
        form.add(buttons, gbc);

        row++;
        resumeInfoLabel = Theme.label("", Font.PLAIN, 12, Theme.MUTED);
        gbc = fieldConstraints(row, 1, 3);
        gbc.insets = new Insets(0, 2, 8, 0);
        form.add(resumeInfoLabel, gbc);

        row++;
        setupStatsLabel = Theme.label("", Font.PLAIN, 12, Theme.MUTED);
        gbc = fieldConstraints(row, 0, 4);
        gbc.insets = new Insets(8, 0, 0, 0);
        form.add(setupStatsLabel, gbc);

        // 让表单内容在垂直方向自然靠上，而不是被拉伸。
        gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = row + 1;
        gbc.gridwidth = 4;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.BOTH;
        form.add(Box.createVerticalGlue(), gbc);
        onModeChanged();
        return form;
    }

    private void addFormLabel(JPanel form, String text, int row) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(8, 0, 8, 18);
        form.add(Theme.label(text, Font.BOLD, 13, Theme.TEXT), gbc);
    }

    private GridBagConstraints fieldConstraints(int row, int x, int width) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = x;
        gbc.gridy = row;
        gbc.gridwidth = width;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(8, 0, 8, 0);
        return gbc;
    }

    private void styleSpinner(JSpinner spinner) {
        spinner.setFont(Theme.font(Font.PLAIN, 14));
        spinner.setPreferredSize(new Dimension(86, 34));
        JComponent editor = spinner.getEditor();
        if (editor instanceof JSpinner.DefaultEditor) {
            ((JSpinner.DefaultEditor) editor).getTextField().setFont(Theme.font(Font.PLAIN, 14));
            ((JSpinner.DefaultEditor) editor).getTextField().setHorizontalAlignment(SwingConstants.CENTER);
        }
    }

    private void onModeChanged() {
        ExamMode mode = (ExamMode) modeBox.getSelectedItem();
        if (mode == ExamMode.MIXED) {
            fillSpinner.setEnabled(true);
            if (((Number) fillSpinner.getValue()).intValue() == 0) {
                fillSpinner.setValue(Math.min(5, bank.count(QuestionType.FILL_BLANK)));
            }
            modeHintLabel.setText("选择题 + 填空题，更接近期末试卷");
        } else {
            fillSpinner.setValue(0);
            fillSpinner.setEnabled(false);
            modeHintLabel.setText("纯选择题，适合快速自测");
        }
    }

    private void refreshSetup() {
        if (setupStatsLabel != null) {
            setupStatsLabel.setText("题库 " + bank.size() + " 道（选择 "
                    + bank.count(QuestionType.CHOICE) + " / 填空 "
                    + bank.count(QuestionType.FILL_BLANK) + "） · 总分 "
                    + DurationUtils.formatScore(bank.totalScore()) + " 分");
            setupStatsLabel.setToolTipText("抽题范围：选择题 1～"
                    + bank.count(QuestionType.CHOICE) + " 道，填空题 1～"
                    + bank.count(QuestionType.FILL_BLANK) + " 道。");
        }
        if (resumeButton == null) {
            return;
        }
        boolean hasProgress = progressRepository.exists();
        resumeButton.setVisible(hasProgress);
        if (!hasProgress) {
            resumeInfoLabel.setText("当前没有未完成的考试存档。");
            return;
        }
        try {
            ProgressData progress = progressRepository.load().orElse(null);
            if (progress == null) {
                resumeButton.setVisible(false);
                resumeInfoLabel.setText("当前没有未完成的考试存档。");
            } else {
                resumeButton.setText("继续上次考试");
                resumeInfoLabel.setText("存档：" + progress.describe());
            }
        } catch (DataAccessException ex) {
            resumeButton.setText("继续上次考试（存档异常）");
            resumeInfoLabel.setText("存档读取失败：" + TextUtils.truncate(ex.getMessage(), 70));
        }
    }

    private void startExamFromSetup() {
        String name = nameField.getText() == null ? "" : nameField.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请先输入考生姓名。", "提示", JOptionPane.WARNING_MESSAGE);
            nameField.requestFocusInWindow();
            return;
        }
        ExamMode mode = (ExamMode) modeBox.getSelectedItem();
        int choiceCount = ((Number) choiceSpinner.getValue()).intValue();
        int fillCount = mode == ExamMode.CHOICE_ONLY ? 0 : ((Number) fillSpinner.getValue()).intValue();
        int duration = ((Number) durationSpinner.getValue()).intValue();
        if (progressRepository.exists()) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "检测到未完成的考试存档。\n开始新考试会覆盖该存档，确定继续吗？",
                    "覆盖存档确认", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }
        try {
            ExamConfig config = new ExamConfig(name, mode, choiceCount, fillCount, duration);
            examService.checkCounts(bank, config);
            ExamPaper paper = examService.createPaper(bank, config, random);
            beginExam(paper, 0);
        } catch (ExamException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "无法开始考试", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void resumeExam() {
        ProgressData progress;
        try {
            progress = progressRepository.load().orElse(null);
        } catch (DataAccessException ex) {
            int choice = JOptionPane.showConfirmDialog(this,
                    "读取存档失败：" + ex.getMessage() + "\n是否删除损坏的存档？",
                    "存档异常", JOptionPane.YES_NO_OPTION, JOptionPane.ERROR_MESSAGE);
            if (choice == JOptionPane.YES_OPTION) {
                try {
                    progressRepository.clear();
                    refreshSetup();
                } catch (DataAccessException clearError) {
                    JOptionPane.showMessageDialog(this, "删除失败：" + clearError.getMessage());
                }
            }
            return;
        }
        if (progress == null) {
            JOptionPane.showMessageDialog(this, "没有找到未完成的考试存档。", "提示",
                    JOptionPane.INFORMATION_MESSAGE);
            refreshSetup();
            return;
        }
        try {
            ExamPaper resumed = examService.resume(bank, progress);
            if (resumed.isExpired()) {
                JOptionPane.showMessageDialog(this,
                        "存档中的剩余时间已经用完，系统将按已作答内容直接判分。",
                        "时间到", JOptionPane.INFORMATION_MESSAGE);
                paper = resumed;
                submitExam(true);
            } else {
                beginExam(resumed, progress.getCurrentIndex());
            }
        } catch (ExamException ex) {
            JOptionPane.showMessageDialog(this, "无法恢复考试：" + ex.getMessage(), "存档异常",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    // ------------------------------------------------------------------
    // 考试页
    // ------------------------------------------------------------------

    private JPanel buildExamCard() {
        JPanel card = new JPanel(new BorderLayout(16, 16));
        card.setOpaque(false);
        card.add(buildExamHeader(), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(16, 0));
        body.setOpaque(false);
        body.add(buildPaletteCard(), BorderLayout.WEST);
        body.add(buildQuestionCard(), BorderLayout.CENTER);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private JComponent buildExamHeader() {
        RoundedPanel bar = new RoundedPanel(new BorderLayout(18, 0), Theme.CARD, 16);
        bar.setBorder(Theme.padding(13, 20, 13, 20));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        examStudentLabel = Theme.label("", Font.BOLD, 16, Theme.TEXT);
        examModeLabel = Theme.label("", Font.PLAIN, 12, Theme.MUTED);
        saveHintLabel = Theme.label("", Font.PLAIN, 11, Theme.MUTED);
        left.add(examStudentLabel);
        left.add(Box.createVerticalStrut(2));
        left.add(examModeLabel);
        left.add(Box.createVerticalStrut(2));
        left.add(saveHintLabel);
        bar.add(left, BorderLayout.WEST);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        progressLabel = Theme.label("", Font.PLAIN, 12, Theme.MUTED);
        progressBar = new JProgressBar(0, 1);
        progressBar.setValue(0);
        progressBar.setPreferredSize(new Dimension(280, 10));
        progressBar.setMaximumSize(new Dimension(320, 10));
        progressBar.setBorder(BorderFactory.createEmptyBorder());
        progressBar.setBackground(new Color(0xE2E8F0));
        progressBar.setForeground(Theme.PRIMARY);
        progressBar.setStringPainted(false);
        center.add(progressLabel);
        center.add(Box.createVerticalStrut(5));
        center.add(progressBar);
        bar.add(center, BorderLayout.CENTER);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        right.setOpaque(false);
        JPanel clock = new JPanel();
        clock.setOpaque(false);
        clock.setLayout(new BoxLayout(clock, BoxLayout.Y_AXIS));
        timerCaption = Theme.label("剩余时间", Font.PLAIN, 11, Theme.MUTED);
        timerLabel = Theme.label("--:--", Font.BOLD, 24, Theme.PRIMARY);
        timerLabel.setFont(Theme.mono(Font.BOLD, 24));
        timerLabel.setAlignmentX(Component.RIGHT_ALIGNMENT);
        timerCaption.setAlignmentX(Component.RIGHT_ALIGNMENT);
        clock.add(timerCaption);
        clock.add(timerLabel);
        right.add(clock);
        javax.swing.JButton saveExit = Theme.ghostButton("保存退出");
        saveExit.setFont(Theme.font(Font.PLAIN, 12));
        saveExit.addActionListener(e -> saveAndExit());
        right.add(saveExit);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private JComponent buildPaletteCard() {
        RoundedPanel paletteCard = new RoundedPanel(new BorderLayout(0, 12), Theme.CARD, 16);
        paletteCard.setBorder(Theme.padding(16, 16, 16, 16));
        paletteCard.setPreferredSize(new Dimension(232, 0));

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        JLabel title = Theme.label("答题卡", Font.BOLD, 16, Theme.TEXT);
        paletteCountLabel = Theme.label("共 0 题", Font.PLAIN, 11, Theme.MUTED);
        titleRow.add(title, BorderLayout.WEST);
        titleRow.add(paletteCountLabel, BorderLayout.EAST);
        paletteCard.add(titleRow, BorderLayout.NORTH);

        palettePanel = new PaletteGrid();
        palettePanel.setOpaque(false);
        JScrollPane paletteScroll = new JScrollPane(palettePanel);
        paletteScroll.setBorder(BorderFactory.createEmptyBorder());
        paletteScroll.setOpaque(false);
        paletteScroll.getViewport().setOpaque(false);
        paletteScroll.getVerticalScrollBar().setUnitIncrement(14);
        paletteScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        paletteCard.add(paletteScroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        JLabel legend = new JLabel("<html><span style='color:#2563EB'>■</span> 当前&nbsp;&nbsp;"
                + "<span style='color:#16A34A'>■</span> 已答&nbsp;&nbsp;"
                + "<span style='color:#CBD5E1'>■</span> 未答</html>");
        legend.setFont(Theme.font(Font.PLAIN, 11));
        legend.setForeground(Theme.MUTED);
        legend.setAlignmentX(Component.LEFT_ALIGNMENT);
        bottom.add(legend);
        bottom.add(Box.createVerticalStrut(12));
        javax.swing.JButton submit = Theme.dangerButton("交 卷");
        submit.setFont(Theme.font(Font.BOLD, 15));
        submit.setAlignmentX(Component.LEFT_ALIGNMENT);
        submit.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        submit.addActionListener(e -> submitExam(false));
        bottom.add(submit);
        paletteCard.add(bottom, BorderLayout.SOUTH);
        return paletteCard;
    }

    private JComponent buildQuestionCard() {
        RoundedPanel questionCard = new RoundedPanel(new BorderLayout(0, 10), Theme.CARD, 16);
        questionCard.setBorder(Theme.padding(20, 24, 16, 24));

        JPanel metaRow = new JPanel(new BorderLayout());
        metaRow.setOpaque(false);
        questionMetaLabel = Theme.label("", Font.BOLD, 15, Theme.PRIMARY);
        answeredLabel = Theme.label("", Font.PLAIN, 12, Theme.MUTED);
        answeredLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        metaRow.add(questionMetaLabel, BorderLayout.WEST);
        metaRow.add(answeredLabel, BorderLayout.EAST);
        questionCard.add(metaRow, BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(Theme.padding(4, 2, 4, 14));
        stemLabel = new JLabel("");
        stemLabel.setFont(Theme.font(Font.BOLD, 19));
        stemLabel.setForeground(Theme.TEXT);
        stemLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(stemLabel);
        content.add(Box.createVerticalStrut(16));
        answerPanel = new JPanel();
        answerPanel.setOpaque(false);
        answerPanel.setLayout(new BoxLayout(answerPanel, BoxLayout.Y_AXIS));
        answerPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(answerPanel);
        content.add(Box.createVerticalStrut(12));

        answerScroll = new JScrollPane(content);
        answerScroll.setBorder(BorderFactory.createEmptyBorder());
        answerScroll.setOpaque(false);
        answerScroll.getViewport().setOpaque(false);
        answerScroll.getVerticalScrollBar().setUnitIncrement(18);
        answerScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        questionCard.add(answerScroll, BorderLayout.CENTER);

        JPanel nav = new JPanel(new BorderLayout());
        nav.setOpaque(false);
        prevButton = Theme.secondaryButton("上一题");
        prevButton.setFont(Theme.font(Font.BOLD, 13));
        prevButton.addActionListener(e -> moveQuestion(-1));
        nextButton = Theme.primaryButton("下一题");
        nextButton.setFont(Theme.font(Font.BOLD, 13));
        nextButton.addActionListener(e -> moveQuestion(1));
        questionCounterLabel = Theme.label("", Font.PLAIN, 12, Theme.MUTED);
        questionCounterLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel navButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        navButtons.setOpaque(false);
        navButtons.add(prevButton);
        navButtons.add(Box.createHorizontalStrut(10));
        navButtons.add(nextButton);
        nav.add(navButtons, BorderLayout.WEST);
        nav.add(questionCounterLabel, BorderLayout.CENTER);
        questionCard.add(nav, BorderLayout.SOUTH);
        return questionCard;
    }

    private void beginExam(ExamPaper newPaper, int startIndex) {
        this.paper = newPaper;
        this.lastResult = null;
        this.submitting = false;
        this.currentIndex = Math.max(0, Math.min(startIndex, newPaper.size() - 1));
        examStudentLabel.setText("考生  " + newPaper.getConfig().getStudentName());
        examModeLabel.setText(newPaper.getConfig().getModeLabel() + "  ·  "
                + newPaper.size() + " 题  ·  "
                + (newPaper.getConfig().getDurationMinutes() <= 0
                ? "不限时" : "限时 " + newPaper.getConfig().getDurationMinutes() + " 分钟"));
        buildPaletteButtons();
        showQuestion(currentIndex);
        startTimer();
        cards.show(cardPanel, "exam");
        if (newPaper.isExpired()) {
            submitExam(true);
        }
    }

    private void buildPaletteButtons() {
        palettePanel.removeAll();
        paletteButtons.clear();
        for (int i = 0; i < paper.size(); i++) {
            PaletteButton button = new PaletteButton(i + 1);
            final int index = i;
            button.addActionListener(e -> showQuestion(index));
            button.setToolTipText("第 " + (i + 1) + " 题：" + paper.getQuestion(i).getTypeLabel());
            paletteButtons.add(button);
            palettePanel.add(button);
        }
        if (paletteCountLabel != null) {
            paletteCountLabel.setText("共 " + paper.size() + " 题");
        }
        palettePanel.revalidate();
        palettePanel.repaint();
    }

    private void showQuestion(int index) {
        if (paper == null) {
            return;
        }
        currentIndex = Math.max(0, Math.min(index, paper.size() - 1));
        Question question = paper.getQuestion(currentIndex);
        loadingQuestion = true;
        questionMetaLabel.setText(String.format(Locale.ROOT, "第 %d 题  ·  %s  ·  %s 分",
                currentIndex + 1, question.getTypeLabel(),
                DurationUtils.formatScore(question.getScore())));
        stemLabel.setText(TextUtils.htmlWithWidth(question.getStem(), 660));
        answerPanel.removeAll();
        optionGroup = null;
        fillField = null;

        if (question instanceof ChoiceQuestion) {
            ChoiceQuestion choice = (ChoiceQuestion) question;
            String saved = AnswerNormalizer.normalizeChoice(paper.getAnswer(choice.getId()));
            optionGroup = new ButtonGroup();
            for (String letter : new String[]{"A", "B", "C", "D"}) {
                JRadioButton option = new JRadioButton();
                option.setOpaque(false);
                option.setFont(Theme.font(Font.PLAIN, 15));
                option.setForeground(Theme.TEXT);
                option.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                option.setAlignmentX(Component.LEFT_ALIGNMENT);
                option.setBorder(Theme.padding(8, 6, 8, 6));
                option.setText("<html><body style='width:620px'><b>" + letter + ".</b> "
                        + TextUtils.htmlEscape(choice.getOption(letter)) + "</body></html>");
                option.setSelected(letter.equals(saved));
                option.addActionListener(e -> {
                    if (loadingQuestion || paper == null) {
                        return;
                    }
                    paper.answer(choice.getId(), letter);
                    onAnswerChanged();
                });
                optionGroup.add(option);
                answerPanel.add(option);
                answerPanel.add(Box.createVerticalStrut(3));
            }
        } else {
            JLabel hint = Theme.label("你的答案（填空）", Font.BOLD, 13, Theme.TEXT);
            hint.setAlignmentX(Component.LEFT_ALIGNMENT);
            answerPanel.add(hint);
            answerPanel.add(Box.createVerticalStrut(6));
            fillField = new JTextField(paper.getAnswer(question.getId()));
            fillField.setFont(Theme.font(Font.PLAIN, 16));
            fillField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            fillField.setPreferredSize(new Dimension(520, 42));
            fillField.setAlignmentX(Component.LEFT_ALIGNMENT);
            fillField.setToolTipText("不区分大小写，忽略空格、全角半角和常见符号差异");
            fillField.getDocument().addDocumentListener(new DocumentListener() {
                private void changed() {
                    if (loadingQuestion || paper == null) {
                        return;
                    }
                    paper.answer(question.getId(), fillField.getText());
                    onAnswerChanged();
                }

                @Override
                public void insertUpdate(DocumentEvent e) {
                    changed();
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    changed();
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                    changed();
                }
            });
            fillField.addActionListener(e -> moveQuestion(1));
            answerPanel.add(fillField);
            answerPanel.add(Box.createVerticalStrut(6));
            JLabel note = Theme.label("提示：答案不区分大小写，并忽略空格与全角/半角差异。",
                    Font.PLAIN, 11, Theme.MUTED);
            note.setAlignmentX(Component.LEFT_ALIGNMENT);
            answerPanel.add(note);
        }

        loadingQuestion = false;
        updatePalette();
        questionCounterLabel.setText((currentIndex + 1) + " / " + paper.size());
        answerScroll.getVerticalScrollBar().setValue(0);
        updateClock();
        SwingUtilities.invokeLater(() -> {
            if (fillField != null) {
                fillField.requestFocusInWindow();
            }
        });
    }

    private void moveQuestion(int delta) {
        if (paper == null) {
            return;
        }
        int target = currentIndex + delta;
        if (target < 0) {
            return;
        }
        if (target >= paper.size()) {
            submitExam(false);
            return;
        }
        showQuestion(target);
    }

    private void onAnswerChanged() {
        updatePalette();
        autoSaveProgress();
    }

    private void updatePalette() {
        if (paper == null) {
            return;
        }
        for (int i = 0; i < paletteButtons.size(); i++) {
            Question question = paper.getQuestion(i);
            paletteButtons.get(i).setState(i == currentIndex, paper.isAnswered(question.getId()));
        }
        int answered = paper.getAnsweredCount();
        progressBar.setMaximum(Math.max(1, paper.size()));
        progressBar.setValue(answered);
        progressLabel.setText("已答 " + answered + " / " + paper.size() + " 题");
        answeredLabel.setText("已答 " + answered + " / " + paper.size());
        prevButton.setEnabled(currentIndex > 0);
        nextButton.setEnabled(paper != null);
        if (currentIndex == paper.size() - 1) {
            nextButton.setText("交卷");
        } else {
            nextButton.setText("下一题");
        }
        questionCounterLabel.setText((currentIndex + 1) + " / " + paper.size());
    }

    private void startTimer() {
        stopTimer();
        timer = new Timer(1000, e -> updateClock());
        timer.start();
        updateClock();
    }

    private void stopTimer() {
        if (timer != null) {
            timer.stop();
            timer = null;
        }
    }

    private void updateClock() {
        if (paper == null) {
            return;
        }
        int remaining = paper.getRemainingSeconds();
        if (remaining < 0) {
            timerCaption.setText("考试计时");
            timerLabel.setText("不限时");
            timerLabel.setForeground(Theme.PRIMARY);
        } else {
            timerCaption.setText("剩余时间");
            timerLabel.setText(DurationUtils.formatClock(remaining));
            timerLabel.setForeground(remaining <= 300 ? Theme.DANGER : Theme.PRIMARY);
        }
        if (remaining == 0 && !submitting) {
            saveHintLabel.setText("时间到，正在自动交卷……");
            saveHintLabel.setForeground(Theme.DANGER);
            submitExam(true);
        }
    }

    private void autoSaveProgress() {
        if (paper == null) {
            return;
        }
        try {
            progressRepository.save(ProgressData.fromPaper(paper, currentIndex));
            saveHintLabel.setText("进度已自动保存 "
                    + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
            saveHintLabel.setForeground(Theme.MUTED);
        } catch (DataAccessException ex) {
            saveHintLabel.setText("自动保存失败：" + TextUtils.truncate(ex.getMessage(), 40));
            saveHintLabel.setForeground(Theme.DANGER);
        }
    }

    private void submitExam(boolean autoSubmit) {
        if (paper == null || submitting) {
            return;
        }
        if (!autoSubmit) {
            int unanswered = paper.getUnansweredCount();
            String message = unanswered > 0
                    ? "还有 " + unanswered + " 道题未作答，确定要交卷吗？"
                    : "所有题目都已作答，确定交卷并自动判分吗？";
            int choice = JOptionPane.showConfirmDialog(this, message, "确认交卷",
                    JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }
        submitting = true;
        stopTimer();
        ExamResult result = examService.grade(paper);
        StringBuilder warnings = new StringBuilder();
        try {
            historyRepository.append(result);
        } catch (DataAccessException ex) {
            warnings.append("历史成绩保存失败：").append(ex.getMessage()).append('\n');
        }
        try {
            progressRepository.clear();
        } catch (DataAccessException ex) {
            warnings.append("考试进度清理失败：").append(ex.getMessage()).append('\n');
        }
        this.lastResult = result;
        this.paper = null;
        submitting = false;
        if (onHistoryChanged != null) {
            onHistoryChanged.run();
        }
        showResult(result);
        if (warnings.length() > 0) {
            JOptionPane.showMessageDialog(this, warnings.toString(), "部分数据保存失败",
                    JOptionPane.WARNING_MESSAGE);
        }
        refreshSetup();
    }

    private void showResult(ExamResult result) {
        resultHost.removeAll();
        ScoreReportPanel panel = new ScoreReportPanel(result, true,
                this::resetToSetup, openHistory);
        JScrollPane scroll = new JScrollPane(panel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        resultHost.add(scroll, BorderLayout.CENTER);
        resultHost.revalidate();
        resultHost.repaint();
        cards.show(cardPanel, "result");
    }

    private void resetToSetup() {
        stopTimer();
        paper = null;
        lastResult = null;
        submitting = false;
        resultHost.removeAll();
        resultHost.revalidate();
        resultHost.repaint();
        cards.show(cardPanel, "setup");
        refreshSetup();
    }

    private void saveAndExit() {
        if (paper == null) {
            resetToSetup();
            return;
        }
        try {
            progressRepository.save(ProgressData.fromPaper(paper, currentIndex));
            JOptionPane.showMessageDialog(this,
                    "考试进度已保存。\n下次打开软件后，可在“参加考试”页点击“继续上次考试”。",
                    "保存成功", JOptionPane.INFORMATION_MESSAGE);
            resetToSetup();
        } catch (DataAccessException ex) {
            JOptionPane.showMessageDialog(this, "保存进度失败：" + ex.getMessage(),
                    "保存失败", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** 窗口关闭前调用：返回 true 表示可以退出。 */
    public boolean confirmExit() {
        if (paper == null) {
            return true;
        }
        String[] options = {"保存进度并退出", "放弃并退出", "取消"};
        int choice = JOptionPane.showOptionDialog(this,
                "考试尚未交卷，是否保存当前进度？",
                "退出确认", JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE,
                null, options, options[0]);
        if (choice == 0) {
            try {
                progressRepository.save(ProgressData.fromPaper(paper, currentIndex));
                return true;
            } catch (DataAccessException ex) {
                int confirm = JOptionPane.showConfirmDialog(this,
                        "保存进度失败：" + ex.getMessage() + "\n仍要退出吗？",
                        "保存失败", JOptionPane.YES_NO_OPTION, JOptionPane.ERROR_MESSAGE);
                return confirm == JOptionPane.YES_OPTION;
            }
        }
        if (choice == 1) {
            try {
                progressRepository.clear();
            } catch (DataAccessException ignored) {
                // 放弃退出时即使删除失败也不阻止关闭。
            }
            return true;
        }
        return false;
    }

    /** 供测试或外部刷新使用。 */
    public void refresh() {
        refreshSetup();
    }

    /** 设置页滚动容器：宽度跟随视口，高度按内容增长。 */
    private static final class SetupScrollPanel extends JPanel implements javax.swing.Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
            return Math.max(18, visibleRect.height - 18);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    /** 自适应宽度的题号网格；高度按内容计算，避免按钮被纵向拉伸。 */
    private static final class PaletteGrid extends JPanel implements javax.swing.Scrollable {
        PaletteGrid() {
            setOpaque(false);
            setLayout(new GridLayout(0, 5, 6, 6));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
            return Math.max(16, visibleRect.height - 16);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    /** 答题卡上的题号按钮，自绘三种状态。 */
    private static final class PaletteButton extends JToggleButton {
        private final int number;
        private boolean answered;

        PaletteButton(int number) {
            this.number = number;
            setText(String.valueOf(number));
            setPreferredSize(new Dimension(34, 34));
            setMinimumSize(new Dimension(34, 34));
            setFocusable(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        void setState(boolean current, boolean answered) {
            this.answered = answered;
            setSelected(current);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill;
            Color border;
            Color text;
            if (isSelected()) {
                fill = Theme.PRIMARY;
                border = Theme.PRIMARY;
                text = Color.WHITE;
            } else if (answered) {
                fill = Theme.SUCCESS_LIGHT;
                border = new Color(0x86EFAC);
                text = Theme.SUCCESS;
            } else {
                fill = Theme.CARD;
                border = Theme.BORDER;
                text = Theme.MUTED;
            }
            if (!isSelected() && getModel().isRollover()) {
                fill = new Color(0xEFF6FF);
                border = new Color(0xBFDBFE);
            }
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 9, 9);
            g2.setColor(border);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 9, 9);
            g2.setColor(text);
            g2.setFont(Theme.font(Font.BOLD, 13));
            FontMetrics metrics = g2.getFontMetrics();
            String label = String.valueOf(number);
            int x = (getWidth() - metrics.stringWidth(label)) / 2;
            int y = (getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
            g2.drawString(label, x, y);
            g2.dispose();
        }
    }
}
