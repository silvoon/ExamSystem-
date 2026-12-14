package com.exam.ui.swing;

import com.exam.model.ExamResult;
import com.exam.storage.DataPaths;
import com.exam.storage.HistoryRepository;
import com.exam.util.DataAccessException;
import com.exam.util.FileUtils;
import com.exam.util.TextUtils;

import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowSorter;
import javax.swing.SortOrder;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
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
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 历史成绩页：表格展示、姓名/模式筛选、排序、详情、导出与清空。
 */
public class HistoryPanel extends JPanel {

    private final HistoryRepository repository;
    private final DataPaths paths;
    private final HistoryTableModel model;
    private final JTable table;
    private final JLabel statsLabel;
    private final JLabel warningLabel;
    private final JTextField keywordField;

    public HistoryPanel(HistoryRepository repository, DataPaths paths) {
        this.repository = repository;
        this.paths = paths;
        setLayout(new BorderLayout(0, 14));
        setBackground(Theme.BG);
        setBorder(Theme.padding(16, 22, 14, 22));

        RoundedPanel top = new RoundedPanel(new BorderLayout(0, 12), Theme.CARD, 16);
        top.setBorder(Theme.padding(16, 20, 14, 20));
        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.add(Theme.label("历史成绩", Font.BOLD, 18, Theme.TEXT), BorderLayout.WEST);
        statsLabel = Theme.label("", Font.PLAIN, 12, Theme.MUTED);
        statsLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        titleRow.add(statsLabel, BorderLayout.EAST);
        top.add(titleRow, BorderLayout.NORTH);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filters.setOpaque(false);
        keywordField = new JTextField();
        keywordField.setFont(Theme.font(Font.PLAIN, 14));
        keywordField.setPreferredSize(new Dimension(280, 34));
        keywordField.setToolTipText("按考生姓名、模式或等级筛选");
        javax.swing.JButton refresh = Theme.primaryButton("刷新");
        refresh.setFont(Theme.font(Font.BOLD, 13));
        refresh.addActionListener(e -> reload());
        javax.swing.JButton clear = Theme.dangerButton("清空历史");
        clear.setFont(Theme.font(Font.BOLD, 13));
        clear.addActionListener(e -> clearHistory());
        filters.add(Theme.label("筛选", Font.PLAIN, 13, Theme.MUTED));
        filters.add(keywordField);
        filters.add(refresh);
        filters.add(clear);
        warningLabel = Theme.label("", Font.PLAIN, 12, Theme.WARNING);
        filters.add(warningLabel);
        top.add(filters, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        model = new HistoryTableModel(new ArrayList<>());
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
        int[] widths = {150, 100, 90, 80, 80, 80, 100, 100, 70};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.setDefaultRenderer(Object.class, new HistoryRenderer());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    showDetail();
                }
            }
        });
        TableRowSorter<HistoryTableModel> sorter = new TableRowSorter<>(model);
        table.setRowSorter(sorter);
        sorter.setSortKeys(java.util.Collections.singletonList(
                new RowSorter.SortKey(0, SortOrder.DESCENDING)));

        RoundedPanel tableCard = new RoundedPanel(new BorderLayout(0, 10), Theme.CARD, 16);
        tableCard.setBorder(Theme.padding(14, 16, 12, 16));
        JPanel tableHeader = new JPanel(new BorderLayout());
        tableHeader.setOpaque(false);
        tableHeader.add(Theme.label("成绩记录（点击表头可排序）", Font.BOLD, 15, Theme.TEXT),
                BorderLayout.WEST);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        javax.swing.JButton detail = Theme.secondaryButton("查看成绩单");
        detail.setFont(Theme.font(Font.BOLD, 13));
        detail.addActionListener(e -> showDetail());
        javax.swing.JButton export = Theme.secondaryButton("导出");
        export.setFont(Theme.font(Font.BOLD, 13));
        export.addActionListener(e -> exportSelected());
        buttons.add(detail);
        buttons.add(export);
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
        reload();
    }

    public void reload() {
        try {
            List<ExamResult> results = repository.loadAll();
            model.setData(results);
            updateStats();
            List<String> warnings = repository.getLastWarnings();
            if (warnings.isEmpty()) {
                warningLabel.setText("");
                warningLabel.setToolTipText(null);
            } else {
                warningLabel.setText("有 " + warnings.size() + " 处损坏记录已跳过");
                warningLabel.setToolTipText(String.join("\n", warnings));
            }
            applyFilter();
        } catch (DataAccessException ex) {
            warningLabel.setText("读取失败：" + TextUtils.truncate(ex.getMessage(), 40));
            model.setData(new ArrayList<>());
            statsLabel.setText("读取失败");
        }
    }

    private void applyFilter() {
        String keyword = keywordField.getText();
        if (keyword == null || keyword.trim().isEmpty()) {
            model.clearFilter();
        } else {
            model.filter(keyword.trim());
        }
        updateStats();
    }

    private void updateStats() {
        int total = model.getAll().size();
        int shown = model.getRowCount();
        String text = total == 0 ? "暂无历史成绩"
                : "共 " + total + " 条记录" + (shown != total ? "，当前显示 " + shown + " 条" : "");
        statsLabel.setText(text);
    }

    private ExamResult selectedResult() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        return model.getResult(table.convertRowIndexToModel(viewRow));
    }

    private void showDetail() {
        ExamResult result = selectedResult();
        if (result == null) {
            JOptionPane.showMessageDialog(this, "请先选择一条成绩记录。", "提示",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "成绩单 · " + result.getStudentName()
                + " · " + result.getSubmittedAtDisplay(), JDialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new BorderLayout());
        dialog.getContentPane().setBackground(Theme.BG);
        ScoreReportPanel panel = new ScoreReportPanel(result, false, null, null);
        JScrollPane scroll = new JScrollPane(panel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setOpaque(false);
        scroll.setOpaque(false);
        dialog.add(scroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bottom.setOpaque(false);
        bottom.setBorder(Theme.padding(0, 18, 14, 18));
        javax.swing.JButton close = Theme.primaryButton("关闭");
        close.addActionListener(e -> dialog.dispose());
        bottom.add(close);
        dialog.add(bottom, BorderLayout.SOUTH);

        dialog.setSize(980, 720);
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
    }

    private void exportSelected() {
        ExamResult result = selectedResult();
        if (result == null) {
            JOptionPane.showMessageDialog(this, "请先选择一条成绩记录。", "提示",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Path defaultDir = paths.getHome().resolve("exports");
        JFileChooser chooser = new JFileChooser(defaultDir.toFile());
        chooser.setDialogTitle("导出成绩单");
        chooser.setFileFilter(new FileNameExtensionFilter("文本文件 (*.txt)", "txt"));
        chooser.setSelectedFile(defaultDir.resolve("成绩单_"
                + FileUtils.safeFileName(result.getStudentName()) + "_"
                + result.getId() + ".txt").toFile());
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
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

    private void clearHistory() {
        if (model.getAll().isEmpty()) {
            JOptionPane.showMessageDialog(this, "当前没有历史成绩。", "提示",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "确定要清空全部 " + model.getAll().size() + " 条历史成绩吗？\n此操作不可恢复。",
                "清空历史成绩", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            repository.clear();
            reload();
        } catch (DataAccessException ex) {
            JOptionPane.showMessageDialog(this, "清空失败：" + ex.getMessage(),
                    "清空失败", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** 历史成绩表模型。 */
    private static final class HistoryTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {
                "交卷时间", "考生", "模式", "得分", "满分", "正确率", "正确 / 总题", "用时", "等级"
        };
        private List<ExamResult> all = new ArrayList<>();
        private List<ExamResult> data = new ArrayList<>();

        HistoryTableModel(List<ExamResult> data) {
            setData(data);
        }

        void setData(List<ExamResult> data) {
            this.all = new ArrayList<>(data);
            this.data = new ArrayList<>(data);
            fireTableDataChanged();
        }

        List<ExamResult> getAll() {
            return all;
        }

        void clearFilter() {
            data = new ArrayList<>(all);
            fireTableDataChanged();
        }

        void filter(String keyword) {
            String key = keyword.toLowerCase(Locale.ROOT);
            List<ExamResult> filtered = new ArrayList<>();
            for (ExamResult result : all) {
                if (result.getStudentName().toLowerCase(Locale.ROOT).contains(key)
                        || result.getModeLabel().toLowerCase(Locale.ROOT).contains(key)
                        || result.getGrade().toLowerCase(Locale.ROOT).contains(key)
                        || result.getSubmittedAtDisplay().contains(key)) {
                    filtered.add(result);
                }
            }
            data = filtered;
            fireTableDataChanged();
        }

        ExamResult getResult(int row) {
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
            ExamResult result = data.get(rowIndex);
            switch (columnIndex) {
                case 0:
                    return result.getSubmittedAtDisplay();
                case 1:
                    return result.getStudentName();
                case 2:
                    return result.getMode() == com.exam.model.ExamMode.MIXED ? "混合" : "选择题";
                case 3:
                    return result.getScore();
                case 4:
                    return result.getFullScore();
                case 5:
                    return result.getPercentDisplay();
                case 6:
                    return result.getCorrectCount() + " / " + result.getTotalCount();
                case 7:
                    return result.getUsedDisplay();
                case 8:
                    return result.getGrade();
                default:
                    return "";
            }
        }
    }

    /** 表格配色。 */
    private static final class HistoryRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            Component component = super.getTableCellRendererComponent(table, value,
                    isSelected, hasFocus, row, column);
            HistoryTableModel model = (HistoryTableModel) table.getModel();
            ExamResult result = model.getResult(table.convertRowIndexToModel(row));
            setToolTipText("成绩单编号：" + result.getId());
            if (isSelected) {
                component.setBackground(new Color(0xEFF6FF));
                component.setForeground(Theme.TEXT);
            } else {
                component.setBackground(row % 2 == 0 ? Theme.CARD : new Color(0xFAFCFE));
                component.setForeground(Theme.TEXT);
            }
            if (column == 8) {
                setForeground(result.isPassed() ? Theme.SUCCESS : Theme.DANGER);
            }
            if (column == 3 || column == 5) {
                setForeground(Theme.PRIMARY);
            }
            if (column == 3 || column == 4) {
                setHorizontalAlignment(SwingConstants.RIGHT);
            } else {
                setHorizontalAlignment(SwingConstants.LEFT);
            }
            return component;
        }
    }
}
