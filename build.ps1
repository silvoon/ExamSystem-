# 在线考试系统（单机版）· 编译脚本
# 纯 Java SE，不依赖 Maven / Gradle。
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $root

$javac = (Get-Command javac -ErrorAction Stop).Source
$jarTool = (Get-Command jar -ErrorAction Stop).Source
$outDir = Join-Path $root "out"
$distDir = Join-Path $root "dist"
$jarPath = Join-Path $distDir "ExamSystem.jar"

Write-Host "==> 清理编译目录" -ForegroundColor Cyan
if (Test-Path $outDir) {
    Remove-Item $outDir -Recurse -Force
}
New-Item -ItemType Directory -Path $outDir | Out-Null
New-Item -ItemType Directory -Path $distDir -Force | Out-Null

$sources = Get-ChildItem -Path (Join-Path $root "src") -Recurse -Filter *.java |
    Select-Object -ExpandProperty FullName
if ($sources.Count -eq 0) {
    throw "src 目录下没有找到 Java 源文件。"
}

Write-Host "==> 编译 $($sources.Count) 个 Java 文件（--release 11）" -ForegroundColor Cyan
& $javac --release 11 -encoding UTF-8 -d $outDir $sources
if ($LASTEXITCODE -ne 0) {
    throw "javac 编译失败，退出码 $LASTEXITCODE"
}

Write-Host "==> 复制题库资源" -ForegroundColor Cyan
Copy-Item (Join-Path $root "resources\questions.txt") (Join-Path $outDir "questions.txt") -Force

Write-Host "==> 打包 dist\ExamSystem.jar" -ForegroundColor Cyan
& $jarTool --create --file $jarPath --main-class com.exam.Main -C $outDir .
if ($LASTEXITCODE -ne 0) {
    throw "jar 打包失败，退出码 $LASTEXITCODE"
}

Write-Host ""
Write-Host "构建成功！" -ForegroundColor Green
Write-Host "  运行图形界面：run-gui.bat" -ForegroundColor Green
Write-Host "  运行控制台版：run-console.bat" -ForegroundColor Green
Write-Host "  可执行 JAR ：java -jar dist\ExamSystem.jar" -ForegroundColor Green
Write-Host "  自动化测试 ：test.bat" -ForegroundColor Green
