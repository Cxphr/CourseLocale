package fr.course;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.pathing.goals.Goal;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public final class LocalBaritoneDriver {
    // Baritone Fabric 1.20.0 conserve quatre workers non daemon, dont un en attente
    // du cache monde. Les créer comme threads de fond avant le premier chargement.
    // La méthode publique du JAR épinglé est surchargée par type de retour.
    static void preparerLabo() {
        try {
            var acces=MethodHandles.publicLookup().findStatic(
                    BaritoneAPI.getProvider().getPrimaryBaritone().getClass(),"a",MethodType.methodType(Executor.class));
            Executor executor=(Executor)acces.invokeExact();
            if (executor instanceof ThreadPoolExecutor groupe) {
                groupe.setThreadFactory(Thread.ofPlatform().daemon().name("course-baritone-",0).factory());
                System.out.println("[CourseLocale] Baritone en arrière-plan, workers existants="+groupe.getPoolSize());
            }
        } catch (Throwable e) {
            throw new IllegalStateException("Exécuteur Baritone 1.20.0 indisponible",e);
        }
    }
    public enum Result { IDLE, RUNNING, ARRIVED, TIMED_OUT, REVOKED, BLOCKED }
    interface Moteur {
        void lancer(Goal but);
        void annuler();
        void relacher();
    }
    static void configurer() {
        var s = BaritoneAPI.getSettings();
        s.allowBreak.value = false;
        s.allowBreakAnyway.value = List.of();
        s.allowPlace.value = false;
        s.allowInventory.value = false;
        s.allowParkour.value = false;
        s.allowParkourPlace.value = false;
        s.allowWaterBucketFall.value = false;
        s.allowDownward.value = false;
        s.maxFallHeightNoWater.value = 3;
        s.allowSprint.value = true;
        s.allowOvershootDiagonalDescend.value = false;
        s.renderPath.value = false;
        s.renderGoal.value = false;
    }
    static void marcheSurface() {
        var s=BaritoneAPI.getSettings();
        s.maxFallHeightNoWater.value=1;
        s.allowSprint.value=false;
    }
    static void sprintRepli() {
        BaritoneAPI.getSettings().allowSprint.value=true;
    }
    static boolean protege() {
        var s = BaritoneAPI.getSettings();
        return !s.allowBreak.value && s.allowBreakAnyway.value.isEmpty() && !s.allowPlace.value
                && !s.allowInventory.value && !s.allowParkourPlace.value && !s.allowWaterBucketFall.value;
    }
    private final BooleanSupplier localLeaseValid;
    private final Moteur moteur;
    private BooleanSupplier reached;
    private long deadlineTick, depuis;
    private double best;

    public LocalBaritoneDriver(BooleanSupplier valide) {
        this(valide, new Moteur() {
            IBaritone actif;
            public void lancer(Goal but) {
                actif = BaritoneAPI.getProvider().getPrimaryBaritone();
                actif.getCustomGoalProcess().setGoalAndPath(but);
            }
            public void annuler() {
                if (actif != null) {
                    var trajet = actif.getPathingBehavior();
                    if (!trajet.cancelEverything()) trajet.forceCancel();
                }
            }
            public void relacher() {
                if (actif != null) actif.getInputOverrideHandler().clearAllKeys();
                actif = null;
            }
        });
    }
    LocalBaritoneDriver(BooleanSupplier valide, Moteur moteur) {
        this.localLeaseValid = Objects.requireNonNull(valide);
        this.moteur = moteur;
    }
    public boolean start(Goal goal, BooleanSupplier reached, long nowTick, int maxTicks) {
        Objects.requireNonNull(goal);
        Objects.requireNonNull(reached);
        if (maxTicks <= 0) throw new IllegalArgumentException("maxTicks");
        try {
            if (!localLeaseValid.getAsBoolean()) { stop(); return false; }
            if (this.reached != null) return false;
            this.reached = reached;
            deadlineTick = nowTick + maxTicks;
            best = Double.POSITIVE_INFINITY;
            depuis = nowTick;
            moteur.lancer(goal);
            return true;
        } catch (RuntimeException ex) { throw nettoyage(ex); }
    }
    private RuntimeException nettoyage(RuntimeException ex) {
        try { stop(); } catch (RuntimeException autre) { ex.addSuppressed(autre); }
        return ex;
    }
    // Distance mesurée depuis le joueur, indépendamment de l'état du calcul de chemin.
    void progression(long tick, double distance) {
        if (distance < best - 0.4) { best = distance; depuis = tick; }
    }
    public Result tick(long nowTick) {
        if (reached == null) return Result.IDLE;
        try {
            Result r = !localLeaseValid.getAsBoolean() ? Result.REVOKED :
                    reached.getAsBoolean() ? Result.ARRIVED :
                    nowTick >= deadlineTick ? Result.TIMED_OUT :
                    nowTick - depuis >= 85 ? Result.BLOCKED : Result.RUNNING;
            if (r != Result.RUNNING) stop();
            return r;
        } catch (RuntimeException ex) { throw nettoyage(ex); }
    }
    public void stop() {
        if (reached == null) return;
        reached = null;
        try { moteur.annuler(); } finally { moteur.relacher(); }
    }
}
