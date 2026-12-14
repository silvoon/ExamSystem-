package com.exam.ui.swing;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import java.awt.BorderLayout;
import java.awt.Font;

/**
 * 使用说明页：把运行方式、功能、文件结构和题库格式写进界面，方便演示和答辩。
 */
public class HelpPanel extends JPanel {

    public HelpPanel() {
        setLayout(new BorderLayout());
        setBackground(Theme.BG);
        setBorder(Theme.padding(16, 22, 14, 22));

        JTextPane pane = new JTextPane();
        pane.setContentType("text/html");
        pane.setEditable(false);
        pane.setOpaque(true);
        pane.setBackground(Theme.CARD);
        pane.setBorder(Theme.padding(24, 30, 24, 30));
        pane.setFont(Theme.font(Font.PLAIN, 14));
        pane.setText(html());
        pane.setCaretPosition(0);

        JScrollPane scroll = new JScrollPane(pane);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(18);
        add(scroll, BorderLayout.CENTER);
    }

    private String html() {
        return "<html><head><style>"
                + "body{font-family:'Microsoft YaHei UI','Microsoft YaHei',sans-serif;color:#0F172A;font-size:14px;line-height:1.7;}"
                + "h1{font-size:23px;color:#0F172A;margin:0 0 6px 0;}"
                + "h2{font-size:16px;color:#1D4ED8;margin:22px 0 6px 0;}"
                + "p{margin:6px 0;color:#334155;}"
                + "ul{margin:4px 0 4px 20px;color:#334155;}"
                + "li{margin:3px 0;}"
                + "code{font-family:Consolas,monospace;background:#F1F5F9;color:#1D4ED8;padding:1px 5px;}"
                + "pre{font-family:Consolas,monospace;background:#F8FAFC;border:1px solid #E2E8F0;padding:12px 14px;color:#334155;font-size:12px;line-height:1.5;}"
                + ".tag{color:#2563EB;font-weight:bold;}"
                + ".muted{color:#64748B;}"
                + "</style></head><body>"
                + "<h1>在线考试系统（单机版）</h1>"
                + "<p class='muted'>计算机组成原理 · 纯 Java SE · Swing + 控制台双界面 · 文件持久化</p>"

                + "<h2>一、两种启动方式</h2>"
                + "<ul>"
                + "<li><span class='tag'>图形界面（默认）：</span>双击 <code>run-gui.bat</code>，"
                + "或在 VSCode 中按 <code>F5</code> 选择“运行 GUI 考试系统”。</li>"
                + "<li><span class='tag'>控制台版：</span>双击 <code>run-console.bat</code>，"
                + "或在 VSCode 终端执行 <code>java -cp out com.exam.Main --console</code>。</li>"
                + "<li>打包后的程序：<code>java -jar dist/ExamSystem.jar</code>。</li>"
                + "</ul>"

                + "<h2>二、主要功能</h2>"
                + "<ul>"
                + "<li><b>随机抽题：</b>从题库中随机抽取指定数量的选择题、填空题，不重复。</li>"
                + "<li><b>在线答题：</b>答题卡显示已答/未答状态，支持上一题、下一题、跳题修改。</li>"
                + "<li><b>自动判分：</b>选择题按选项判定；填空题忽略大小写、空格、全角半角和常见符号差异。</li>"
                + "<li><b>成绩单：</b>得分、得分率、等级、逐题答案与解析，可导出为 UTF-8 文本文件。</li>"
                + "<li><b>历史成绩：</b>自动记录交卷时间、分数、用时，支持筛选、排序、查看和导出。</li>"
                + "<li><b>存档/读档：</b>每答一题自动保存进度；关闭窗口时也可以保存，下次继续作答。</li>"
                + "</ul>"

                + "<h2>三、答题操作</h2>"
                + "<ul>"
                + "<li>选择题点击 A/B/C/D；填空题直接输入文字。</li>"
                + "<li>右侧答题卡可快速跳转，绿色表示已答，蓝色表示当前题。</li>"
                + "<li>最后一道题的“下一题”会变成“交卷”；也可以点击答题卡下方的“交卷”。</li>"
                + "<li>控制台版命令：<code>#s</code> 跳过、<code>#q</code> 保存退出、<code>#?</code> 帮助。</li>"
                + "</ul>"

                + "<h2>四、文件说明</h2>"
                + "<pre>ExamSystem/\n"
                + "├─ src/                         Java 源代码（按 model / bank / exam / storage / ui 分层）\n"
                + "├─ resources/questions.txt      题库（UTF-8 文本，可直接编辑）\n"
                + "├─ data/history.txt             历史成绩（程序自动维护）\n"
                + "├─ data/progress.txt            未完成考试存档（交卷后自动删除）\n"
                + "├─ exports/                     导出的成绩单\n"
                + "├─ build.ps1 / run-*.bat        编译与运行脚本\n"
                + "└─ README.md                    课程设计说明</pre>"

                + "<h2>五、题库格式</h2>"
                + "<p>题库文件是 UTF-8 纯文本，<code>[单选]</code> / <code>[填空]</code> 开始一道题，"
                + "以 <code>#</code> 开头的是注释：</p>"
                + "<pre>[单选] C001\n"
                + "在Cache的写策略中，写未命中且不调入Cache的方式称为______。\n"
                + "A. 写直达\nB. 写回\nC. 写分配\nD. 非写分配\n"
                + "答案: D\n分值: 2\n解析: 写未命中时不分配Cache块，直接写主存。\n\n"
                + "[填空] F001\nIEEE 754单精度格式的阶码用______码表示。\n"
                + "答案: 移 | 移码\n分值: 2\n解析: 阶码采用移码表示。</pre>"
                + "<p>填空题答案行可以用 <code>|</code> 分隔多个可接受写法。修改题库后重启程序即可生效。</p>"

                + "<h2>六、数据与异常处理</h2>"
                + "<ul>"
                + "<li>所有文件读写都使用 UTF-8；保存采用“临时文件 + 原子替换”，降低写坏数据的风险。</li>"
                + "<li>题库格式错误会提示文件名和行号；历史文件中的损坏记录会跳过并给出提示。</li>"
                + "<li>考生姓名、抽题数量、限时等输入都会校验，非法输入不会进入考试流程。</li>"
                + "</ul>"
                + "<p class='muted'>提示：本项目的“题库来源”是工作区中的《计算机组成原理参考题库.docx》，"
                + "已整理为 resources/questions.txt（50 道选择题 + 50 道填空题）。</p>"
                + "</body></html>";
    }
}
