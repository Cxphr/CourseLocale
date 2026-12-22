param([Parameter(Mandatory=$true)][string]$Dossier,[switch]$Enterre,[switch]$Drainage)
$ErrorActionPreference = 'Stop'
$source = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
if (Test-Path -LiteralPath $Dossier) {throw 'Le dossier de test doit être neuf'}
$dest = (New-Item -ItemType Directory -Path $Dossier).FullName
foreach($f in @('src','gradle','gradlew.bat','gradle.properties','settings.gradle','build.gradle','libs')) {
    Copy-Item -LiteralPath (Join-Path $source $f) -Destination $dest -Recurse
}
$code = Join-Path $dest 'src\main\java\fr\course'
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'PortailTest.java') -Destination $code
function EditerCopie([string]$rel,[string]$mot,[string]$remplacement) {
    $p=Join-Path $dest $rel
    $texte=[IO.File]::ReadAllText($p)
    if (!$texte.Contains($mot)) { throw "Source incompatible $rel" }
    [IO.File]::WriteAllText($p,$texte.Replace($mot,$remplacement),[Text.UTF8Encoding]::new($false))
}
$classe='src\main\java\fr\course\Course.java'
if ($Enterre) { EditerCopie 'src\main\java\fr\course\PortailTest.java' 'ENTERRE=false' 'ENTERRE=true' }
if ($Drainage) {
    # Laisser la dernière source couler avant de la reprendre pour éprouver le contrôle des six cases.
    EditerCopie 'src\main\java\fr\course\Fonderie.java' 'if (ter.t-clic>160)' 'if (rang==9 && ter.t-clic<10) return; if (ter.t-clic>160)'
}
$survie='src\main\java\fr\course\Survie.java'
EditerCopie 'build.gradle' 'CourseLocale-Lab' 'Fixture-Portail'
EditerCopie 'build.gradle' 'course.profil=labo' 'course.profil=fixture-portail'
EditerCopie 'build.gradle' "vmArg '-XX:ActiveProcessorCount=4'" "vmArgs '-XX:ActiveProcessorCount=3', '-XX:TieredStopAtLevel=2'"
EditerCopie 'gradle.properties' '-Xmx1300m' '-Xmx800m -XX:ActiveProcessorCount=2 -XX:TieredStopAtLevel=1'
EditerCopie 'gradle.properties' 'workers.max=3' 'workers.max=1'
EditerCopie $classe 'renderDistance().set(7)' 'renderDistance().set(5)'
EditerCopie $classe 'CourseLocale-Lab' 'Fixture-Portail'
EditerCopie $classe '"labo"' '"fixture-portail"'
EditerCopie $classe '"Course-"' '"FIXTURE-"'
EditerCopie $classe 'Création ' 'HORS SCORE - Création '
EditerCopie $survie 'private int entreePortail;' 'private int entreePortail; private java.util.concurrent.CompletableFuture<Void> preparation;'
EditerCopie $survie 'if (expedition!=null) return suite();' 'if (expedition!=null) return "Nether atteint (test hors score)";'
EditerCopie $survie 'terrain.t=++t;' @'
        terrain.t=++t;
        if (t>5400) return "Limite du test isolé";
        if (t==1) {
            log.accept("FIXTURE HORS SCORE - Bassins, 2 seaux vides, pierre, pioche, briquet. Zéro obsidienne.");
            preparation=PortailTest.preparer(mc); return null;
        }
        if (!fondu) {
            if (t>300) return "Fixture non prête";
            if (t<40 || !preparation.isDone()) return null;
            preparation.join();
            if (inv.n(FLINT_AND_STEEL)==0) return null;
            fondu=true; surface=true;
        }
'@
$profil=New-Item -ItemType Directory -Path (Join-Path $dest 'Fixture-Portail')
@('onboardAccessibility:false','pauseOnLostFocus:false','renderDistance:5','simulationDistance:5','maxFps:40','tutorialStep:none','soundCategory_master:0.0') | Set-Content -Encoding ascii (Join-Path $profil.FullName 'options.txt')
Push-Location $dest
try { & .\gradlew.bat --offline runClient -PautoCourse; if ($LASTEXITCODE) {throw 'Échec du client de test'} }
finally { Pop-Location }
