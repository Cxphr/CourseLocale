package fr.course;

import java.util.*;

// Coordonnées locales du rectangle. Les quatre coins sont facultatifs dans Minecraft.
record Cadre(int largeur,int hauteur) {
    record Case(int x,int y) {}
    List<Case> bord() {
        List<Case> r=new ArrayList<>();
        for (int x=1;x<=largeur;x++) { r.add(new Case(x,0)); r.add(new Case(x,hauteur+1)); }
        for (int y=1;y<=hauteur;y++) { r.add(new Case(0,y)); r.add(new Case(largeur+1,y)); }
        return r;
    }
    List<Case> centre() {
        List<Case> r=new ArrayList<>();
        for (int x=1;x<=largeur;x++) for (int y=1;y<=hauteur;y++) r.add(new Case(x,y));
        return r;
    }
}
