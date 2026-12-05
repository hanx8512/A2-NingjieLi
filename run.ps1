param([switch]$Test)
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    $compiler = $null
    if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\javac.exe'))) {
        $compiler = (Join-Path $env:JAVA_HOME 'bin\javac.exe')
    } elseif (Get-Command javac -ErrorAction SilentlyContinue) {
        $compiler = (Get-Command javac).Source
    } else {
        $bundled = Get-ChildItem "$env:USERPROFILE\.vscode\extensions\redhat.java-*\jre\*\bin\javac.exe" -ErrorAction SilentlyContinue |
            Sort-Object FullName -Descending | Select-Object -First 1
        if ($bundled) { $compiler = $bundled.FullName }
    }
    if (-not $compiler) { throw 'Install JDK 17 or newer and set JAVA_HOME, or install the VS Code Java extension.' }
    $runtime = Join-Path (Split-Path $compiler) 'java.exe'
    New-Item -ItemType Directory -Path out,evidence -Force | Out-Null
    $sources = @(Get-ChildItem src\*.java | ForEach-Object { $_.FullName })
    if ($Test) { $sources += @(Get-ChildItem test\*.java | ForEach-Object { $_.FullName }) }
    & $compiler --release 17 -encoding UTF-8 -Xlint:all -Werror -d out @sources
    if ($LASTEXITCODE -ne 0) { throw 'Compilation failed.' }
    & $runtime '-Dfile.encoding=UTF-8' -cp out AssignmentTwo | Tee-Object -FilePath evidence\demo-output.txt
    if ($LASTEXITCODE -ne 0) { throw 'Demonstration failed.' }
    if ($Test) {
        & $runtime '-Dfile.encoding=UTF-8' -cp out ParkTests | Tee-Object -FilePath evidence\test-output.txt
        if ($LASTEXITCODE -ne 0) { throw 'Tests failed.' }
    }
} finally {
    Pop-Location
}
