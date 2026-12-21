package fr.course;

import baritone.api.pathing.goals.Goal;
import java.nio.file.Path;
import java.util.UUID;

public final class Verification {
    static int total;
    static void test(String nom,boolean ok) {
        if (!ok) throw new AssertionError(nom);
        System.out.println("OK "+nom);
        total++;
    }
    static final Object serveur=new Object(), niveau=new Object();
    static final UUID joueur=UUID.randomUUID();
    static Bail.Etat etat(boolean labo,boolean lan,boolean vivant,String nom,Object monde,String dim) {
        return new Bail.Etat(labo,true,lan,vivant,true,serveur,Path.of(nom),monde,joueur,dim);
    }
    static final Bail.Etat e=etat(true,false,true,"A",niveau,"surface");
    static class Faux implements LocalBaritoneDriver.Moteur {
        int annulations,relaches,plans;
        boolean erreur;
        public void lancer(Goal g) { plans++; if (erreur) throw new IllegalStateException("simulation"); }
        public void annuler() { annulations++; }
        public void relacher() { relaches++; }
    }
    static final Goal but=new Goal(){
        public boolean isInGoal(int x,int y,int z) { return false; }
        public double heuristic(int x,int y,int z) { return 1; }
    };
    public static void main(String[] args) {
        var cadre=new Cadre(2,3);
        test("cadre minimal, dix blocs sans les coins",new java.util.HashSet<>(cadre.bord()).size()==10);
        test("six cases à activer",cadre.centre().size()==6 && java.util.Collections.disjoint(cadre.bord(),cadre.centre()));
        test("grand cadre",new Cadre(4,5).bord().size()==18);
        Exploration carte=new Exploration();
        double x=-4,z=8;
        for(int i=0;i<10;i++) {
            carte.observer(x,z);
            double nx=x+24*Math.cos(carte.angle()), nz=z+24*Math.sin(carte.angle());
            if(carte.distance(nx,nz)<12) throw new AssertionError("boucle de destination");
            carte.atteint();
            x=nx; z=nz;
        }
        test("désert sans arbre, cap conservé sur dix trajets",x>=236 && z==8);
        test("exclusion de la zone de départ",carte.distance(0,8)<12);
        double angle=carte.angle();
        carte.obstacle();
        test("obstacle, nouveau cap",angle!=carte.angle());
        try {
            for (int i=0;i<7;i++) carte.obstacle();
            throw new AssertionError("relances infinies");
        } catch(IllegalStateException ex) { test("exploration bornée",true); }
        test("profil incorrect",etat(false,false,true,"A",niveau,"surface").refus()!=null);
        test("solo absent",new Bail.Etat(true,false,false,true,true,null,null,null,null,"").refus()!=null);
        test("profil labo solo",new Bail(e,0).verifier(e,1)==null);
        var b=new Bail(e,0);
        test("ouverture LAN",b.verifier(etat(true,true,true,"A",niveau,"surface"),1)!=null);
        test("révocation irréversible",b.verifier(e,2)!=null);
        test("mort",new Bail(e,0).verifier(etat(true,false,false,"A",niveau,"surface"),1)!=null);
        test("autre sauvegarde",new Bail(e,0).verifier(etat(true,false,true,"B",niveau,"surface"),1)!=null);
        test("monde remplacé",new Bail(e,0).verifier(etat(true,false,true,"A",new Object(),"surface"),1)!=null);
        test("expiration",new Bail(e,0).verifier(e,15_000_000_000L)!=null);
        var nether=etat(true,false,true,"A",new Object(),"nether");
        test("transition imprévue",new Bail(e,0).verifier(nether,1)!=null);
        b=new Bail(e,0); b.attendre("nether");
        test("transition annoncée",b.verifier(nether,1)==null);
        test("retour non annoncé",b.verifier(e,2)!=null);
        Faux f=new Faux();
        boolean[] autorise={true},arrive={false};
        var d=new LocalBaritoneDriver(()->autorise[0],f);
        test("objectif unique",d.start(but,()->arrive[0],0,200) && !d.start(but,()->true,1,1) && f.plans==1);
        d.stop(); d.stop();
        test("annulation en trajet",f.annulations==1 && f.relaches==1 && d.tick(2)==LocalBaritoneDriver.Result.IDLE);
        d.start(but,()->false,0,200);
        for(int i=0;i<=84;i++) { d.progression(i,6+i%2); if(d.tick(i)!=LocalBaritoneDriver.Result.RUNNING) throw new AssertionError(); }
        test("détour bloqué avec oscillation",d.tick(85)==LocalBaritoneDriver.Result.BLOCKED);
        d.start(but,()->false,0,20);
        test("budget",d.tick(20)==LocalBaritoneDriver.Result.TIMED_OUT);
        d.start(but,()->arrive[0],0,20);
        test("aucune arrivée présumée",d.tick(1)==LocalBaritoneDriver.Result.RUNNING);
        arrive[0]=true;
        test("portée observée",d.tick(2)==LocalBaritoneDriver.Result.ARRIVED);
        d.start(but,()->true,0,20); autorise[0]=false;
        test("révocation prioritaire",d.tick(2)==LocalBaritoneDriver.Result.REVOKED);
        autorise[0]=true; f.erreur=true;
        try { d.start(but,()->true,0,20); throw new AssertionError(); }
        catch(IllegalStateException ex) { test("nettoyage si exception",f.plans==f.relaches && f.plans==f.annulations); }
        System.out.println(total+" vérifications unitaires réussies (moteur simulé)");
    }
}
