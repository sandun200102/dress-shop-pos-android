$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
function Read-Secret($prompt){
 $sec=Read-Host $prompt -AsSecureString
 $ptr=[Runtime.InteropServices.Marshal]::SecureStringToBSTR($sec)
 try{[Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)}finally{[Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr)}
}
$p=Read-Secret 'Developer password (12-128 characters)'
$c=Read-Secret 'Confirm developer password'
if($p.Length -lt 12 -or $p.Length -gt 128 -or $p -cne $c){throw 'Password must be 12-128 characters and match.'}
$salt=New-Object byte[] 24
$rng=[Security.Cryptography.RandomNumberGenerator]::Create();$rng.GetBytes($salt);$rng.Dispose()
$derive=New-Object Security.Cryptography.Rfc2898DeriveBytes($p,$salt,200000)
$key=$derive.GetBytes(32);$derive.Dispose()
$dir='android\app\src\main\assets';New-Item -Force -ItemType Directory $dir|Out-Null
@(("salt="+[Convert]::ToBase64String($salt)); ("hash="+[Convert]::ToBase64String($key))) | Set-Content -Encoding ASCII "$dir\developer.properties"
$p=$null;$c=$null
Write-Host 'Developer verification configured. Build the APK next.'
