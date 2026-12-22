package fr.course;

/** Un seau rempli ne prouve pas que l'eau qui coulait a disparu du cadre. */
final class Ouverture {
    private int dernier=-1, libres, debut=-1;
    boolean seche(int t,int casesAir) {
        if (debut<0) debut=t;
        if (casesAir!=6) {
            libres=0;
            if (t-debut>=180) throw new IllegalStateException("Ouverture encore obstruée, air="+casesAir+"/6");
        } else {
            libres=dernier==t-1 ? libres+1 : 1;
        }
        dernier=t;
        return libres>=6;
    }
}
