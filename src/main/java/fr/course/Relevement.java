package fr.course;

import java.util.Optional;

/** Demi-droite horizontale déduite du déplacement mesuré d'un œil de l'End. */
record Relevement(double x,double z,double dx,double dz) {
    record Piste(double x,double z) {}
    Relevement {
        double longueur=Math.hypot(dx,dz);
        if (!(longueur>=1.0) || !Double.isFinite(longueur)) throw new IllegalArgumentException("Vol trop court");
        dx/=longueur; dz/=longueur;
    }
    Optional<Piste> croiser(Relevement autre) {
        double det=dx*autre.dz-dz*autre.dx;
        double bx=autre.x-x, bz=autre.z-z;
        if (Math.hypot(bx,bz)<48 || Math.abs(det)<0.015) return Optional.empty();
        double t=(bx*autre.dz-bz*autre.dx)/det;
        double u=(bx*dz-bz*dx)/det;
        if (!(t>0 && u>0 && t<8000 && u<8000)) return Optional.empty();
        return Optional.of(new Piste(x+t*dx,z+t*dz));
    }
}
