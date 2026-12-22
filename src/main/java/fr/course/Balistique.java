package fr.course;

/** Intégration par tick de la traînée et de la gravité des projectiles. */
final class Balistique {
    record Visee(double temps,double hausse) {}
    static Visee viser(double horizontal,double vertical,double vitesse,double gravite) {
        return viser(horizontal,vertical,vitesse,gravite,false);
    }
    static Visee viser(double horizontal,double vertical,double vitesse,double gravite,boolean haut) {
        double portee=0, chute=0, pas=1, descente=0, precedent=Double.NEGATIVE_INFINITY;
        for (int t=1;t<=125;t++) {
            portee+=pas; chute+=descente;
            double marge=vitesse*portee-Math.hypot(horizontal,vertical+chute);
            if (haut ? precedent>=0 && marge<0 : marge>=0) {
                double avant=t==1?0:marge/(marge-precedent);
                return new Visee(t-avant,chute-avant*descente);
            }
            precedent=marge; pas*=0.99; descente=descente*0.99+gravite;
        }
        return null;
    }
}
