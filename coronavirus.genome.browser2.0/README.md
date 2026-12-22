# CGB 2.0 快速运行指南

## 设置仓库根目录

Windows 11 x64 · PowerShell。两个项目共用同一个根目录。首次使用时只改下面这一行，填入仓库的完整路径。执行后当前窗口立即生效。

```powershell
$env:CgbRoot = 'C:\Test\CGB'
```

**永久保存路径（可选）**　在同一窗口执行下面这行，将路径保存为当前用户的环境变量。两个项目只需保存一次，临时使用可跳过。

```powershell
[Environment]::SetEnvironmentVariable('CgbRoot', $env:CgbRoot, 'User')
```

保存后，新开的 PowerShell 会自动读取路径。输入 `$env:CgbRoot` 即可查看。若显示为空，完全退出终端后重新打开。仓库迁移后，修改第一行并重新执行上面两行。

## 1. 获取代码

两个项目共用一份仓库。首次下载和后续更新二选一。

```powershell
# 首次下载到指定目录。
git clone https://github.com/EvolGenLab/CGB.git "$env:CgbRoot"
```

```powershell
# 已有仓库时，更新当前分支。
git -C "$env:CgbRoot" pull --ff-only
```

## 2. 准备 JDK 8 和 Maven（按需下载）

已有 JDK 8 和 Maven 3.9+ 时直接跳到第 3 节。只缺一项就只执行对应代码块。

```powershell
# 进入仓库根目录。
Set-Location -LiteralPath $env:CgbRoot -ErrorAction Stop
# 从 Amazon 下载 JDK 8。构建需要 javac，只有 JRE 时也要下载。
curl.exe -fL https://corretto.aws/downloads/latest/amazon-corretto-8-x64-windows-jdk.zip -o jdk8.zip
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

## 3. 构建 CGB 2.0

首次运行或更新代码后执行。若版本不符或命令找不到，回到第 2 节补齐对应工具。看到 `BUILD SUCCESS` 再启动。

```powershell
# 检查子项目目录，返回 True 后继续。
Test-Path -LiteralPath "$env:CgbRoot\coronavirus.genome.browser2.0\pom.xml" -PathType Leaf
# 进入子项目，记住原目录。
Push-Location -LiteralPath "$env:CgbRoot\coronavirus.genome.browser2.0" -ErrorAction Stop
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

## 4. 启动 CGB 2.0

已永久保存路径且构建成功后，下次直接执行本节即可。若只临时设置了路径，新开窗口后先执行手册开头的赋值命令。

```powershell
# 进入项目目录，确保程序能找到配置文件。
Set-Location -LiteralPath "$env:CgbRoot\coronavirus.genome.browser2.0" -ErrorAction Stop
# 读取本项目的依赖路径。
$deps = (Get-Content .\target\classpath.txt -Raw -ErrorAction Stop).Trim()
# 有项目 JDK 时优先使用，否则沿用本机的 JAVA_HOME。
if (Test-Path -LiteralPath "$env:CgbRoot\jdk8\bin\java.exe") { $env:JAVA_HOME = "$env:CgbRoot\jdk8" }
# 将有效的 JAVA_HOME 加到当前窗口的 PATH 前面。
if ($env:JAVA_HOME -and (Test-Path -LiteralPath "$env:JAVA_HOME\bin\java.exe")) { $env:Path = "$env:JAVA_HOME\bin;$env:Path" }
# 启动程序，最大堆内存为 16 GB。
java -Xmx16g -cp "target\classes;target\cgb2-1.0.0.jar;$deps" genBrowser2.gui.main.GenBrowser2MainFrame
```

弹出文件选择框后，选择本机的数据包。主窗口显示数据即启动成功。
