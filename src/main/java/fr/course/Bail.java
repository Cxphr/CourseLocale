package fr.course;

import java.nio.file.Path;
import java.util.Objects;
import java.util.UUID;

final class Bail {
    record Etat(boolean labo, boolean local, boolean lan, boolean vivant, boolean survie,
                Object serveur, Path monde, Object niveau, UUID joueur, String dimension) {
        String refus() {
            if (!labo) return "Mauvais profil";
            if (!local || serveur == null || monde == null || niveau == null || joueur == null)
                return "Session solo absente";
            if (lan) return "Ouverture au LAN";
            if (!vivant) return "Mort";
            if (!survie) return "Règles de survie modifiées";
            return null;
        }
    }
    private Etat origine;
    private String attendu, fin;
    private long limite;
    private static final long DUREE = 15_000_000_000L;

    Bail(Etat e, long maintenant) {
        origine = e;
        fin = e.refus();
        limite = maintenant + DUREE;
    }
    void attendre(String dimension) { attendu = Objects.requireNonNull(dimension); }
    String revoquer(String motif) { if (fin == null) fin = motif; return fin; }
    String verifier(Etat e, long maintenant) {
        if (fin != null) return fin;
        if (maintenant - limite >= 0) return revoquer("Bail expiré");
        if (e.refus() != null) return revoquer(e.refus());
        if (origine.serveur != e.serveur || !origine.monde.equals(e.monde)
                || !origine.joueur.equals(e.joueur)) return revoquer("Session ou sauvegarde différente");
        if (origine.niveau != e.niveau || !origine.dimension.equals(e.dimension)) {
            if (!e.dimension.equals(attendu) || origine.dimension.equals(e.dimension))
                return revoquer("Monde ou dimension inattendu");
            origine = e;
            attendu = null;
        }
        limite = maintenant + DUREE;
        return null;
    }
}
