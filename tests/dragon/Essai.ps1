param([Parameter(Mandatory=$true)][string]$Dossier)
$ErrorActionPreference = 'Stop'
$source = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
if (Test-Path -LiteralPath $Dossier) {throw 'Le dossier de test doit être neuf'}
$dest = (New-Item -ItemType Directory -Path $Dossier).FullName
foreach($f in @('src','gradle','gradlew.bat','gradle.properties','settings.gradle','build.gradle','libs')) {
    Copy-Item -LiteralPath (Join-Path $source $f) -Destination $dest -Recurse
}
$code = Join-Path $dest 'src\main\java\fr\course'
Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'DragonTest.java') -Destination $code
function EditerCopie([string]$rel,[string]$mot,[string]$remplacement) {
    $p=Join-Path $dest $rel
    $texte=[IO.File]::ReadAllText($p)
    if (!$texte.Contains($mot)) { throw "Source incompatible $rel" }
    [IO.File]::WriteAllText($p,$texte.Replace($mot,$remplacement),[Text.UTF8Encoding]::new($false))
}
$classe='src\main\java\fr\course\Course.java'
$survie='src\main\java\fr\course\Survie.java'
EditerCopie 'build.gradle' 'CourseLocale-Lab' 'Fixture-Dragon'
EditerCopie 'build.gradle' 'course.profil=labo' 'course.profil=fixture-dragon'
EditerCopie 'build.gradle' "vmArg '-XX:ActiveProcessorCount=4'" "vmArgs '-XX:ActiveProcessorCount=3', '-XX:TieredStopAtLevel=2'"
EditerCopie 'gradle.properties' '-Xmx1300m' '-Xmx800m -XX:ActiveProcessorCount=2 -XX:TieredStopAtLevel=1'
EditerCopie 'gradle.properties' 'workers.max=3' 'workers.max=1'
EditerCopie $classe 'renderDistance().set(7)' 'renderDistance().set(8)'
EditerCopie $classe 'CourseLocale-Lab' 'Fixture-Dragon'
EditerCopie $classe '"labo"' '"fixture-dragon"'
EditerCopie $classe '"Course-"' '"DRAGON-"'
EditerCopie $classe 'Création ' 'HORS SCORE - Création '
EditerCopie $survie 'private int entreePortail;' 'private int entreePortail; private java.util.concurrent.CompletableFuture<Void> preparation;'
EditerCopie $survie 'terrain.t=++t;' @'
        terrain.t=++t;
        if (t==1) {
            log.accept("DRAGON HORS SCORE - portail de test, armure et épée en netherite, arc Puissance V Infinité, flèches, perles, nourriture, totem, pioche, blocs et eau fournis");
            bail.attendre("minecraft:the_end");
            preparation=DragonTest.preparer(mc); return null;
        }
        if (!preparation.isDone()) return t>400?"Préparation expirée":null;
        preparation.join();
        if (mc.level.dimension()!=net.minecraft.world.level.Level.END)
            return t>1800?"Transition de test expirée":null;
        if (expedition==null) {
            expedition=new Expedition(terrain,inv,terrain.pieds());
            revenu=true; surface=true;
            LocalBaritoneDriver.marcheSurface();
        }
'@
EditerCopie $survie 'citadelle==null || !citadelle.entreeAttendue()' 'preparation==null || !preparation.isDone()'
$profil=New-Item -ItemType Directory -Path (Join-Path $dest 'Fixture-Dragon')
@('onboardAccessibility:false','pauseOnLostFocus:false','renderDistance:8','simulationDistance:5','maxFps:40','tutorialStep:none','soundCategory_master:0.0') | Set-Content -Encoding ascii (Join-Path $profil.FullName 'options.txt')
Push-Location $dest
try { & .\gradlew.bat --offline runClient -PautoCourse; if ($LASTEXITCODE) {throw 'Échec du client de test'} }
finally { Pop-Location }
