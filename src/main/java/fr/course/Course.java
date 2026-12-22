package fr.course;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelResource;
import java.nio.file.*;
import java.time.Instant;
import java.util.UUID;

public final class Course implements ClientModInitializer {
    private Minecraft mc;
    private Canal ui;
    private Bail bail;
    private Survie bot;
    private String monde, erreur = "—", dernier = "";
    private long debut, duree, tick, dateSortie;
    private int attente;
    private boolean auto;
    private Path journal;

    public void onInitializeClient() {
        mc = Minecraft.getInstance();
        if (!labo()) {
            System.out.println("[CourseLocale] Profil refusé, mod inerte.");
            return;
        }
        auto = Boolean.getBoolean("course.auto");
        ui = new Canal();
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            if (bail != null && !valide()) fin(motif());
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            try { boucle(); }
            catch (RuntimeException e) { e.printStackTrace(); fin(e.toString()); }
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            if (monde != null) fin("Fermeture");
            if (ui != null) ui.fermer();
        });
    }
    private boolean labo() {
        return "labo".equals(System.getProperty("course.profil"))
                && mc.gameDirectory.toPath().toAbsolutePath().normalize().endsWith("CourseLocale-Lab");
    }
    private String dim() { return mc.level == null ? "Menu" : mc.level.dimension().identifier().toString(); }
    private Bail.Etat observer() {
        var s = mc.getSingleplayerServer();
        var p = mc.player;
        var c = mc.getConnection();
        var d = s == null ? null : s.getWorldData();
        var chemin = s == null ? null : s.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize();
        boolean local = mc.isLocalServer() && !mc.isMultiplayerServer() && c != null
                && c.getConnection().isMemoryConnection() && c.getConnection().isConnected()
                && s != null && s.isRunning() && monde != null
                && chemin.equals(mc.gameDirectory.toPath().toAbsolutePath().normalize().resolve("saves").resolve(monde));
        return new Bail.Etat(labo(),local,s == null || s.isPublished(),p != null && p.isAlive()
                && p.getHealth() > 0, d != null && !d.isAllowCommands() && !d.isHardcore()
                && d.getDifficulty() == Difficulty.NORMAL && d.getGameType() == GameType.SURVIVAL
                && mc.gameMode != null && mc.gameMode.getPlayerMode() == GameType.SURVIVAL,
                s,chemin,mc.level,p == null ? null : p.getUUID(),dim());
    }
    private String motif() {
        var raison = bail.verifier(observer(),System.nanoTime());
        return raison != null ? raison : !LocalBaritoneDriver.protege() ? "Réglages Baritone modifiés" : null;
    }
    private boolean valide() { return bail != null && motif() == null; }
    private void creer() {
        if (!(mc.gui.screen() instanceof TitleScreen) || mc.level != null || !labo() || mc.isDemo()) {
            erreur = "Revenir au menu principal du labo"; return;
        }
        LocalBaritoneDriver.preparerLabo();
        monde = "Course-" + UUID.randomUUID();
        journal = mc.gameDirectory.toPath().resolve(monde + ".log");
        debut = System.nanoTime();
        attente = 0;
        mc.options.pauseOnLostFocus = false;
        mc.options.renderDistance().set(7);
        mc.options.framerateLimit().set(System.getProperty("course.codex")==null ? 45 : 25);
        log("Création " + monde + " SURVIVAL NORMAL structures=oui bonus=non commandes=non aléatoire");
        var reglages = new LevelSettings(monde, GameType.SURVIVAL,
                new LevelSettings.DifficultySettings(Difficulty.NORMAL,false,false),false,WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(monde,reglages,
                WorldOptions.defaultWithRandomSeed().withBonusChest(false).withStructures(true),
                WorldPresets::createNormalWorldDimensions,mc.gui.screen());
    }
    private void boucle() {
        tick++;
        if (ui == null) return;
        if (!ui.vivant()) {
            if (monde != null) fin("Panneau fermé");
            auto = false;
            return;
        }
        int choix = ui.demande.getAndSet(0);
        if (choix < 0) { auto = false; if (monde != null) fin("Arrêt manuel"); }
        if (dateSortie > 0 && tick >= dateSortie) { dateSortie = 0; mc.stop(); return; }
        if (auto && mc.isGameLoadFinished() && mc.gui.screen() instanceof TitleScreen && mc.gui.overlay() == null
                && tick > 60) { choix = 1; auto = false; }
        if (choix == 1 && monde == null) creer();
        if (monde != null) {
            duree = (System.nanoTime() - debut) / 1_000_000_000L;
            if (bail == null) {
                if (duree > 300) { fin("Chargement trop long"); return; }
                if (mc.level != null && mc.player != null && mc.gui.screen() == null && mc.player.onGround()
                        && ++attente >= 12) {
                    var e = observer();
                    log("Garde " + e);
                    if (e.refus() != null) { fin(e.refus()); return; }
                    if (!mc.player.getInventory().isEmpty() || mc.level.dimension() != Level.OVERWORLD) {
                        fin("Départ non vierge"); return;
                    }
                    LocalBaritoneDriver.configurer();
                    bail = new Bail(e,System.nanoTime());
                    if (!valide()) { fin(motif()); return; }
                    log("Bail accordé, inventaire vide, allowBreak=false allowPlace=false exceptions=[]");
                    bot = new Survie(mc,new LocalBaritoneDriver(this::valide),this::log,bail);
                } else if (tick % 100 == 0) log("Chargement " + mc.gui.screen());
            } else if (!valide()) fin(motif());
            else if (!mc.isPaused()) {
                String e = bot.tick();
                if (e != null) fin(e);
            }
        }
        if (tick % 5 == 0) ui.afficher(monde != null,duree,bot != null ? bot.phase :
                monde != null ? "Création du monde" : "En attente",dim(),erreur);
    }
    private void fin(String raison) {
        if (bail != null) bail.revoquer(raison);
        try { if (bot != null) bot.stop(); }
        finally {
            erreur = raison;
            log("ARRÊT " + raison);
            bot = null; bail = null; monde = null;
            if (Boolean.getBoolean("course.auto")) dateSortie = tick + 40;
        }
    }
    void log(String msg) {
        if (msg.equals(dernier)) return;
        dernier = msg;
        String ligne = Instant.now()+" t="+tick+" "+dim()+" "+msg;
        System.out.println("[CourseLocale] "+ligne);
        try {
            if (journal != null) Files.writeString(journal,ligne+"\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }
}
