package com.exam.ui.swing;

import com.exam.bank.QuestionBank;
import com.exam.model.ChoiceQuestion;
import com.exam.model.Question;
import com.exam.model.QuestionType;
import com.exam.util.DurationUtils;
import com.exam.util.TextUtils;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

/**
 * 题库浏览页：按题型、关键字筛选，点击查看完整题干、答案与解析。
 */
public class BankPanel extends JPanel {

    private final QuestionBank bank;
    private final JTable table;
    private final BankTableModel model;
    private final JLabel statsLabel;
    private final JTextField keywordField;
    private final JComboBox<String> typeBox;

    public BankPanel(QuestionBank bank) {
        this.bank = bank;
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.BG);
        setBorder(Theme.padding(16, 22, 14, 22));

        RoundedPanel top = new RoundedPanel(new BorderLayout(0, 12), Theme.CARD, 16);
        top.setBorder(Theme.padding(16, 20, 14, 20));
        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.add(Theme.label("题库浏览", Font.BOLD, 18, Theme.TEXT), BorderLayout.WEST);
        statsLabel = Theme.label("", Font.PLAIN, 12, Theme.MUTED);
        statsLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        titleRow.add(statsLabel, BorderLayout.EAST);
        top.add(titleRow, BorderLayout.NORTH);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filters.setOpaque(false);
        typeBox = new JComboBox<>(new String[]{"全部题型", "选择题", "填空题"});
        typeBox.setFont(Theme.font(Font.PLAIN, 14));
        typeBox.setPreferredSize(new Dimension(120, 34));
        keywordField = new JTextField();
        keywordField.setFont(Theme.font(Font.PLAIN, 14));
        keywordField.setPreferredSize(new Dimension(280, 34));
        keywordField.setToolTipText("可搜索编号、题干、选项、答案和解析");
        javax.swing.JButton search = Theme.primaryButton("筛选");
        search.setFont(Theme.font(Font.BOLD, 13));
        search.addActionListener(e -> applyFilter());
        javax.swing.JButton reset = Theme.secondaryButton("重置");
        reset.setFont(Theme.font(Font.BOLD, 13));
        reset.addActionListener(e -> {
            keywordField.setText("");
            typeBox.setSelectedIndex(0);
            applyFilter();
        });
        filters.add(Theme.label("题型", Font.PLAIN, 13, Theme.MUTED));
        filters.add(typeBox);
        filters.add(Theme.label("关键字", Font.PLAIN, 13, Theme.MUTED));
        filters.add(keywordField);
        filters.add(search);
        filters.add(reset);
        top.add(filters, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        model = new BankTableModel(bank.getQuestions());
        table = new JTable(model);
        table.setFont(Theme.font(Font.PLAIN, 13));
        table.setRowHeight(34);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(new Color(0xF1F5F9));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(new Color(0xEFF6FF));
        table.setSelectionForeground(Theme.TEXT);
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(0, 34));
        table.getColumnModel().getColumn(0).setPreferredWidth(64);
        table.getColumnModel().getColumn(1).setPreferredWidth(70);
        table.getColumnModel().getColumn(2).setPreferredWidth(58);
        table.getColumnModel().getColumn(3).setPreferredWidth(560);
        table.getColumnModel().getColumn(4).setPreferredWidth(240);
        table.setDefaultRenderer(Object.class, new BankRenderer());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    showDetail();
                }
            }
        });

        TableRowSorter<BankTableModel> sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        sorter.setSortKeys(java.util.Collections.singletonList(
                new RowSorter.SortKey(0, SortOrder.ASCENDING)));

        RoundedPanel tableCard = new RoundedPanel(new BorderLayout(0, 10), Theme.CARD, 16);
        tableCard.setBorder(Theme.padding(14, 16, 12, 16));
        JPanel tableHeader = new JPanel(new BorderLayout());
        tableHeader.setOpaque(false);
        tableHeader.add(Theme.label("题目列表", Font.BOLD, 16, Theme.TEXT), BorderLayout.WEST);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        javax.swing.JButton detail = Theme.secondaryButton("查看详情");
        detail.setFont(Theme.font(Font.BOLD, 13));
        detail.addActionListener(e -> showDetail());
        buttons.add(detail);
        tableHeader.add(buttons, BorderLayout.EAST);
        tableCard.add(tableHeader, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        tableCard.add(scroll, BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        keywordField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });
        typeBox.addActionListener(e -> applyFilter());
        applyFilter();
    }

    private void applyFilter() {
        QuestionType type = null;
        if (typeBox.getSelectedIndex() == 1) {
            type = QuestionType.CHOICE;
        } else if (typeBox.getSelectedIndex() == 2) {
            type = QuestionType.FILL_BLANK;
        }
        String keyword = keywordField.getText();
        List<Question> filtered = bank.search(keyword, type);
        model.setData(filtered);
        statsLabel.setText("共 " + filtered.size() + " 道  ·  题库总数 " + bank.size()
                + " 道（选择 " + bank.count(QuestionType.CHOICE) + " / 填空 "
                + bank.count(QuestionType.FILL_BLANK) + "）  ·  总分 "
                + DurationUtils.formatScore(bank.totalScore()) + " 分");
    }

    private void showDetail() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "请先在表格中选择一道题目。", "提示",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        Question question = model.getQuestion(modelRow);
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "题目详情 · " + question.getId(),
                JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(Theme.BG);

        JTextArea area = new JTextArea(buildDetailText(question));
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.font(Font.PLAIN, 14));
        area.setForeground(Theme.TEXT);
        area.setBackground(Theme.CARD);
        area.setBorder(Theme.padding(18, 20, 18, 20));
        area.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createEmptyBorder(14, 18, 8, 18));
        dialog.add(scroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bottom.setOpaque(false);
        bottom.setBorder(Theme.padding(0, 18, 14, 18));
        javax.swing.JButton close = Theme.primaryButton("关闭");
        close.addActionListener(e -> dialog.dispose());
        bottom.add(close);
        dialog.add(bottom, BorderLayout.SOUTH);
        dialog.setSize(720, 560);
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    private String buildDetailText(Question question) {
        StringBuilder text = new StringBuilder();
        text.append("编号：").append(question.getId())
                .append("        题型：").append(question.getTypeLabel())
                .append("        分值：").append(DurationUtils.formatScore(question.getScore()))
                .append(" 分\n");
        text.append("----------------------------------------------------------------\n");
        text.append(question.getStem()).append("\n\n");
        if (question instanceof ChoiceQuestion) {
            ChoiceQuestion choice = (ChoiceQuestion) question;
            for (String letter : new String[]{"A", "B", "C", "D"}) {
                text.append(letter).append(". ").append(choice.getOption(letter)).append('\n');
            }
            text.append('\n');
        }
        text.append("正确答案：").append(question.getCorrectAnswerDisplay()).append('\n');
        if (!question.getExplanation().isEmpty()) {
            text.append("\n解析：").append(question.getExplanation()).append('\n');
        }
        return text.toString();
    }

    /** 题库表模型。 */
    private static final class BankTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"编号", "题型", "分值", "题干", "答案"};
        private List<Question> data;

        BankTableModel(List<Question> data) {
            this.data = new ArrayList<>(data);
        }

        void setData(List<Question> data) {
            this.data = new ArrayList<>(data);
            fireTableDataChanged();
        }

        Question getQuestion(int row) {
            return data.get(row);
        }

        @Override
        public int getRowCount() {
            return data.size();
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
            Question question = data.get(rowIndex);
            switch (columnIndex) {
                case 0:
                    return question.getId();
                case 1:
                    return question.getTypeLabel();
                case 2:
                    return DurationUtils.formatScore(question.getScore());
                case 3:
                    return question.getShortStem(70);
                case 4:
                    return TextUtils.truncate(question.getCorrectAnswerDisplay(), 30);
                default:
                    return "";
            }
        }
    }

    /** 表格配色与提示。 */
    private static final class BankRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component component = super.getTableCellRendererComponent(table, value,
                    isSelected, hasFocus, row, column);
            BankTableModel model = (BankTableModel) table.getModel();
            Question question = model.getQuestion(table.convertRowIndexToModel(row));
            setToolTipText("<html><body style='width:420px'>"
                    + TextUtils.htmlEscape(question.getStem()) + "</body></html>");
            if (isSelected) {
                component.setBackground(new Color(0xEFF6FF));
                component.setForeground(Theme.TEXT);
            } else {
                component.setBackground(row % 2 == 0 ? Theme.CARD : new Color(0xFAFCFE));
                component.setForeground(Theme.TEXT);
            }
            if (column == 1) {
                setForeground(question.getType() == QuestionType.CHOICE
                        ? Theme.PRIMARY : Theme.WARNING);
            }
            if (column == 4) {
                setForeground(Theme.SUCCESS);
            }
            return component;
        }
    }
}
