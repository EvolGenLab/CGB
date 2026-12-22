# UFA-EpiTree

本工程从 `coronavirus.genome.browser` 工程提取，是用于构建/扩展进化树的工具集，现包含 **5 个入口**：

| 入口 | 类 | 类型 |
| --- | --- | --- |
| 从零建树 | `egps.module.ncov.analysis.pipline.BuildTreeFromScratchCLI` | 命令行 |
| 已有树追加 | `egps.module.ncov.analysis.pipline.BuildTreeFromExistedTree` | 命令行 |
| 生成接口文件 | `egps.module.ncov.analysis.pipline.MainAnalysisCLI` | 命令行 |
| 节点分离/时间推断 | `egps.module.ncov.analysis.polish.DetachLeavesAndNodesQuicklyCLI` | 命令行 |
| **1.0 可视化** | `egps.plugin.unified.SarsCov2MainFrame` | 桌面 GUI |

> 1.0 可视化原属于 `CGB\coronavirus.genome.browser1.0` 工程；其全部源码、资源与运行配置已并入本工程，
> 原工程已删除。

Maven 坐标：`cgb:ufa-epitree:1.0.0`。

## 工程结构

| 路径 | 内容 |
| --- | --- |
| `src/main/java` | 428 个源文件（原 CLI 入口的可达闭包 423 个 + 补入的 4 个数据工具类：`ValidateLeafFinalState_Indexing`、`OneLeafWithAllStatesJsonBean`、`Function_ReorganizeFasta4Appending`、`Function_GetSequences2Appending` + `MainAnalysisCLI`） |
| `src/main/resources` | 110 个文件：`egps/readonlydata`（参考基因组、国家/省份 JSON、祖先状态等）、`egps/resources/images` 图标、`eGPS.plugin.properties`（1.0 插件描述符）、`log4j2-test.properties`、`substitute.mutations.txt` |
| `config/` | 176 个文件：`bioData/`（17，参考序列/结构域/引物/祖先序列/致谢/外群图片等）、`jsonData/`（12，年龄/日期/国家/性别配色/界面布局等）、`softwares/`（145，**MAFFT** Windows+Linux 可执行程序）、`egps.config.properties`、`temp_fasta_file_for_mafft.fasta` |
| `vendor/maven` | 随工程交付的二进制依赖：eGPS 平台 JAR（`eGPS_gamma_v1.0:egps:v1`，`egps-v1.jar`）、SwarmOps JAR |
| `pom.xml` | 第三方库全部由 Maven 声明；MANIFEST 入口为从零建树 CLI |

## 构建

要求 JDK 8 与 Maven 3.9，在工程根目录执行：

```sh
mvn compile
mvn package
```

`mvn package` 生成 `target/ufa-epitree-1.0.0.jar`。`.mvn/maven.config` 将本地仓库指向工程内 `.m2repo/`（离线可构建）。
编译参数含 `-XDignore.symbol.file` 与 `-proc:none`（编译必需）。

## 运行

以工程根目录为**工作目录**（`config/` 按相对路径读取），先导出依赖类路径：

```sh
mvn dependency:build-classpath -Dmdep.outputFile=target\classpath.txt
```

由于 JAR 为"薄 JAR"（依赖未打包），所有入口都用 `java -cp "...jar;依赖" 类名` 方式启动。

### 1. 1.0 可视化（SarsCov2MainFrame）

```sh
java -Xmx16g -cp "target\ufa-epitree-1.0.0.jar;$(cat target\classpath.txt)" ^
  egps.plugin.unified.SarsCov2MainFrame
```

- 启动后弹出数据选择对话框，选择本地数据包（如 `data.2026-11-04.tar.xz` 或解压后的数据文件）；
- 数据体量大（数百万叶），建议 `-Xmx12g` 以上；
- 若要跳过对话框直接加载，可配置 `config/jsonData/importData.json` 的 `filePaths` 并把 `showDataChosenDialog` 设为 `false`；
- `config/softwares/mafft-*` 供"多序列比对"功能使用，不比对可不使用。

### 2. 从零建树（BuildTreeFromScratchCLI）

```sh
java -cp "target\ufa-epitree-1.0.0.jar;$(cat target\classpath.txt)" ^
  egps.module.ncov.analysis.pipline.BuildTreeFromScratchCLI ^
  -fastaDir <比对好的 fasta 目录> -totalInforFile <样本信息文件> -refGenomeFile <参考序列 fasta> ^
  -targetRegion 1_29903 -outNwkFile <输出 .nwk> -outTotalInforFile <输出信息文件> -numOfThread 1
```

### 3. 已有树追加（BuildTreeFromExistedTree）

```sh
java -cp "target\ufa-epitree-1.0.0.jar;$(cat target\classpath.txt)" ^
  egps.module.ncov.analysis.pipline.BuildTreeFromExistedTree ^
  -inputData "fasta:<新序列 fasta>" -existedMainDataFile <已有 mainData 文件> ^
  -existedAccesionNumberFile <已有 accessionNumbers 文件> -newInforFile <新样本信息文件> [-noti]
```

- `-inputData` 支持 `fasta:<文件或目录>` 或 `acc:<accession 列表>;<状态文件>`；
- 新序列 fasta 必须包含参考序列（名字以 `NC_045512` 开头）；与参考差异超过 130 个突变的序列会被质控过滤；
- `-noti` 跳过内部节点时间推断（快速模式）。

## 验收记录（1.0 可视化并入后实测）

JDK 1.8.0_321 + Maven 3.9.16：

| 检查项 | 结果 |
| --- | --- |
| 构建 | `mvn clean package` 成功（428 个源文件 → `ufa-epitree-1.0.0.jar`） |
| **1.0 GUI** | 用 `data.2026-11-04.tar.xz` 启动 `SarsCov2MainFrame`：62 秒加载完成，**6,538,118 叶**，主窗口可见（2578×1398），控制器与进化树面板就绪 → **VERIFY-ALL-PASS** |
| 从零建树 CLI | 测试 fasta → `out.nwk`（210 字节）与 `out_infor.txt` |
| 已有树追加 CLI | `-noti` 追加 2 条样本成功（`Total append size is : 2`），输出 `mainDataFile_newNotInfer.txt` / `accessionNumbers_newNotInfer.txt` |
| 依赖方（cgb2） | 2.0 Viewer 用新 UFA JAR 重建成功（84 文件，BUILD SUCCESS） |

## 说明

- 默认参考序列 accession：`NC_045512`；外群序列以 `Outgroup_` 前缀命名；
- 数据格式头为 `#SARS-CoV-2 format eGPS v3.0`；
- eGPS 以二进制 JAR 形式交付（`eGPS_gamma_v1.0:egps:v1`，文件名为 `egps-v1.jar`），不含源码；
- 原 `coronavirus.genome.browser1.0` 工程已删除（其代码、资源、运行配置均已并入本工程）。
