
param(
    [ValidateSet("firefox", "chromium", "edge")]
    [string]$Browser = "firefox"
)

$ErrorActionPreference = "Stop"

$projectDir = $PSScriptRoot
$evidenceDir = Join-Path $projectDir "evidence"
$reportDir = Join-Path $projectDir "target\reports"
$reportFile = Join-Path $reportDir "surefire.html"

$browserTitle = switch ($Browser) {
    "firefox"  { "Firefox" }
    "chromium" { "Chromium" }
    "edge"     { "Microsoft Edge" }
}

Write-Host "`nRunning CLOUD-61 tests on $browserTitle..." -ForegroundColor Cyan

Push-Location $projectDir

try {
    # Run tests for the selected browser.
    & mvn clean test "-Dbrowser=$Browser"

    if ($LASTEXITCODE -ne 0) {
        throw "Tests failed for $browserTitle. See the Maven output and failure evidence."
    }

    # Generate the report from existing test results without rerunning tests.
    & mvn surefire-report:report-only

    if ($LASTEXITCODE -ne 0) {
        throw "HTML report generation failed for $browserTitle."
    }

    if (-not (Test-Path $reportFile)) {
        throw "Expected report was not found: $reportFile"
    }

    New-Item -ItemType Directory -Force -Path $evidenceDir | Out-Null

    # Add the correct browser label to this browser's report.
    $html = Get-Content -LiteralPath $reportFile -Raw
    $banner = @"
<div style="padding:16px;border:1px solid #888;margin:16px 0;">
<h2>Browser Tested: $browserTitle</h2>
<p>Results from the latest successful $browserTitle test execution.</p>
</div>
"@

    if ($html -match "(?i)<body[^>]*>") {
        $html = [regex]::Replace(
            $html,
            "(?i)<body[^>]*>",
            { param($match) $match.Value + "`r`n" + $banner },
            1
        )
    }
    else {
        throw "Could not find the HTML body element to label the report."
    }

    $outputFile = Join-Path $evidenceDir "$Browser-report.html"
    Set-Content -LiteralPath $outputFile -Value $html -Encoding UTF8

    Write-Host "`nReport saved: $outputFile" -ForegroundColor Green
    Write-Host "Browser: $browserTitle" -ForegroundColor Green
}
finally {
    Pop-Location
}
