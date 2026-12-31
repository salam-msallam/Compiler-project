Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$exitCode = 0

Push-Location -LiteralPath $root
try {
    Write-Host 'Compiling production and test sources and resolving the runtime classpath...'
    & .\mvnw.cmd -q test-compile dependency:build-classpath '-Dmdep.outputFile=target/member3-classpath.txt'
    if ($LASTEXITCODE -ne 0) { throw "Maven failed (exit $LASTEXITCODE)" }

    $dependencies = (Get-Content -Raw -LiteralPath 'target/member3-classpath.txt').Trim()
    if (!$dependencies) { throw 'Empty Maven classpath' }
    $classpath = @('target/test-classes', 'target/classes', $dependencies) -join [IO.Path]::PathSeparator
    $suites = [ordered]@{
        TemplateIntegrationTest = 8
        TemplateErrorTest       = 6
        CssAstVisitorTest       = 4
    }

    Write-Host 'Running Member 3 Java test harnesses...'
    $methods = 0
    $checks = 0
    foreach ($suite in $suites.Keys) {
        Write-Host "Running $suite"
        $lines = @(& java -cp $classpath "com.compiler.visitor.$suite")
        $status = $LASTEXITCODE
        foreach ($line in $lines) { Write-Host $line }
        if ($status -ne 0) { throw "$suite failed (exit $status)" }

        $passed = @($lines | Where-Object { $_ -match '^PASS test\w+ ' } | Sort-Object -Unique)
        if ($passed.Count -ne $suites[$suite] -or
                $lines[-1] -notmatch '^PASS methods=(\d+) checks=([1-9]\d*)$') {
            throw "$suite did not report all expected tests"
        }
        if ([int]$Matches[1] -ne $suites[$suite]) { throw "Unexpected method count in $suite" }
        $methods += [int]$Matches[1]
        $checks += [int]$Matches[2]
    }
    Write-Host "PASS Member 3: $methods methods, $checks checks"
} catch {
    [Console]::Error.WriteLine("FAIL Member 3: $($_.Exception.Message)")
    $exitCode = 1
} finally {
    Pop-Location
}
exit $exitCode
