package fr.course;

/** L'horloge du client peut avancer plus vite que celle du serveur intégré. */
final class Fonte {
    private int precedent, dernier=-1;
    boolean observer(int tick,int lingots) {
        if (dernier<0) dernier=tick;
        if (lingots>precedent) {
            precedent=lingots;
            dernier=tick;
            return true;
        }
        if (tick-dernier>1500) throw new IllegalStateException("Four sans progrès, lingots="+precedent);
        return false;
    }
}
