[CmdletBinding()]
param(
    [string]$Repository = "DhineshRozario/XCalls",
    [string]$OutputDirectory = (Join-Path $HOME "Downloads\XCalls")
)

$ErrorActionPreference = "Stop"

if ($Repository -notmatch "^[^/]+/[^/]+$") {
    throw "Repository must be in OWNER/REPO form."
}

$toolDirectories = @()
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) {
    $ghCandidates = @(
        (Join-Path $env:ProgramFiles "GitHub CLI\gh.exe"),
        (Join-Path $env:LOCALAPPDATA "Programs\GitHub CLI\gh.exe")
    )
    $ghPath = $ghCandidates | Where-Object { Test-Path $_ } | Select-Object -First 1
    if (-not $ghPath) {
        throw "GitHub CLI was not found. Install it from https://cli.github.com/ and rerun this script."
    }
    $toolDirectories += Split-Path $ghPath
}

if (-not (Get-Command git -ErrorAction SilentlyContinue)) {
    $gitCandidates = @(
        (Join-Path $env:ProgramFiles "Git\cmd\git.exe"),
        (Join-Path $env:ProgramFiles "Git\bin\git.exe")
    )
    $gitPath = $gitCandidates | Where-Object { Test-Path $_ } | Select-Object -First 1
    if (-not $gitPath) {
        throw "Git for Windows was not found. Install it, add Git\cmd to PATH, and rerun this script."
    }
    $toolDirectories += Split-Path $gitPath
}

if ($toolDirectories.Count -gt 0) {
    $toolDirectories = @($toolDirectories | Select-Object -Unique)
    $env:Path = ($toolDirectories -join ";") + ";" + $env:Path
}

if (-not (Get-Command gh -ErrorAction SilentlyContinue)) {
    throw "GitHub CLI is not available on PATH."
}
if (-not (Get-Command git -ErrorAction SilentlyContinue)) {
    throw "Git is not available on PATH."
}

& gh auth status --hostname github.com
if ($LASTEXITCODE -ne 0) {
    throw "Authenticate first by running 'gh auth login'."
}

function Get-LatestMainArtifact {
    param(
        [Parameter(Mandatory = $true)]
        [string]$ArtifactName
    )

    $response = & gh api "repos/$Repository/actions/artifacts" `
        --method GET `
        --raw-field "name=$ArtifactName" `
        --field "per_page=100"
    if ($LASTEXITCODE -ne 0) {
        throw "Could not query GitHub Actions artifacts for '$ArtifactName'."
    }

    $payload = ($response -join [Environment]::NewLine) | ConvertFrom-Json
    $matches = @(
        $payload.artifacts |
            Where-Object {
                $_.name -eq $ArtifactName -and
                -not $_.expired -and
                $_.workflow_run.head_branch -eq "main"
            } |
            Sort-Object created_at -Descending
    )

    if ($matches.Count -eq 0) {
        return $null
    }

    return $matches[0]
}

function Save-Artifact {
    param(
        [Parameter(Mandatory = $true)]
        [psobject]$Artifact
    )

    $runId = [string]$Artifact.workflow_run.id
    $destination = Join-Path $OutputDirectory "$($Artifact.name)-$runId"
    New-Item -ItemType Directory -Path $destination -Force | Out-Null

    & gh run download $runId `
        --repo $Repository `
        --name $Artifact.name `
        --dir $destination
    if ($LASTEXITCODE -ne 0) {
        throw "Download failed for '$($Artifact.name)' from workflow run $runId."
    }

    Write-Host "Downloaded $($Artifact.name) from run $runId to $destination"
}

$androidArtifact = Get-LatestMainArtifact -ArtifactName "xcalls-debug-apk"
if (-not $androidArtifact) {
    throw "No unexpired xcalls-debug-apk artifact from main was found."
}
Save-Artifact -Artifact $androidArtifact

$iosArtifact = Get-LatestMainArtifact -ArtifactName "xcalls-ios-ipa"
if (-not $iosArtifact) {
    throw "Android APK was downloaded, but no iOS IPA artifact from main was found. Merge the workflow changes, configure Apple signing secrets, and run Release on main with platform 'ios'."
}
Save-Artifact -Artifact $iosArtifact
