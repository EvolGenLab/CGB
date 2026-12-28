# UFA-EpiTree 快速运行指南

**简体中文** | [English](./README.md)

按系统选择 [Windows](#windows) 或 [Linux 和 macOS](#linux-和-macos)。两个项目共用同一份 CGB 仓库和开发工具，分别构建和启动。

## Windows

[English · Windows](./README.md#windows)

### 设置仓库根目录

在 Windows 11 x64 的 PowerShell 中执行。只需修改下方的示例路径，指向包含两个子项目的 CGB 根目录。

```powershell
$env:CgbRoot = 'C:\Test\CGB'
```

**永久保存（可选）**　在同一窗口执行下面一行，将路径保存为当前用户的环境变量。两个项目只需保存一次。

```powershell
[Environment]::SetEnvironmentVariable('CgbRoot', $env:CgbRoot, 'User')
```

新开 PowerShell 后，输入 `$env:CgbRoot` 查看路径。若仍为空，完全退出终端再打开。换目录时请参阅[修改或删除永久路径](#修改或删除永久路径)。

### 1. 获取代码

已安装 Git 时，按需选择一条命令。已解压源码的用户可直接进入第 2 步。

```powershell
# 首次下载到指定目录。
git clone https://github.com/EvolGenLab/CGB.git "$env:CgbRoot"
```

```powershell
# 已有仓库时，更新当前分支。
git -C "$env:CgbRoot" pull --ff-only
```

### 2. 准备 JDK 8 和 Maven（按需下载）

已有带 JavaFX 的 JDK 8 和 Maven 3.9+ 时直接跳到第 3 步。只缺一项就只执行对应代码块。UFA-EpiTree 使用 JavaFX；Amazon Corretto 8 不含 JavaFX，请使用带 JavaFX 的 JDK 8，下面的下载使用 BellSoft Liberica JDK 8 Full。

```powershell
# 进入仓库根目录。
Set-Location -LiteralPath $env:CgbRoot -ErrorAction Stop
# 从 BellSoft 下载带 JavaFX 的 JDK 8 Full（构建需要 javac，只有 JRE 时也要下载）。
curl.exe -fL https://download.bell-sw.com/java/8u514+5/bellsoft-jdk8u514+5-windows-amd64-full.zip -o jdk8.zip
# 创建目录并将 JDK 解压到 jdk8。
New-Item -ItemType Directory -Path jdk8
tar.exe -xf jdk8.zip -C jdk8 --strip-components 1
```

```powershell
# 进入仓库根目录。
Set-Location -LiteralPath $env:CgbRoot -ErrorAction Stop
# 从 Apache 下载 Maven 3.10.3。
curl.exe -fL https://archive.apache.org/dist/maven/maven-3/3.10.3/binaries/apache-maven-3.10.3-bin.zip -o maven3.zip
# 创建目录并将 Maven 解压到 maven3。
New-Item -ItemType Directory -Path maven3
tar.exe -xf maven3.zip -C maven3 --strip-components 1
```

### 3. 构建 UFA-EpiTree

首次运行、更新代码或移动仓库后执行。若版本不符或命令找不到，回到第 2 步补齐对应工具。看到 `BUILD SUCCESS` 再启动。

```powershell
# 检查子项目目录，返回 True 后继续。
Test-Path -LiteralPath "$env:CgbRoot\UFA-EpiTree\pom.xml" -PathType Leaf
# 进入子项目，记住原目录。
Push-Location -LiteralPath "$env:CgbRoot\UFA-EpiTree" -ErrorAction Stop
# 有项目 JDK 时让 Maven 使用它，否则沿用本机配置。
if (Test-Path -LiteralPath "$env:CgbRoot\jdk8\bin\javac.exe") { $env:JAVA_HOME = "$env:CgbRoot\jdk8" }
# 有项目 Maven 时使用它，否则调用本机的 mvn。
$mvn = "$env:CgbRoot\maven3\bin\mvn.cmd"
if (-not (Test-Path -LiteralPath $mvn)) { $mvn = 'mvn' }
# 确认 Maven 显示的 Java version 为 1.8。
& $mvn -version
# 打包项目并生成依赖清单。
& $mvn clean package dependency:build-classpath "-Dmdep.outputFile=target/classpath.txt"
# 返回构建前所在的目录。
Pop-Location
```

### 4. 启动 CGB 1.0

构建成功后，已永久保存路径的用户下次可直接执行本节。若未保存，先在新窗口设置 `$env:CgbRoot`。

```powershell
# 进入项目目录，确保程序能找到配置文件。
Set-Location -LiteralPath "$env:CgbRoot\UFA-EpiTree" -ErrorAction Stop
# 读取本项目的依赖路径。
$deps = (Get-Content .\target\classpath.txt -Raw -ErrorAction Stop).Trim()
# 有项目 JDK 时优先使用，否则沿用本机的 JAVA_HOME。
if (Test-Path -LiteralPath "$env:CgbRoot\jdk8\bin\java.exe") { $env:JAVA_HOME = "$env:CgbRoot\jdk8" }
# 将有效的 JAVA_HOME 加到当前窗口的 PATH 前面。
if ($env:JAVA_HOME -and (Test-Path -LiteralPath "$env:JAVA_HOME\bin\java.exe")) { $env:Path = "$env:JAVA_HOME\bin;$env:Path" }
# 启动程序，最大堆内存为 16 GB。
java -Xmx16g -cp "target\ufa-epitree.jar;$deps" egps.plugin.unified.SarsCov2MainFrame
```

弹出文件选择框后，选择本机的数据包。主窗口显示数据即启动成功。

### 5. 构建 UFA-EpiTree

**`testFiles/denovoFastaDir/` 只能放 `denovod1.fas`，不要放 `append1.fas`。** `denovoFastaDir` 供步骤 1、2 的 `-fastaDir` 使用；`append1.fas` 放在 `testFiles/appendFastaDir/`，只在步骤 4 使用。`-fastaDir` 会读取目录下所有 fasta，而两个文件都含 `NC_045512`，混放会把待追加序列读进初始树。命令输出直接写入 `testFiles/`，不创建 `CGBDenovo/`、`dataInfoDenovo/`、`logs/` 等目录。

先完成上面的构建并生成 `UFA-EpiTree/target/classpath.txt`，且当前 `java -version` 为 1.8；`-Xmx8g` 可按机器内存调整。

```powershell
# 如 $env:CgbRoot 尚未设置，请先执行手册开头的赋值命令。
Set-Location -LiteralPath "$env:CgbRoot\UFA-EpiTree\testFiles"
$deps = (Get-Content "$env:CgbRoot\UFA-EpiTree\target\classpath.txt" -Raw -ErrorAction Stop).Trim()
$classpath = "$env:CgbRoot\UFA-EpiTree\target\ufa-epitree.jar;$deps"

# 步骤 1：从零建树。
java -Xmx8g -cp "$classpath" egps.module.ncov.analysis.pipline.BuildTreeFromScratchCLI -fastaDir denovoFastaDir -numOfThread 2 -outNwkFile cgbDenovo1.nwk -outTotalInforFile dataInfoDenovo.txt -refGenomeFile NC_045512.fasta -targetRegion 100_29800 -totalInforFile dataInfo1.txt -ancestorFile ancestorSequence.tsv -fastaFileContainsOutgroup outGroup.fas

# 步骤 2：生成接口文件。
java -Xmx8g -cp "$classpath" egps.module.ncov.analysis.pipline.MainAnalysisCLI -fastaDir denovoFastaDir -refGenomeFile NC_045512.fasta -totalInforFile dataInfo1.txt -inputRerootedTreeFile cgbDenovo1.nwk.rerooted.nwk

# 步骤 3：节点分离与时间推断。
java -Xmx8g -cp "$classpath" egps.module.ncov.analysis.polish.DetachLeavesAndNodesQuicklyCLI -existedMainDataFile mainDataFile.txt -existedAccesionNumberFile accessionNumbers.txt -inforFile dataInfoDenovo.txt -infer -cgbidFile empty.txt

# 步骤 4：追加新序列。
java -Xmx8g -cp "$classpath" egps.module.ncov.analysis.pipline.BuildTreeFromExistedTree -existedAccesionNumberFile accessionNumbers.afterInferTime.txt -existedMainDataFile mainDataFile.afterInferTime.txt -newInforFile dataInfo1.txt -inputData "fasta:appendFastaDir/append1.fas" -noti
```

**步骤 4 参数说明**

| 参数 | 说明 |
| --- | --- |
| `-existedMainDataFile <file>` | 已有的主数据文件（树）。 |
| `-existedAccesionNumberFile <file>` | 与已有树配套的 accession 文件。 |
| `-newInforFile <file>` | 新毒株总信息文件，用于按 accession 查询新序列的日期、地区等信息。 |
| `-inputData <value>` | 待追加的新序列。必须带前缀：`fasta:<文件或目录>`，或 `acc:<accession文件>;<final-states索引文件>`。 |
| `-noti` | 追加后不进行时间推断；输出 `mainDataFile_newNotInfer.txt`、`accessionNumbers_newNotInfer.txt`。不写该参数时，输出 `mainDataFile_newInfer.txt`、`accessionNumbers_newInfer.txt`。 |
| `-accelerate` | 开启搜索加速（剪枝搜索，不是多线程参数）。 |
| `-multiT4inferTime` | 追加完成后，用多线程推断内部节点时间；使用 `-noti` 时不会执行。 |
| `-searchMethod multipleClade` | 使用 multi-clade 搜索方式；仅在 `-inputData` 为 `acc:` 时生效。 |
| `-multiT4multiClades <n>` | 配合 `multipleClade` 使用，指定候选 clade 搜索线程数，例如 `8`。 |
| `-polish` | 追加完成后执行 polish。 |

注意：上面的示例使用 FASTA 输入和 `-noti`，所以输出是 `mainDataFile_newNotInfer.txt`、`accessionNumbers_newNotInfer.txt`；`-searchMethod` 和 `-multiT4multiClades` 在这种 FASTA 输入下不会生效。

**各步骤的输入输出**

- 步骤 1（从零建树）：输入 `denovoFastaDir/denovod1.fas`、`dataInfo1.txt`、`NC_045512.fasta`、`ancestorSequence.tsv`、`outGroup.fas`；输出 `cgbDenovo1.nwk`、`cgbDenovo1.nwk.rerooted.nwk`、`dataInfoDenovo.txt`。
- 步骤 2（生成接口文件）：输入 `denovoFastaDir/denovod1.fas`、`NC_045512.fasta`、`dataInfo1.txt`、`cgbDenovo1.nwk.rerooted.nwk`；输出 `mainDataFile.txt`、`accessionNumbers.txt`。
- 步骤 3（节点分离与时间推断）：输入 `mainDataFile.txt`、`accessionNumbers.txt`、`dataInfoDenovo.txt`、`empty.txt`；主要输出 `mainDataFile.afterInferTime.txt`、`accessionNumbers.afterInferTime.txt`，另有若干中间文件。
- 步骤 4（追加新序列）：输入 `mainDataFile.afterInferTime.txt`、`accessionNumbers.afterInferTime.txt`、`dataInfo1.txt`、`appendFastaDir/append1.fas`；主要输出 `mainDataFile_newNotInfer.txt`、`accessionNumbers_newNotInfer.txt`，另有 `*_before_runOptimalProcedure.*`、`putative_error_sequences.txt` 等中间文件。

`denovod1.fas` 是初始建树序列，`append1.fas` 只在步骤 4 使用；`dataInfo1.txt` 是原始样本信息，步骤 2、4 也会读取；`NC_045512.fasta` 是参考基因组；`ancestorSequence.tsv` 是祖先序列；`outGroup.fas` 提供参考序列和外群用于定根；`empty.txt` 是步骤 3 所需的空 CGB ID 列表。`dataInfoDenovo.txt` 是步骤 1 生成的建树汇总信息，供步骤 3 使用。

### 修改或删除永久路径

**修改**　移动仓库后，在新的 CGB 根目录打开 PowerShell，执行以下两行。然后重新执行第 3 步，更新依赖清单中的路径。

```powershell
$env:CgbRoot = (Get-Location).Path
[Environment]::SetEnvironmentVariable('CgbRoot', $env:CgbRoot, 'User')
```

**删除**　第一行删除当前用户保存的路径，第二行清除当前窗口的变量。项目文件会保留。

```powershell
[Environment]::SetEnvironmentVariable('CgbRoot', [NullString]::Value, 'User')
Remove-Item Env:CgbRoot -ErrorAction SilentlyContinue
```

其他已打开的终端请关闭后重新打开。

## Linux 和 macOS

[English · Linux and macOS](./README.md#linux-and-macos)

以下命令适用于 Linux 桌面和 macOS 的 Bash 或 Zsh 终端。请先准备 Git、curl 和 tar。

### 设置仓库根目录

只改下面一行，填入仓库根目录。后续命令在同一终端执行。

```bash
export CgbRoot="$HOME/CGB"
```

**永久保存（可选）**　把上面的 `export` 行加入终端配置文件，保存后重新打开终端。Bash 通常用 `$HOME/.bashrc`，Zsh 通常用 `$HOME/.zshrc`。

**修改或删除**　移动仓库后，修改配置文件中的路径，重开终端后执行第 3、4 步。要删除设置，移除该行并在当前终端执行 `unset CgbRoot`。

### 1. 获取代码

首次下载执行下面一条。已解压源码的用户可直接进入第 2 步。

```bash
git clone https://github.com/EvolGenLab/CGB.git "$CgbRoot"
```

已有 Git 仓库时，改用下面一条更新当前分支。

```bash
git -C "$CgbRoot" pull --ff-only
```

### 2. 准备 JDK 8 和 Maven（按需下载）

已有带 JavaFX 的 JDK 8 和 Maven 3.9+ 时跳到第 3 步。两个项目共用以下工具，每项只需下载一次。UFA-EpiTree 使用 JavaFX；Amazon Corretto 8 不含 JavaFX，请使用带 JavaFX 的 JDK 8，下面的下载使用 BellSoft Liberica JDK 8 Full。

**下载 JDK 8**　下载带 JavaFX 的 [BellSoft Liberica JDK 8 Full](https://bell-sw.com/pages/downloads/)（Linux x64、macOS x64/Apple Silicon），解压到仓库的 `jdk8` 目录。Linux ARM64 没有 Full 构建，请手动安装其他带 JavaFX 的 JDK 8。

```bash
case "$(uname -s)-$(uname -m)" in
  Linux-x86_64) jdk=linux-amd64-full ;;
  Darwin-x86_64) jdk=macos-amd64-full ;;
  Darwin-arm64) jdk=macos-aarch64-full ;;
  Linux-aarch64|Linux-arm64) jdk='' && echo 'Linux ARM64 请手动安装其他带 JavaFX 的 JDK 8' ;;
  *) jdk='' && echo '请手动下载适合本机的带 JavaFX 的 JDK 8' ;;
esac
cd "$CgbRoot" && [ -n "$jdk" ] &&
curl -fL "https://download.bell-sw.com/java/8u514+5/bellsoft-jdk8u514+5-${jdk}.tar.gz" -o jdk8.tar.gz &&
mkdir jdk8 && tar -xzf jdk8.tar.gz -C jdk8 --strip-components=1
```

**下载 Maven**　将 [Apache Maven 3.10.3](https://maven.apache.org/download.cgi) 解压到仓库的 `maven3` 目录。

```bash
cd "$CgbRoot" &&
curl -fL https://archive.apache.org/dist/maven/maven-3/3.10.3/binaries/apache-maven-3.10.3-bin.tar.gz -o maven3.tar.gz &&
mkdir maven3 && tar -xzf maven3.tar.gz -C maven3 --strip-components=1
```

### 3. 在当前终端启用工具

优先使用仓库中的工具，未下载的工具沿用系统配置。确认 `javac` 和 Maven 的 `Java version` 均为 `1.8`。

```bash
if [ -x "$CgbRoot/jdk8/Contents/Home/bin/javac" ]; then
  export JAVA_HOME="$CgbRoot/jdk8/Contents/Home"
elif [ -x "$CgbRoot/jdk8/bin/javac" ]; then
  export JAVA_HOME="$CgbRoot/jdk8"
fi
if [ -n "${JAVA_HOME:-}" ]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
if [ -x "$CgbRoot/maven3/bin/mvn" ]; then export PATH="$CgbRoot/maven3/bin:$PATH"; fi
javac -version
mvn -version
```

### 4. 构建 UFA-EpiTree

首次运行、更新代码、移动仓库或更换系统后执行。看到 `BUILD SUCCESS` 后再启动。

```bash
cd "$CgbRoot/UFA-EpiTree" &&
mvn clean package dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
```

### 5. 启动 CGB 1.0

下次打开终端，若未保存路径，先设置 `CgbRoot`。代码和路径未变时，执行第 3 步后可直接启动。

```bash
cd "$CgbRoot/UFA-EpiTree" &&
deps=$(cat target/classpath.txt) &&
java -Xmx16g -cp "target/ufa-epitree.jar:$deps" egps.plugin.unified.SarsCov2MainFrame
```

在图形界面中选择本机的数据包，主窗口显示数据即启动成功。

### 6. 构建 UFA-EpiTree

**`testFiles/denovoFastaDir/` 只能放 `denovod1.fas`，不要放 `append1.fas`。** `denovoFastaDir` 供步骤 1、2 的 `-fastaDir` 使用；`append1.fas` 放在 `testFiles/appendFastaDir/`，只在步骤 4 使用。`-fastaDir` 会读取目录下所有 fasta，而两个文件都含 `NC_045512`，混放会把待追加序列读进初始树。命令输出直接写入 `testFiles/`，不创建其他目录。

先完成上面的构建并生成 `UFA-EpiTree/target/classpath.txt`，且当前 `java -version` 为 1.8；`-Xmx8g` 可按机器内存调整。

```bash
# 如 CgbRoot 尚未设置，请先执行手册开头的 export 命令。
cd "$CgbRoot/UFA-EpiTree/testFiles"
deps=$(cat "$CgbRoot/UFA-EpiTree/target/classpath.txt")
classpath="$CgbRoot/UFA-EpiTree/target/ufa-epitree.jar:$deps"

# 步骤 1：从零建树。
java -Xmx8g -cp "$classpath" egps.module.ncov.analysis.pipline.BuildTreeFromScratchCLI -fastaDir denovoFastaDir -numOfThread 2 -outNwkFile cgbDenovo1.nwk -outTotalInforFile dataInfoDenovo.txt -refGenomeFile NC_045512.fasta -targetRegion 100_29800 -totalInforFile dataInfo1.txt -ancestorFile ancestorSequence.tsv -fastaFileContainsOutgroup outGroup.fas

# 步骤 2：生成接口文件。
java -Xmx8g -cp "$classpath" egps.module.ncov.analysis.pipline.MainAnalysisCLI -fastaDir denovoFastaDir -refGenomeFile NC_045512.fasta -totalInforFile dataInfo1.txt -inputRerootedTreeFile cgbDenovo1.nwk.rerooted.nwk

# 步骤 3：节点分离与时间推断。
java -Xmx8g -cp "$classpath" egps.module.ncov.analysis.polish.DetachLeavesAndNodesQuicklyCLI -existedMainDataFile mainDataFile.txt -existedAccesionNumberFile accessionNumbers.txt -inforFile dataInfoDenovo.txt -infer -cgbidFile empty.txt

# 步骤 4：追加新序列。
java -Xmx8g -cp "$classpath" egps.module.ncov.analysis.pipline.BuildTreeFromExistedTree -existedAccesionNumberFile accessionNumbers.afterInferTime.txt -existedMainDataFile mainDataFile.afterInferTime.txt -newInforFile dataInfo1.txt -inputData "fasta:appendFastaDir/append1.fas" -noti
```

**步骤 4 参数说明**

| 参数 | 说明 |
| --- | --- |
| `-existedMainDataFile <file>` | 已有的主数据文件（树）。 |
| `-existedAccesionNumberFile <file>` | 与已有树配套的 accession 文件。 |
| `-newInforFile <file>` | 新毒株总信息文件，用于按 accession 查询新序列的日期、地区等信息。 |
| `-inputData <value>` | 待追加的新序列。必须带前缀：`fasta:<文件或目录>`，或 `acc:<accession文件>;<final-states索引文件>`。 |
| `-noti` | 追加后不进行时间推断；输出 `mainDataFile_newNotInfer.txt`、`accessionNumbers_newNotInfer.txt`。不写该参数时，输出 `mainDataFile_newInfer.txt`、`accessionNumbers_newInfer.txt`。 |
| `-accelerate` | 开启搜索加速（剪枝搜索，不是多线程参数）。 |
| `-multiT4inferTime` | 追加完成后，用多线程推断内部节点时间；使用 `-noti` 时不会执行。 |
| `-searchMethod multipleClade` | 使用 multi-clade 搜索方式；仅在 `-inputData` 为 `acc:` 时生效。 |
| `-multiT4multiClades <n>` | 配合 `multipleClade` 使用，指定候选 clade 搜索线程数，例如 `8`。 |
| `-polish` | 追加完成后执行 polish。 |

注意：上面的示例使用 FASTA 输入和 `-noti`，所以输出是 `mainDataFile_newNotInfer.txt`、`accessionNumbers_newNotInfer.txt`；`-searchMethod` 和 `-multiT4multiClades` 在这种 FASTA 输入下不会生效。

**各步骤的输入输出**

- 步骤 1（从零建树）：输入 `denovoFastaDir/denovod1.fas`、`dataInfo1.txt`、`NC_045512.fasta`、`ancestorSequence.tsv`、`outGroup.fas`；输出 `cgbDenovo1.nwk`、`cgbDenovo1.nwk.rerooted.nwk`、`dataInfoDenovo.txt`。
- 步骤 2（生成接口文件）：输入 `denovoFastaDir/denovod1.fas`、`NC_045512.fasta`、`dataInfo1.txt`、`cgbDenovo1.nwk.rerooted.nwk`；输出 `mainDataFile.txt`、`accessionNumbers.txt`。
- 步骤 3（节点分离与时间推断）：输入 `mainDataFile.txt`、`accessionNumbers.txt`、`dataInfoDenovo.txt`、`empty.txt`；主要输出 `mainDataFile.afterInferTime.txt`、`accessionNumbers.afterInferTime.txt`，另有若干中间文件。
- 步骤 4（追加新序列）：输入 `mainDataFile.afterInferTime.txt`、`accessionNumbers.afterInferTime.txt`、`dataInfo1.txt`、`appendFastaDir/append1.fas`；主要输出 `mainDataFile_newNotInfer.txt`、`accessionNumbers_newNotInfer.txt`，另有 `*_before_runOptimalProcedure.*`、`putative_error_sequences.txt` 等中间文件。

`denovod1.fas` 是初始建树序列，`append1.fas` 只在步骤 4 使用；`dataInfo1.txt` 是原始样本信息，步骤 2、4 也会读取；`NC_045512.fasta` 是参考基因组；`ancestorSequence.tsv` 是祖先序列；`outGroup.fas` 提供参考序列和外群用于定根；`empty.txt` 是步骤 3 所需的空 CGB ID 列表。`dataInfoDenovo.txt` 是步骤 1 生成的建树汇总信息，供步骤 3 使用。
