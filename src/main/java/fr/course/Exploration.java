package fr.course;

import java.util.ArrayList;
import java.util.List;

// Un cap persiste entre deux trajets. Mémoriser les positions atteintes,
// pas seulement les objectifs sélectionnés par le planificateur.
final class Exploration {
    private record Point(double x,double z) {}
    private final List<Point> vus = new ArrayList<>();
    private int direction, echecs;
    double angle() { return direction * Math.PI/4; }
    void observer(double x,double z) {
        if (distance(x,z) >= 6) vus.add(new Point(x,z));
    }
    double distance(double x,double z) {
        double min=Double.POSITIVE_INFINITY;
        for (Point p:vus) min=Math.min(min,Math.hypot(x-p.x,z-p.z));
        return min;
    }
    void obstacle() {
        direction=(direction+((echecs%2==0)?2:3))%8;
        if (++echecs>=8) throw new IllegalStateException("Exploration bloquée, huit directions épuisées");
    }
    void atteint() { echecs=0; }
}
