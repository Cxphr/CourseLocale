package fr.course;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/** Une réponse peut seulement désigner l'une des options proposées par le client. */
final class Conseil {
    static final int ATTENDRE=-1;
    private static final Pattern REPONSE=Pattern.compile("\\s*\\{\\s*\"choix\"\\s*:\\s*([0-7])\\s*}\\s*");
    private final String exe=System.getProperty("course.codex","");
    private final Consumer<String> log;
    private final Set<String> demandes=new HashSet<>();
    private volatile Process processus;
    private volatile boolean ferme;
    private CompletableFuture<String> resultat;
    private String sujet;
    private List<String> offres;
    private int debut;

    Conseil(Consumer<String> log) { this.log=log; }
    boolean disponible(String cle) {
        return !ferme && !exe.isBlank() && (cle.equals(sujet) ||
                resultat==null && demandes.size()<5 && !demandes.contains(cle));
    }
    static int indice(String texte,List<String> avant,List<String> apres) {
        var m=REPONSE.matcher(texte);
        if (!avant.equals(apres) || !m.matches()) return -1;
        int i=Integer.parseInt(m.group(1));
        return i<avant.size()?i:-1;
    }
    boolean attend(int t) {
        if (resultat==null || resultat.isDone()) return false;
        if (t-debut<540) return true;
        log.accept("Codex délai dépassé, reprise locale");
        fermer();
        return false;
    }
    int choisir(String cle,int t,String objectif,List<String> options) {
        if (!disponible(cle)) return 0;
        if (resultat==null) {
            if (options.size()<2 || options.size()>8) return 0;
            debut=t; sujet=cle; offres=List.copyOf(options); demandes.add(cle);
            StringBuilder prompt=new StringBuilder("Minecraft solo survie. Aucun outil. Choisis un indice. "+objectif);
            for (int i=0;i<options.size();i++) prompt.append("\n").append(i).append(" ").append(options.get(i));
            log.accept("Codex "+cle+" demande "+demandes.size()+"/5 "+options);
            resultat=new CompletableFuture<>();
            var reponse=resultat;
            Thread.ofPlatform().daemon().name("Conseil-Codex").start(()->{
                try { reponse.complete(interroger(prompt.toString())); }
                catch(Exception e) { reponse.complete("erreur "+e.getClass().getSimpleName()); }
            });
            return ATTENDRE;
        }
        if (attend(t)) return ATTENDRE;
        if (ferme) return 0;
        String texte=resultat.join();
        int i=indice(texte,offres,options);
        resultat=null; sujet=null;
        if (i<0) {
            log.accept("Codex "+cle+" réponse refusée ou périmée, choix local"+
                    (texte.startsWith("erreur ") ? " "+texte.substring(0,Math.min(42,texte.length())) : ""));
            if (texte.startsWith("erreur ")) fermer();
            return 0;
        }
        log.accept("Codex "+cle+" choix "+i+" "+options.get(i));
        return i;
    }
    void fermer() {
        ferme=true;
        var p=processus;
        if (p!=null && p.isAlive()) p.destroyForcibly();
        resultat=null; sujet=null;
    }
    private int lancer(Path dir,int secondes,String... args) throws Exception {
        var cmd=new ArrayList<String>(); cmd.add(exe); cmd.addAll(List.of(args));
        var pb=new ProcessBuilder(cmd).directory(dir.toFile()).redirectError(ProcessBuilder.Redirect.DISCARD)
                .redirectOutput(ProcessBuilder.Redirect.DISCARD);
        for (String k:List.of("CODEX_API_KEY","OPENAI_API_KEY","CODEX_ACCESS_TOKEN","OPENAI_BASE_URL","CODEX_THREAD_ID"))
            pb.environment().remove(k);
        if (ferme) return -1;
        var p=pb.start();
        processus=p;
        try {
            p.getOutputStream().close();
            if (ferme || !p.waitFor(secondes,TimeUnit.SECONDS)) return -1;
            return p.exitValue();
        } finally {
            if (p.isAlive()) p.destroyForcibly().waitFor(2,TimeUnit.SECONDS);
            processus=null;
        }
    }
    private String interroger(String prompt) throws Exception {
        Path dir=Files.createTempDirectory("course-choix-");
        Path schema=dir.resolve("schema.json"), reponse=dir.resolve("choix.json");
        try {
            Files.writeString(schema,"""
                    {"type":"object","additionalProperties":false,"properties":{"choix":{"type":"integer","enum":[0,1,2,3,4,5,6,7]}},"required":["choix"]}
                    """);
            int code=lancer(dir,35,"exec","--ignore-user-config","--ephemeral","--skip-git-repo-check",
                    "--no-subagents","--disable","apps","--disable","shell_tool","--sandbox","read-only",
                    "-c","forced_login_method=chatgpt","-c","web_search=disabled","-c","model_reasoning_effort=high",
                    "-m","gpt-6.3-astra","--output-schema",schema.toString(),"-o",reponse.toString(),prompt);
            if (code!=0 || !Files.exists(reponse) || Files.size(reponse)>100) return "erreur CLI "+code;
            return Files.readString(reponse);
        } finally {
            for (var f:List.of(schema,reponse,dir)) Files.deleteIfExists(f);
        }
    }
}
