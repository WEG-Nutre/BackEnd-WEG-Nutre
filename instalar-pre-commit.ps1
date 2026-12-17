$ErrorActionPreference = 'Stop'

function Install-WegPackage([string]$PackageId) {
    if (-not (Get-Command winget -ErrorAction SilentlyContinue)) {
        throw "Instale $PackageId ou o App Installer (winget) e execute novamente."
    }
    winget install --id $PackageId --exact --source winget
    if ($LASTEXITCODE -ne 0) { throw "Falha ao instalar $PackageId." }
}

function Find-WegPython {
    foreach ($command in @('py.exe', 'python.exe', "$env:LOCALAPPDATA\Programs\Python\Python314\python.exe")) {
        $exe = Get-Command $command -ErrorAction SilentlyContinue
        if ($exe -and $exe.Source -notlike '*\WindowsApps\python.exe') {
            $path = & $exe.Source -c 'import sys; print(sys.executable) if sys.version_info >= (3, 11) else sys.exit(1)'
            if ($LASTEXITCODE -eq 0) { return $path }
        }
    }
}

Push-Location -LiteralPath $PSScriptRoot
try {
    $hooksDir = git rev-parse --git-path hooks
    if ($LASTEXITCODE -ne 0) { throw 'Execute em um clone Git do backend.' }
    $customHooks = git config --get core.hooksPath
    if ($customHooks) { throw "Revise core.hooksPath antes de instalar: $customHooks" }

    $guard = 'hooks/prepare-commit-msg'
    $target = Join-Path $hooksDir 'prepare-commit-msg'
    if ((Test-Path -LiteralPath $target) -and
        -not (Select-String -LiteralPath $target -SimpleMatch '# WEG-Nutre: protecao local de branches' -Quiet)) {
        throw "Ja existe outro hook em $target. Revise-o antes de instalar."
    }

    $refTarget = Join-Path $hooksDir 'reference-transaction'
    if ((Test-Path -LiteralPath $refTarget) -and
        -not (Select-String -LiteralPath $refTarget -SimpleMatch '# WEG-Nutre: validacao de criacao de branches' -Quiet)) {
        throw "Ja existe outro hook em $refTarget. Revise-o antes de instalar."
    }

    $python = Find-WegPython
    if (-not $python) {
        Install-WegPackage 'Python.Python.3.14'
        $python = Find-WegPython
        if (-not $python) { throw 'Reabra o terminal e execute novamente com Python 3.11 ou superior.' }
    }
    & .\mvnw.cmd --version
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao preparar o Maven e o JDK 21.' }
    & $python -m pip install --disable-pip-version-check pre-commit==4.7.0
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao instalar o pre-commit.' }
    & $python -m pre_commit install-hooks
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao baixar as dependencias dos hooks.' }
    & $python -m pre_commit install --allow-missing-config
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao ativar o pre-commit no clone.' }
    Copy-Item -LiteralPath 'hooks/validar_branch.py' -Destination $hooksDir -Force
    Copy-Item -LiteralPath 'hooks/check-merged-branch.py' -Destination $hooksDir -Force
    $pythonFile = Join-Path $hooksDir 'weg-python.txt'
    [IO.File]::WriteAllText($ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($pythonFile), $python + "`n", [Text.UTF8Encoding]::new($false))
    Copy-Item -LiteralPath $guard -Destination $target -Force
    Copy-Item -LiteralPath 'hooks/reference-transaction' -Destination $refTarget -Force
    & $python -m pre_commit run --all-files
    if ($LASTEXITCODE -ne 0) { throw 'Verificacoes falharam. Corrija os erros acima e repita a instalacao.' }
    Write-Host 'Backend pronto para desenvolver. Hooks ativos e compilacao Java aprovada.'
} finally {
    Pop-Location
}
