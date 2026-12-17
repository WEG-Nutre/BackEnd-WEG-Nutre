function Test-BackendJdk([string]$Directory) {
    if (-not $Directory) { return $false }
    $release = Join-Path $Directory 'release'
    return (Test-Path -LiteralPath "$Directory/bin/java.exe") -and
        (Test-Path -LiteralPath "$Directory/bin/javac.exe") -and
        (Test-Path -LiteralPath $release) -and
        (Select-String -LiteralPath $release -Pattern '^JAVA_VERSION="21(\.|")' -Quiet)
}

function Get-BackendJdk {
    $root = Join-Path $env:LOCALAPPDATA 'WEG-Nutre'
    $destination = Join-Path $root 'jdk-21'
    foreach ($candidate in @($env:JAVA_HOME, $env:JAVA_HOME_21_X64, $destination)) {
        if (Test-BackendJdk $candidate) { return $candidate }
    }
    foreach ($parent in @("$env:USERPROFILE/.jdks", "$env:ProgramFiles/Eclipse Adoptium",
            "$env:ProgramFiles/Java", "$env:LOCALAPPDATA/Programs/Eclipse Adoptium")) {
        foreach ($dir in (Get-ChildItem -LiteralPath $parent -Directory -ErrorAction SilentlyContinue)) {
            if (Test-BackendJdk $dir.FullName) { return $dir.FullName }
        }
    }

    if (Test-Path -LiteralPath $destination) {
        throw "JDK incompleto em $destination. Verifique a pasta antes de tentar novamente."
    }
    $processor = $env:PROCESSOR_ARCHITECTURE
    if ($env:PROCESSOR_ARCHITEW6432) { $processor = $env:PROCESSOR_ARCHITEW6432 }
    $arch = switch ($processor) {
        'AMD64' { 'x64' }
        'ARM64' { 'aarch64' }
        default { throw 'Configure JAVA_HOME para um JDK 21 compativel com este processador.' }
    }
    [Console]::Error.WriteLine('Baixando o JDK 21 do Eclipse Adoptium para o backend...')
    $temp = Join-Path $root ([guid]::NewGuid().ToString())
    New-Item -ItemType Directory -Path $temp -Force | Out-Null
    try {
        $url = "https://api.adoptium.net/v3/assets/latest/21/hotspot?architecture=$arch&image_type=jdk&os=windows"
        $assets = Invoke-RestMethod -Uri $url
        $package = $assets[0].binary.package
        if (-not $package.link -or -not $package.checksum) { throw 'JDK 21 indisponivel para esta arquitetura.' }
        $zip = Join-Path $temp 'jdk.zip'
        $ProgressPreference = 'SilentlyContinue'
        Invoke-WebRequest -UseBasicParsing -Uri $package.link -OutFile $zip
        if ((Get-FileHash -LiteralPath $zip -Algorithm SHA256).Hash -ne $package.checksum) {
            throw 'Falha na verificacao SHA-256 do JDK 21.'
        }
        Expand-Archive -LiteralPath $zip -DestinationPath $temp -Force
        $jdk = Get-ChildItem -LiteralPath $temp -Directory | Where-Object { Test-BackendJdk $_.FullName } | Select-Object -First 1
        if (-not $jdk) { throw 'O arquivo baixado nao contem um JDK 21 valido.' }
        try { [IO.Directory]::Move($jdk.FullName, $destination) }
        catch { if (-not (Test-BackendJdk $destination)) { throw } }
        return $destination
    } finally {
        Remove-Item -LiteralPath $temp -Recurse -Force
    }
}
