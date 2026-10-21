# Deploys the registry YAMLs kept in this project into an MI registry:
#   read_timeout_*.yaml : FunctionalTest* TC096-TC099
#   apitest_*.yaml      : ApiValidationTest (request/config validation, SQL parameter binding)
# After deploying, run RegistryConfigCheckTest to confirm the MI accepts every file (apitest_invalid_* are invalid on purpose and are skipped there).
#
#   .\deploy-test-registry.ps1 -RegistryJdbcDir "<MI_HOME>\registry\config\jdbc"
#
# Source : src\test\resources\registry\jdbc\*.yaml
# Target : <MI_HOME>\registry\config\jdbc   (the file-based registry that backs conf:/jdbc/<apiName>.yaml)
# Also creates <target>\.metadata\<name>.yaml.meta (mediaType=text) when it is missing.
# The MI reads these files on demand, so no restart is needed for the YAMLs themselves.
param(
    [Parameter(Mandatory = $true)]
    [string]$RegistryJdbcDir
)

$ErrorActionPreference = 'Stop'
$source = Join-Path $PSScriptRoot 'src\test\resources\registry\jdbc'
if (-not (Test-Path $source)) { throw "Source folder not found: $source" }
if (-not (Test-Path $RegistryJdbcDir)) { throw "Target folder not found: $RegistryJdbcDir" }

$metaDir = Join-Path $RegistryJdbcDir '.metadata'
New-Item -ItemType Directory -Force $metaDir | Out-Null

Get-ChildItem $source -Filter '*.yaml' | ForEach-Object {
    Copy-Item $_.FullName $RegistryJdbcDir -Force
    $meta = Join-Path $metaDir ($_.Name + '.meta')
    if (-not (Test-Path $meta)) {
        $stamp = (Get-Date).ToString('ddd MMM dd HH:mm:ss', [Globalization.CultureInfo]::InvariantCulture) + " KST " + (Get-Date).Year
        [System.IO.File]::WriteAllText($meta, "#" + $stamp + "`nmediaType=text`n")
    }
    Write-Host ("deployed " + $_.Name)
}
