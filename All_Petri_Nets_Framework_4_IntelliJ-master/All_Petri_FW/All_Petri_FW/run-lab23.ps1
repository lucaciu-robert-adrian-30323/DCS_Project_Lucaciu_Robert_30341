param([switch]$Gui)
$ErrorActionPreference = 'Stop'
# Script is installed at the root of the existing Maven module.
$moduleRoot = $PSScriptRoot
$javaHomeLab23 = 'C:/Program Files/Eclipse Adoptium/jdk-21.0.6.7-hotspot'
$javacLab23 = Join-Path $javaHomeLab23 'bin/javac.exe'
$javaLab23 = Join-Path $javaHomeLab23 'bin/java.exe'
if (-not (Test-Path -LiteralPath $javacLab23)) {
    $javacLab23 = (Get-Command javac -ErrorAction Stop).Source
    $javaLab23 = Join-Path (Split-Path $javacLab23) 'java.exe'
}
$jarLab23 = Join-Path $env:USERPROFILE '.m2/repository/org/jfree/jfreechart/1.5.3/jfreechart-1.5.3.jar'
if (-not (Test-Path -LiteralPath $jarLab23)) { throw 'Lipseste jfreechart-1.5.3.jar din cache-ul Maven. Ruleaza mvn compile in modul.' }
$classesLab23 = Join-Path $moduleRoot 'target/lab23-classes'
$argsLab23 = Join-Path $moduleRoot 'target/lab23-sources.args'
# Remove only this script's generated output; no stale deleted models on the classpath.
$resolvedClassesLab23 = [System.IO.Path]::GetFullPath($classesLab23)
$expectedTargetLab23 = [System.IO.Path]::GetFullPath((Join-Path $moduleRoot 'target')) + [System.IO.Path]::DirectorySeparatorChar
if (-not $resolvedClassesLab23.StartsWith($expectedTargetLab23)) { throw 'Cale target invalida.' }
if (Test-Path -LiteralPath $resolvedClassesLab23) { Remove-Item -LiteralPath $resolvedClassesLab23 -Recurse -Force }
New-Item -ItemType Directory -Force $classesLab23 | Out-Null
$sourcesLab23 = @(Get-ChildItem -LiteralPath (Join-Path $moduleRoot 'src') -Filter '*.java' -Recurse)
$sourcesLab23 += Get-ChildItem -LiteralPath (Join-Path $moduleRoot 'tests') -Filter 'Lab23*Verification.java'
$sourcesLab23 | ForEach-Object { '"' + $_.FullName.Replace('\','/') + '"' } | Set-Content -LiteralPath $argsLab23 -Encoding ascii
& $javacLab23 --release 11 -encoding UTF-8 -cp $jarLab23 -d $classesLab23 "@$argsLab23"
if ($LASTEXITCODE -ne 0) { throw 'Compilarea a esuat.' }
$cpLab23 = "$classesLab23;$jarLab23"
& $javaLab23 '-Djava.awt.headless=true' -cp $cpLab23 Lab23Verification
if ($LASTEXITCODE -ne 0) { throw 'Verificarea a esuat.' }
& $javaLab23 '-Djava.awt.headless=true' -cp $cpLab23 Lab23GuiVerification (Join-Path $moduleRoot 'lab23-gui-validation')
if ($LASTEXITCODE -ne 0) { throw 'Verificarea desenului retelelor a esuat.' }
& $javaLab23 '-Djava.awt.headless=true' -cp $cpLab23 DCS_FuzzyLab.Lab23.LabExperiments (Join-Path $moduleRoot 'lab23-results')
if ($LASTEXITCODE -ne 0) { throw 'Experimentele au esuat.' }
if ($Gui) { & $javaLab23 -cp $cpLab23 DCS_FuzzyLab.Lab23.Lab23Demo }
