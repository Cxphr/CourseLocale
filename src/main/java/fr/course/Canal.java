package fr.course;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

final class Canal {
    final AtomicInteger demande = new AtomicInteger();
    private final Process panneau;
    private final PrintWriter sortie;
    Canal() {
        try {
            var java = Path.of(System.getProperty("java.home"),"bin","javaw.exe");
            var chemin = Path.of(Canal.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            panneau = new ProcessBuilder(java.toString(),"-Djava.awt.headless=false","-cp",chemin.toString(),
                    "fr.course.Panneau").redirectError(ProcessBuilder.Redirect.INHERIT).start();
            sortie = new PrintWriter(panneau.getOutputStream(),true,StandardCharsets.UTF_8);
            Thread.ofPlatform().daemon().start(() -> {
                try (var in=panneau.inputReader(StandardCharsets.UTF_8)) {
                    String ligne;
                    while ((ligne=in.readLine())!=null) {
                        if ("STOP".equals(ligne)) demande.set(-1);
                        if ("GO".equals(ligne)) demande.compareAndSet(0,1);
                    }
                } catch (IOException ignored) {} finally { demande.set(-1); }
            });
        } catch (Exception e) { throw new IllegalStateException("Panneau indisponible",e); }
    }
    boolean vivant() { return panneau.isAlive() && !sortie.checkError(); }
    void afficher(boolean actif,long secondes,String phase,String dim,String motif) {
        sortie.println(actif+"\t"+secondes+"\t"+phase+"\t"+dim+"\t"+motif.replace('\n',' '));
    }
    void fermer() { sortie.close(); }
}
