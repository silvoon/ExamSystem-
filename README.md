# 在线考试系统（单机版）

> Java 课程大作业 · 计算机组成原理题库 · 纯 Java SE · Swing + 控制台双界面

一个可以在单机上完整运行的答题系统：从题库随机抽题，考生作答后自动判分，生成成绩单，并把历史成绩和未完成进度保存到本地文件。项目不使用任何第三方框架，只用 JDK 自带的 Java SE 与 Swing 实现。

---

## 一、功能一览

| 课程要求 | 本项目实现 |
| --- | --- |
| 选择题题库 | 内置 50 道计算机组成原理单选题，另有 50 道填空题可组成混合卷 |
| 随机抽题 | 使用 `Collections.shuffle` 从题库随机抽取，题量、题型可配置，不重复 |
| 答题 | Swing 图形界面 + 控制台菜单两种答题方式，支持跳题、修改、答题卡 |
| 自动判分 | 单选按选项判分；填空支持同义答案，忽略大小写、空格、全角/半角差异 |
| 输出成绩单 | 控制台文本成绩单 + Swing 成绩单页，可导出 UTF-8 `.txt` 文件 |
| 记录历史成绩 | 交卷后自动写入 `data/history.txt`，支持筛选、排序、查看详情、导出、清空 |
| 纯 Java SE、无框架 | 仅使用 JDK 标准库；文件 IO 持久化，不依赖数据库或 Maven |
| 面向对象与封装 | 抽象类、继承、多态、接口/枚举、Repository 分层，字段私有 + 方法访问 |
| 集合存储数据 | `List`、`Map`、`Set`、`EnumMap`、`LinkedHashMap` 等 |
| 异常处理 | 自定义受检异常体系；输入校验、题库格式错误、文件读写失败均有友好提示 |
| 加分项：Swing | 完整图形界面：设置、答题卡、倒计时、成绩单、题库、历史、使用说明 |
| 加分项：排序/筛选 | 题库关键字/题型筛选、历史按时间/分数/姓名排序、表格点击表头排序 |
| 加分项：控制台菜单循环 | 主菜单、题库分页浏览、历史成绩菜单、答题命令系统 |
| 加分项：存档/读档 | 每答一题自动保存进度，可“保存退出”，下次从主菜单继续考试 |

额外实现：限时自动交卷、答题进度自动保存、成绩单导出、题目解析、成绩等级、文件原子写入、题库损坏行号提示等。

---

## 二、界面预览

### 1. 考试设置与开始页

![考试设置](docs/setup.png)

### 2. 答题页（答题卡 + 倒计时）

![答题页](docs/exam.png)

### 3. 填空题答题

![填空题](docs/mixed.png)

### 4. 自动判分与成绩单

![成绩单](docs/result.png)

### 5. 历史成绩

![历史成绩](docs/history.png)

### 6. 题库浏览与筛选

![题库浏览](docs/bank.png)

---

## 三、快速开始

### 环境要求

- JDK 11 或更高版本（本项目源码使用 Java 11 兼容语法；在 JDK 26 上通过 `--release 11` 编译验证）
- Windows / macOS / Linux 均可运行；VSCode 配置以 Windows 为例
- 不需要 Maven、Gradle 或任何第三方 JAR

### 方式 A：在 VSCode 中运行（推荐）

1. 用 VSCode 打开本项目文件夹 `ExamSystem`。
2. 安装推荐扩展（打开项目时 VSCode 会提示）：`vscjava.vscode-java-pack`、`redhat.java`、`vscjava.vscode-java-debug`。
3. 按 `F5`，在运行配置中选择：
   - **运行 GUI 考试系统**
   - **运行 控制台版**
   - **运行 自动化测试**
4. 也可以按 `Ctrl+Shift+B` 执行 `build project` 编译任务，或使用终端运行 `run-gui.bat`。

`.vscode` 中已经配置好：

- `java.project.sourcePaths = ["src"]`、`java.project.outputPath = "out"`
- 三个调试入口（GUI / 控制台 / 测试）
- 编译任务 `build project`，对应 `build.ps1`

### 方式 B：双击脚本

```bat
build.bat          :: 编译并打包 dist\ExamSystem.jar
run-gui.bat        :: 启动图形界面
run-console.bat    :: 启动控制台版
test.bat           :: 运行 395 项自动化检查
```

### 方式 C：命令行

```bat
:: 在项目根目录执行构建脚本（会编译、复制题库并打包 JAR）
powershell -NoProfile -ExecutionPolicy Bypass -File build.ps1

:: 运行 GUI
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp out com.exam.Main --gui

:: 运行控制台
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp out com.exam.Main --console

:: 运行测试
java -Dstdout.encoding=UTF-8 -cp out com.exam.test.ExamSystemTest
```

### 方式 D：可执行 JAR

```bat
java -jar dist\ExamSystem.jar
java -jar dist\ExamSystem.jar --console
```

JAR 内已打包题库资源；从任意目录启动时，如果当前目录找不到 `resources/questions.txt`，会自动使用 JAR 内置题库。数据目录默认是“当前工作目录/data”，可用 `--data` 指定。

### 命令行参数

| 参数 | 说明 |
| --- | --- |
| `--gui` | 启动图形界面（默认） |
| `--console` | 启动控制台菜单版 |
| `--bank <文件>` | 指定题库文件，默认 `resources/questions.txt` |
| `--data <目录>` | 指定数据目录，默认 `data` |
| `--seed <整数>` | 指定随机种子，便于复现某次抽题 |
| `--help` | 显示帮助 |

---

## 四、目录结构

```text
ExamSystem/
├─ src/com/exam/
│  ├─ Main.java                    程序入口，命令行参数解析
│  ├─ model/                       领域模型
│  │  ├─ Question.java             抽象题目基类
│  │  ├─ ChoiceQuestion.java       单选题
│  │  ├─ FillBlankQuestion.java    填空题（支持多个可接受答案）
│  │  ├─ QuestionType.java         题型枚举
│  │  ├─ ExamMode.java             考试模式枚举
│  │  ├─ ExamConfig.java           考试配置 + 输入校验
│  │  ├─ ExamPaper.java            作答中的试卷、计时、答案
│  │  ├─ QuestionResult.java       单题结果快照
│  │  └─ ExamResult.java           整场成绩单，同时作为历史记录
│  ├─ bank/
│  │  ├─ QuestionBank.java         List/Map 题库、筛选、随机抽题
│  │  └─ QuestionBankLoader.java   题库文本解析器（带行号报错）
│  ├─ exam/
│  │  └─ ExamService.java          抽题、判分、恢复进度的业务服务
│  ├─ storage/
│  │  ├─ DataPaths.java            题库/数据目录解析
│  │  ├─ HistoryRepository.java    历史成绩读写（原子替换）
│  │  ├─ ProgressRepository.java   未完成考试存档/读档
│  │  └─ ProgressData.java         进度快照
│  ├─ ui/
│  │  ├─ ConsoleApp.java           控制台菜单版
│  │  └─ swing/
│  │     ├─ MainFrame.java         主窗口、顶部品牌栏、标签页
│  │     ├─ ExamPanel.java         设置、答题、成绩单三卡片
│  │     ├─ BankPanel.java         题库浏览与筛选
│  │     ├─ HistoryPanel.java      历史成绩表格
│  │     ├─ ScoreReportPanel.java  成绩单面板（结果页/历史详情共用）
│  │     ├─ HelpPanel.java         使用说明页
│  │     ├─ Theme.java             颜色、字体、全局 Swing 主题
│  │     ├─ FlatButton.java        自绘圆角按钮
│  │     └─ RoundedPanel.java      圆角卡片容器
│  ├─ test/
│  │  └─ ExamSystemTest.java       无 JUnit 依赖的自动化测试
│  └─ util/                        异常、答案归一化、时间/文本/报告工具
├─ resources/questions.txt         题库（UTF-8，可直接编辑）
├─ 计算机组成原理参考题库.docx      用户提供的原始题库
├─ data/                           运行时生成：history.txt、progress.txt
├─ exports/                        导出的成绩单（运行时生成）
├─ dist/ExamSystem.jar             已打包可执行 JAR
├─ docs/                           界面截图
├─ .vscode/                        VSCode 编译/调试配置
├─ build.ps1 / build.bat           编译、复制资源、打 JAR
├─ run-gui.bat / run-console.bat   启动脚本
├─ test.bat                        自动化测试
└─ README.md
```

---

## 五、面向对象设计

### 1. 继承与多态

`Question` 是抽象基类，封装编号、题干、分值、解析，并声明三个抽象方法：

```java
public abstract QuestionType getType();
public abstract boolean checkAnswer(String userAnswer);
public abstract String getCorrectAnswerDisplay();
```

- `ChoiceQuestion` 保存 A/B/C/D 四个选项与答案字母；
- `FillBlankQuestion` 保存多个可接受答案，并在 `checkAnswer` 中做归一化比较。

判分代码如下，不需要 `if (type == ...)`：

```java
boolean correct = question.checkAnswer(rawAnswer);
```

这就是多态：题库里同时放 `ChoiceQuestion` 和 `FillBlankQuestion`，统一按 `Question` 处理。

### 2. 封装

- 所有模型字段都是 `private final`，只能通过 getter 读取；
- `QuestionBank` 内部用 `List`、`LinkedHashMap`、`EnumMap` 保存数据，对外返回不可修改视图；
- `HistoryRepository` / `ProgressRepository` 封装文件格式和异常转换，界面层不需要知道文本格式；
- `ExamService` 封装抽题、判分、恢复考试等业务规则。

### 3. 分层

```text
UI（ConsoleApp / Swing Panels）
        ↓
ExamService（业务：抽题、判分、恢复）
        ↓
QuestionBank / ExamPaper / ExamResult（模型）
        ↓
HistoryRepository / ProgressRepository（持久化）
        ↓
data/*.txt
```

### 4. 类图（Mermaid）

```mermaid
classDiagram
    class Question {
        <<abstract>>
        -String id
        -String stem
        -double score
        -String explanation
        +checkAnswer(String) boolean
        +getCorrectAnswerDisplay() String
    }
    class ChoiceQuestion {
        -Map~String,String~ options
        -String answer
    }
    class FillBlankQuestion {
        -List~String~ acceptedAnswers
    }
    class QuestionBank {
        -List~Question~ questions
        -Map~String,Question~ byId
        -EnumMap byType
        +randomQuestions(int,int,Random) List
        +search(String,QuestionType) List
    }
    class ExamPaper {
        -ExamConfig config
        -List~Question~ questions
        -Map~String,String~ answers
        -int remainingSeconds
        +answer(String,String)
        +getRemainingSeconds() int
    }
    class ExamService {
        +createPaper(QuestionBank,ExamConfig,Random) ExamPaper
        +grade(ExamPaper) ExamResult
        +resume(QuestionBank,ProgressData) ExamPaper
    }
    class ExamResult {
        -List~QuestionResult~ details
        +getScore() double
        +formatReport() String
    }
    class HistoryRepository {
        +loadAll() List
        +append(ExamResult)
    }
    class ProgressRepository {
        +load() Optional
        +save(ProgressData)
    }
    class ConsoleApp
    class MainFrame
    class ExamPanel

    Question <|-- ChoiceQuestion
    Question <|-- FillBlankQuestion
    QuestionBank o-- Question
    ExamPaper o-- Question
    ExamService ..> QuestionBank
    ExamService ..> ExamPaper
    ExamService ..> ExamResult
    ExamResult *-- QuestionResult
    HistoryRepository ..> ExamResult
    ProgressRepository ..> ProgressData
    ConsoleApp ..> ExamService
    MainFrame *-- ExamPanel
    ExamPanel ..> ExamService
```

---

## 六、题库说明

### 1. 来源

原始题库是工作区的 `计算机组成原理参考题库.docx`：

- 50 道选择题（含答案）
- 50 道填空题（含答案）
- 原文档第 33 题存在一处修订痕迹，整理时采用了“高级语言源程序 → 可执行目标文件”的修正版本
- 为每道题补充了简短解析，便于成绩单复盘

整理后的题库为 `resources/questions.txt`，共 100 道题、每题 2 分，总分 200 分。

### 2. 题库格式

```text
# 以 # 开头的是注释，空行忽略

[单选] C001
在Cache的写策略中，当写操作未命中时，只写入主存而不调入Cache的方式称为______。
A. 写直达
B. 写回
C. 写分配
D. 非写分配
答案: D
分值: 2
解析: 写未命中时不分配 Cache 块，直接写主存。

[填空] F001
在浮点数表示中，IEEE 754单精度格式的阶码是用______码表示的。
答案: 移 | 移码
分值: 2
解析: 阶码采用移码表示。
```

规则：

- `[单选] 编号` / `[填空] 编号` 开始一道题，编号不能重复；
- 单选必须有 A/B/C/D 四个选项；`答案` 必须是 A/B/C/D；
- 填空的 `答案` 行可用 `|` 分隔多个可接受写法；
- `分值` 可省略，默认 2；
- `解析` 可省略；
- 修改题库后重启程序即可生效。

### 3. 填空题判分规则

`AnswerNormalizer` 会先做归一化，再与每个可接受答案比较：

- 忽略大小写、全角/半角和所有空白；
- 忽略常见的 `×`、`*`、`^`、`/`、`-`、`→`、逗号、分号、句号等符号差异；
- 保留小数点，避免把 `1.5` 和 `15` 误判为相同；
- 通过 `|` 配置同义答案，例如 `移 | 移码`、`528×10⁶ | 528*10^6 | 528MB/s`。

因此下面这些输入都会判对：

```text
F001: 移 / 移码
F006: 3→1→4→2 / 3-1-4-2 / 3>1>4>2
F009: 528×10⁶ / 528*10^6 / 528MB/s
F018: Cache-主存 / cache主存
```

---

## 七、数据文件

### 1. 历史成绩 `data/history.txt`

采用 UTF-8 纯文本，一条记录由三类行组成：

```text
RECORD  成绩单编号  考生  模式  交卷时间  已用秒数  总限时秒数
DETAIL  题号  题型  你的答案  正确答案  是否正确  得分  满分  题干  解析
END
```

字段之间用 TAB 分隔，字段内的 TAB、换行、反斜杠会转义。写入时先写临时文件再原子替换，降低程序中断导致文件损坏的风险。读取时如果遇到损坏记录，会跳过并给出提示，不影响其他记录。

### 2. 未完成进度 `data/progress.txt`

使用 `Properties` 文本格式保存：

```properties
student=张三
mode=MIXED
choiceCount=10
fillCount=5
durationMinutes=20
remainingSeconds=680
usedSeconds=520
currentIndex=7
savedAt=2026-12-10T20:30:00
questionCount=15
question.1=C001
...
answer.C001=D
```

- 每答一题自动保存；
- 点击“保存退出”或关闭窗口时也会保存；
- 正常交卷后自动删除；
- 下次打开软件，设置页会出现“继续上次考试”按钮。

### 3. 成绩单导出

在成绩单页点击“导出成绩单”，或在控制台交卷后选择导出，会生成 UTF-8 文本文件，默认目录为 `exports/`。内容包括：

- 成绩单编号、考生、模式、交卷时间、用时、限时；
- 总分、得分率、正确/错误/未答数量、等级、是否通过；
- 每道题的题干、你的答案、正确答案、错题解析。

---

## 八、判分与计时规则

### 判分

- 每题默认 2 分；
- 单选：选项字母一致即得分；
- 填空：归一化后与任一可接受答案一致即得分；
- 不做负分，未答/错答得 0 分；
- 等级：≥90 优秀、≥80 良好、≥70 中等、≥60 及格、<60 不及格；
- 通过线：得分率 ≥ 60%。

### 计时

- 限时 0 表示不限时；
- 限时范围 5～180 分钟；
- GUI 每秒刷新倒计时，最后 5 分钟变为红色；倒计时到 0 自动交卷；
- 控制台在每道题开始前检查是否超时，超时自动交卷；
- 中途保存的进度会保留剩余时间，恢复后继续倒计时。

### 默认卷型

- 纯选择题模式：默认 10 道选择题，限时 20 分钟；
- 混合模式：默认 10 道选择题 + 5 道填空题；控制台默认限时 30 分钟，GUI 初始 20 分钟，可在设置页调整；
- 抽题数量不能超过题库容量，系统会给出明确提示。

---

## 九、控制台版操作

主菜单：

```text
1. 开始新考试
2. 继续上次考试（检测到存档时显示）
3. 浏览 / 筛选题库
4. 查看历史成绩
5. 导出历史成绩单
6. 使用说明
0. 退出系统
```

答题时：

```text
A/B/C/D     选择题作答
文字         填空题作答
#s          跳过本题
#q          保存进度并退出本次考试
#?          查看帮助
```

题库浏览支持题型筛选、关键字筛选、按编号/分值/题干排序、分页（每页 5 题）、显示/隐藏答案。

历史成绩支持按交卷时间、得分、姓名排序，查看完整成绩单、导出、清空。

---

## 十、自动化测试

项目自带一个不依赖 JUnit 的测试入口，方便在只装了 JDK 的机房环境运行：

```bat
test.bat
```

或：

```bat
java -Dstdout.encoding=UTF-8 -cp out com.exam.test.ExamSystemTest
```

覆盖内容：

- 题库加载、题量、总分、编号唯一性、C033 修正题；
- 单选/填空判分、同义答案、大小写与符号归一化；
- 关键字筛选、题型筛选、随机抽题不重复、题量不足异常；
- 抽题 → 作答 → 自动判分全流程；
- 历史成绩保存/读取/字段转义/清空；
- 进度存档/读档/恢复试卷；
- 姓名、数量、限时等非法配置校验；
- 损坏题库的行号报错；
- 成绩单文本渲染。

当前结果：**395 项检查全部通过**。

另外做过实际 GUI 流程验证：启动 → 输入姓名 → 开始考试 → 逐题选择 → 交卷 → 自动判分 → 写入历史 → 成绩单页显示，以及“保存退出 → 继续上次考试”的恢复流程。

---

## 十一、课程要求对照

| 评分点 | 对应实现 |
| --- | --- |
| 合理设计类、属性、方法 | `Question` 继承体系、`ExamPaper`/`ExamResult`、Repository、Service、UI 分层 |
| 封装 | 字段私有 final、集合不可变视图、文件格式封装在 Repository |
| 集合 | `List<Question>`、`Map<String,Question>`、`EnumMap`、`Set`、`LinkedHashMap` |
| 异常处理 | `ExamException` + 子类；题库错误带行号；文件读写包装；输入逐项校验 |
| 文件 IO | 题库、历史成绩、考试进度、成绩单导出全部 UTF-8 文件 |
| 控制台菜单循环 | `ConsoleApp.run()` 主循环，题库/历史子菜单 |
| Swing | 主窗口、卡片布局、答题卡、倒计时、成绩单、题库表、历史表 |
| 排序/筛选 | 题库筛选、历史排序、JTable 表头排序、控制台排序 |
| 存档/读档 | `ProgressRepository`，每答一题自动保存，可继续考试 |

---

## 十二、常见问题

### 1. 运行时报 `javac` / `java` 不是内部或外部命令

安装 JDK 11+，并把 `JAVA_HOME\bin` 加入 PATH；或者直接在 VSCode 中按 F5（Java 扩展会使用配置的 JDK）。

### 2. 控制台中文乱码

优先使用 `run-console.bat`，它会先执行 `chcp 65001` 并设置 UTF-8 输出属性。手动运行 `java` 时请加：

```bat
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp out com.exam.Main --console
```

### 3. VSCode 没有 Java 运行配置

确认安装了 `vscjava.vscode-java-pack`；打开项目后等待 Java Language Server 初始化，再按 F5。若仍不行，可直接在终端运行 `run-gui.bat`。

### 4. 如何修改题库？

编辑 `resources/questions.txt`，按第六节的格式修改；重新启动程序。若格式错误，程序会提示文件名和行号。

### 5. 如何清空历史成绩和存档？

- GUI：历史成绩页 → “清空历史”；考试页开始前可放弃存档。
- 手动：关闭程序后删除 `data/history.txt` 和 `data/progress.txt`。

### 6. 为什么从 JAR 启动时数据不在 JAR 目录？

JAR 内只打包题库；历史成绩和进度默认写入“当前工作目录/data”，可用 `--data` 指定。这样 JAR 可以放在任意位置，数据仍然可控。

### 7. 控制台计时为什么不会在输入时立刻中断？

控制台使用阻塞式输入，只能在每道题开始前检查超时；GUI 版由 Swing Timer 每秒检查，到点立即交卷。这是两种界面交互方式的差异。

---

## 十三、已知限制与可扩展方向

本项目按“单机版课程作业”设计，刻意不引入数据库、网络和框架。后续可以扩展：

- 用 JDBC/MySQL 替换文本仓库，保留 `HistoryRepository` 接口；
- 增加多选题、判断题，继承 `Question` 即可；
- 增加用户登录、试卷模板、错题本；
- 用 JSON/CSV 导出，或生成 PDF 成绩单；
- 增加题库编辑界面和题目导入向导。

---

## 十四、开发说明

- 源码编码统一 UTF-8；
- 编译目标 Java 11：`javac --release 11 -encoding UTF-8`；
- 界面字体使用“Microsoft YaHei UI”，在 Windows 上显示中文最佳；
- 项目无第三方依赖，`dist/ExamSystem.jar` 可直接运行；
- 题库生成来源为工作区 DOCX，`resources/questions.txt` 是运行时的唯一题库数据源。

如果这是课程作业提交，建议同时提交：

1. 源代码目录（`src`）
2. `resources/questions.txt`
3. `README.md`
4. 可选的 `dist/ExamSystem.jar`
5. 运行截图（`docs/`）

祝答辩顺利。

---

## 十五、答辩材料

- [答辩稿与问答手册](docs/答辩稿.md)：5 分钟逐字稿、演示操作卡、PPT 大纲、高频问答、应急预案
- [界面截图](docs/setup.png)：设置、答题、成绩单、历史、题库等截图

