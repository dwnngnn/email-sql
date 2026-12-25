$ErrorActionPreference = 'Stop'

$tomcat = 'C:\Downloads\Tomcat\apache-tomcat-9.0.123\bin\catalina.bat'
if (-not (Test-Path -LiteralPath $tomcat)) {
    throw "Tomcat startup script was not found: $tomcat"
}

$username = Read-Host 'Gmail sender address'
if ([string]::IsNullOrWhiteSpace($username)) {
    throw 'A Gmail sender address is required.'
}

$securePassword = Read-Host 'Gmail App Password (input is hidden)' -AsSecureString
$passwordPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)

try {
    $env:GMAIL_USERNAME = $username.Trim()
    $env:GMAIL_APP_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPointer).Replace(' ', '').Trim()

    & $tomcat run
}
finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPointer)
    Remove-Item Env:GMAIL_APP_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:GMAIL_USERNAME -ErrorAction SilentlyContinue
}
