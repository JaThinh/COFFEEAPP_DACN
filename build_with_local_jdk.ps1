$env:JAVA_HOME = 'D:\tools\jdk-17.0.17+10'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
& "$env:JAVA_HOME\bin\java.exe" -version
Set-Location 'd:\App\COFFEE-main'
./gradlew.bat assembleDebug
