param([ValidateSet('check','install','frontend','backend','start','stop','test-ui','test-api','test','build','health')]$Action='check')
$ErrorActionPreference='Stop'
$root=Split-Path $PSScriptRoot
Push-Location $root
try {
    $jdk=Get-ChildItem .local -Directory -Filter 'jdk*' -ErrorAction SilentlyContinue | Select-Object -First 1
    if($jdk){ $env:JAVA_HOME=$jdk.FullName }
    function Invoke-TrackerTask($dir,$exe,$paramsList) {
        Push-Location $dir
        try { & $exe @paramsList
            if($LASTEXITCODE){throw "$dir task failed"}
        } finally { Pop-Location }
    }
    switch($Action){
        check { node -v; npm.cmd -v; git --version; if($env:JAVA_HOME){ & "$env:JAVA_HOME/bin/javac.exe" -version }else{ javac -version }; Get-Service *postgres* }
        install { Invoke-TrackerTask frontend npm.cmd @('ci'); Invoke-TrackerTask backend .\gradlew.bat @('classes') }
        frontend { Invoke-TrackerTask frontend npm.cmd @('start') }
        backend { Invoke-TrackerTask backend .\gradlew.bat @('bootRun','--no-daemon') }
        health { Invoke-RestMethod http://localhost:8080/api/health }
        start {
            New-Item -ItemType Directory -Force .local | Out-Null
            foreach($part in 'backend','frontend'){
                if(Test-Path ".local/$part.pid"){throw 'Run stop first'}
                $proc=Start-Process powershell.exe -ArgumentList "-NoProfile -File ""$PSCommandPath"" $part" -PassThru -WindowStyle Hidden -RedirectStandardOutput "$root/.local/$part.log" -RedirectStandardError "$root/.local/$part-error.log"
                "$($proc.Id) $($proc.StartTime.Ticks)" | Set-Content ".local/$part.pid"
            }
        }
        stop {
            foreach($part in 'backend','frontend'){
                $file=".local/$part.pid"
                if(Test-Path $file){
                    $number,$ticks=(Get-Content $file) -split ' '
                    $proc=Get-Process -Id $number -ErrorAction SilentlyContinue
                    if($proc -and $proc.StartTime.Ticks -eq [long]$ticks){
                        taskkill.exe /PID $number /T /F
                        if($LASTEXITCODE){throw 'Unable to stop process'}
                    }
                    Remove-Item -LiteralPath $file
                }
            }
        }
        {$_ -in 'test','test-ui'} { Invoke-TrackerTask frontend npm.cmd @('test','--','--watch=false') }
        {$_ -in 'test','test-api'} { Invoke-TrackerTask backend .\gradlew.bat @('test') }
        build { Invoke-TrackerTask frontend npm.cmd @('run','build'); Invoke-TrackerTask backend .\gradlew.bat @('build') }
    }
} finally { Pop-Location }
