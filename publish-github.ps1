param([ValidatePattern('^[a-zA-Z0-9_.-]+$')][string]$RepoName = 'Treasure-Quest-OS')
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
function Run([string]$Exe, [string[]]$Arg) {
    & $Exe @Arg
    if ($LASTEXITCODE -ne 0) { throw "$Exe failed with exit code $LASTEXITCODE" }
}
foreach ($tool in @('git','gh')) {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) { throw "Missing $tool. Install Git and GitHub CLI and reopen PowerShell." }
}
& gh auth status --hostname github.com
if ($LASTEXITCODE -ne 0) { Run 'gh' @('auth','login','--hostname','github.com','--git-protocol','https','--web','--scopes','workflow') }
Run 'gh' @('auth','setup-git','--hostname','github.com')
$owner = (& gh api --hostname github.com user --jq '.login')
if ($LASTEXITCODE -ne 0 -or -not $owner) { throw 'Cannot identify GitHub account.' }
$repo = "$owner/$RepoName"
Write-Host "Target: https://github.com/$repo (PRIVATE)"
& gh repo view $repo --json nameWithOwner 2>$null
if ($LASTEXITCODE -eq 0) { throw 'Repository already exists. No changes made to it. Choose another name or use your existing repository manually.' }
if (Test-Path .git) { throw 'This folder already contains a Git repository. Use a fresh extraction to avoid changing existing history.' }
Run 'git' @('init','-b','main')
Run 'git' @('add','--all')
Run 'git' @('commit','-m','Initial Treasure Quest OS P4.2 Android GPS alpha')
Run 'gh' @('repo','create',$repo,'--private','--source=.','--remote=origin','--push')
Write-Host "Repository: https://github.com/$repo"
Write-Host "Builds and downloadable APK: https://github.com/$repo/actions"
Write-Host 'The initial push triggers the Android APK workflow. A successful run is required before an APK exists.'
