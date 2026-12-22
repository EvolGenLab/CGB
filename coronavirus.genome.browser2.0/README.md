# coronavirus.genome.browser2.0

本工程是从原 eGPS 工作区的 `coronavirus.genome.browser2.0` 工程中提取的 **Coronavirus Genome Browser 2.0（CGB 2.0）**
独立 Maven 工程，保留入口 `genBrowser2.gui.main.GenBrowser2MainFrame` 及全部原有功能（进化树展示、样本筛选、
变异统计、冷链/溯源分析等），便于开源发布与后续维护。

Maven 坐标：`cgb:cgb2:1.0.0`。

## 工程结构

| 路径 | 内容 |
| --- | --- |
| `src/main/java` | 从原 `coronavirus.genome.browser2.0` 按包名原样复制的 `genBrowser2.*` 源码 84 个文件（入口闭包；不含 5 个 eGPS2 平台集成入口与 16 个未被引用的自测/工具类，见"闭包精确性"） |
| `src/main/resources` | `genBrowser2/resource`（含 `specificClassesForCGB2dot0.properties` 反射面板配置）、`CoronavirusGenBrowser2.png`、`eGPS.plugin.properties`、`log4j2-test.properties` |
| `config/` | 应用从**工作目录**读取的界面/筛选/地区配置（`config/jsonData/importData.json`、`countries.json`、`cgb_control_panel2.0.json`、`egps.config.properties`、`softwares/mafft-*` 等） |
| `vendor/maven` | 随工程交付的二进制依赖：**UFA-EpiTree JAR**（`cgb:ufa-epitree:1.0.0`，含全部 `egps.*` 公共代码）、eGPS 平台 JAR、SwarmOps JAR |
| `pom.xml` | 第三方库全部由 Maven 声明；UFA-EpiTree 与 eGPS 声明为编译与运行依赖 |

## 与 1.0 / UFA-EpiTree 工程的关系

- 本工程源码为纯 `genBrowser2.*`（84 个文件），与其他工程**零源码重复**。
- **2.0 用到 1.0 的代码 → 引用 UFA-EpiTree 打包好的 JAR**：`GenBrowser2MainFrame` 继承的 `SarsCov2MainFrame` 等
  `egps.*` 类由 `cgb:ufa-epitree:1.0.0` 提供（JAR 随工程交付于 `vendor/maven/cgb/ufa-epitree/1.0.0/`）。
- 修改公共代码（UFA-EpiTree 的 `egps.*` 部分）后重新打包，把新 `ufa-epitree-1.0.0.jar` 复制到本工程
  `vendor/maven/cgb/ufa-epitree/1.0.0/` 即生效。
- `coronavirus.genome.browser1.0` 工程与本工程无依赖关系。

## 构建

要求 JDK 8 与 Maven 3.9。在工程根目录执行：

```sh
mvn compile
mvn package
```

`mvn package` 生成 `target/cgb2-1.0.0.jar`（入口类已写入 MANIFEST）。
`.mvn/maven.config` 将 Maven 本地仓库指向工程内的 `.m2repo/`，使工程在离线环境也能构建。
工程不依赖原工作区任何路径，可整体复制到任意目录构建。

## 运行

数据文件由用户运行时提供（如 `data.2026-11-04.tar.xz`，内含 `mainData*.txt` 与 `accessionNumbers*.txt`）。
以工程根目录为**工作目录**启动（`config/` 按相对路径读取）：

```sh
mvn dependency:build-classpath -Dmdep.outputFile=target\classpath.txt
java -cp "target\classes;target\cgb2-1.0.0.jar;$(cat target\classpath.txt)" genBrowser2.gui.main.GenBrowser2MainFrame
```

启动后弹出数据选择对话框，选择本地的 `.tar.xz` / `.zip` 数据包，确认后进入主窗口。
最近使用的文件列表保存在 `config/jsonData/importData.json`（随附的该文件已清空个人路径）。

> 内存建议：数据包解压后体量较大（上百万样本），必要时加 `-Xmx` 参数（如 `-Xmx16g`）。

## 说明

- eGPS 以二进制 JAR 形式交付（`eGPS_gamma_v1.0:egps:v1`，文件名 `egps-v1.jar`），不含源码。JAR 由原工程 `eGPS_dev_branch` 整体编译（JDK 8 全新编译 1,513 个生产源文件 + 2 个历史编译类 + 129 个包内图标资源）。
- `config/softwares/mafft-*` 为原工程随附的比对工具，体积较大；仅使用树浏览/筛选/统计功能时可自行裁剪。
- 原 browser2.0 工程中 5 个 eGPS2 平台集成入口依赖外部专有平台 `egps2.*`（本工作区不存在其源码），且不为主入口引用，故未纳入提取范围。
- `pom.xml` 的编译参数含 `-XDignore.symbol.file` 与 `-proc:none`（编译必需，见 UFA-EpiTree 工程 README 的说明）。

## 独立运行验收（实测记录）

在 JDK 1.8.0_321 + Maven 3.9.16 下，使用 `data.2026-11-04.tar.xz`（86,596,576 字节）实测（类路径 = 本工程类 + UFA-EpiTree JAR + eGPS JAR）：

| 检查项 | 结果 |
| --- | --- |
| 构建 | 工程根目录 `mvn compile` 成功（84 个源文件）。复制到工作区外临时目录并删除缓存中的 eGPS/SwarmOps/UFA-EpiTree 后从零构建成功，全部从副本自身 `vendor/maven` 解析。 |
| 闭包精确性 | 源码集以"不影响 `GenBrowser2MainFrame` 运行"为标准最小化：保留锚点为入口类、`specificClassesForCGB2dot0.properties` 反射加载的 8 个面板类与 `eGPS.plugin.properties` 指向的插件入口类；其余执行"零引用即剔除 + 编译闸门 + 真实数据运行验收"三重收敛，共剔除 26 个未引用类。 |
| 数据加载 | 读取 725 万样本（accessionNumbers 267,594,032 字节、mainDataFile 223,513,962 字节），约 21 秒完成初始化。 |
| 进化树 | 抽样树 7,326 叶，数据范围 2019-12-30 ~ 2026-10-21，更新日期 2026-11-04。 |
| 样本筛选 | 日期筛选 2022-01-01 ~ 2022-12-31：筛选后 7,873 叶，全部叶节点日期严格落在 2022 年内。 |
| 变异统计 | 叶节点变异注记读取正常；全基因组变异频率 29,903 位点。 |
| 主窗口 | `GenBrowser2MainFrame` 主窗口可见（2578×1398），控制器与全局进化树面板就绪。 |
