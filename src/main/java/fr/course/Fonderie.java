package fr.course;

import net.minecraft.core.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.*;
import java.util.*;
import java.util.function.*;
import static net.minecraft.world.level.block.Blocks.*;

/** Construction au seau. Aucun accès au serveur ni aux chunks non chargés. */
final class Fonderie {
    record Etape(int x,int y,int eau) {}
    static final List<Etape> FORME=List.of(
        new Etape(1,4,0), new Etape(2,4,3),
        new Etape(1,0,0), new Etape(2,0,3),
        new Etape(0,1,1), new Etape(3,1,2),
        new Etape(0,2,1), new Etape(3,2,2),
        new Etape(0,3,1), new Etape(3,3,2));
    record Site(BlockPos base, Direction avant) {
        BlockPos p(int x,int y,int z) {
            return base.relative(avant.getCounterClockWise(),x).relative(avant,z).above(y);
        }
    }
    private final Terrain ter;
    private final Inventaire sac;
    private final Consumer<String> log;
    private Site site;
    private AccesLave acces;
    private BlockPos lac, blocEnCours;
    private final Set<BlockPos> rebuts=new HashSet<>();
    private final List<BlockPos> mur=new ArrayList<>(), marches=new ArrayList<>();
    private int rang, attente, clic, tentatives, echecs;
    private boolean pret, allumage;
    private int essaisFeu;
    private final Ouverture ouverture=new Ouverture();
    private final Set<BlockPos> postes=new HashSet<>();
    private enum Etat { EAU, LAVE, REPRISE, VERIFIER }
    private Etat etat=Etat.EAU;
    Fonderie(Terrain terrain,Inventaire inv,Consumer<String> log) {
        this.ter=terrain; this.sac=inv; this.log=log;
    }
    private boolean air(BlockPos p) { return ter.charge(p) && sac.mc.level.getBlockState(p).isAir(); }
    private BlockPos p(int x,int y,int z) { return site.p(x,y,z); }
    BlockPos passage() { return p(1,1,0); }
    private boolean saut;
    private int debutSaut, sauts;
    private BlockPos destination;
    void relacherSaut() {
        if (!saut) return;
        sac.mc.options.keyUp.setDown(false);
        sac.mc.options.keyJump.setDown(false);
        saut=false;
    }
    void entrer() {
        if (ter.bloc(ter.pieds())==NETHER_PORTAL) {
            if (saut) log.accept("Joueur dans le portail "+ter.pieds());
            relacherSaut();
            return;
        }
        if (saut) {
            if (ter.t-debutSaut>22 || ter.bloc(destination)!=NETHER_PORTAL) {
                relacherSaut(); return;
            }
            ter.viser(Vec3.atCenterOf(destination));
            sac.mc.options.keyUp.setDown(true);
            sac.mc.options.keyJump.setDown(ter.t-debutSaut<6);
            return;
        }
        if (sauts>=4) throw new IllegalStateException("Entrée impossible après quatre sauts");
        // Le seuil peut être actif avant la fin du ruissellement devant le mur.
        if (ter.t-attente<100 && (ter.bloc(p(1,0,1))==WATER || ter.bloc(p(2,0,1))==WATER)) return;
        // Le mur derrière le portail empêche de viser une case de l'autre côté.
        // Baritone rejoint la marche devant le seuil. Le joueur saute ensuite.
        for (int i=0;i<2;i++) {
            int x=1+(sauts+i)%2;
            var devant=p(x,0,1);
            if (ter.ignore(devant) || danger(devant) || !ter.libre(devant.above(2))) continue;
            if (ter.distance(devant)>0.64 || !sac.mc.player.onGround()) {
                ter.aller(devant,null,()->ter.distance(devant)<0.64 && sac.mc.player.onGround());
                return;
            }
            destination=p(x,1,0);
            if (ter.bloc(destination)!=NETHER_PORTAL || ter.bloc(destination.below())!=OBSIDIAN) continue;
            debutSaut=ter.t; saut=true; sauts++;
            log.accept("Saut vers le portail "+destination);
            return;
        }
        throw new IllegalStateException("Accès au seuil du portail bloqué");
    }
    boolean actif() {
        if (!allumage) return false;
        for (int x=1;x<=2;x++) for (int y=1;y<=3;y++)
            if (ter.bloc(p(x,y,0))!=NETHER_PORTAL) return false;
        return true;
    }
    private boolean danger(BlockPos q) {
        if (!ter.stable(q) || ter.feuillage(q.below())) return true;
        for (Direction d:Direction.Plane.HORIZONTAL)
            if (ter.bloc(q.relative(d))==LAVA || ter.bloc(q.relative(d).below())==LAVA) return true;
        return false;
    }
    private boolean poste(BlockPos centre, int rayon,Predicate<Vec3> test) {
        if (!sac.mc.player.onGround()) return false;
        if (test.test(ter.oeil())) return true;
        return changerPoste(centre,rayon,test);
    }
    private BlockPos posteLibre(BlockPos centre,int rayon,Predicate<Vec3> test) {
        return ter.proche(centre,rayon,4,q->!q.equals(ter.pieds()) && !postes.contains(q)
                && !danger(q) && test.test(Vec3.atBottomCenterOf(q).add(0,1.62,0)),
                q->ter.distance(q)+Math.abs(q.getY()-centre.getY())*0.75);
    }
    private boolean changerPoste(BlockPos centre, int rayon,Predicate<Vec3> test) {
        if (!sac.mc.player.onGround() || sac.mc.player.getDeltaMovement().horizontalDistance()>0.035) return false;
        var but=posteLibre(centre,rayon,test);
        if (but==null || postes.size()>=12) throw new IllegalStateException("Aucun poste pour "+centre+" à l'étape "+rang+" "+etat);
        postes.add(but);
        ter.aller(but,null,()->ter.distance(but)<0.46 && sac.mc.player.onGround());
        return false;
    }
    private boolean sourceAccessible(BlockPos q) {
        if (ter.viserSource(ter.oeil(),q)!=null) return true;
        for (var d:Direction.Plane.HORIZONTAL) for(int i=1;i<=3;i++) {
            var b=q.relative(d,i).above();
            if (!danger(b) && ter.viserSource(Vec3.atBottomCenterOf(b).add(0,1.62,0),q)!=null) return true;
        }
        if (ter.bloc(q)==LAVA) for (var offset:AccesLave.PORTEE) {
            if (offset.getX()==0 || offset.getZ()==0) continue;
            var b=q.offset(offset).above();
            if (!ter.ignore(b) && !danger(b) && ter.viserSource(Vec3.atBottomCenterOf(b).add(0,1.62,0),q)!=null) return true;
        }
        return false;
    }
    private BlockPos sourceChoisie;
    private boolean puiser(Block liquide,BlockPos centre,int rayon) {
        if (!sac.main(Items.BUCKET)) {
            if (sac.n(Items.BUCKET)==0) throw new IllegalStateException("Seau vide absent");
            return true;
        }
        if (sourceChoisie==null || !ter.source(sourceChoisie,liquide) || ter.ignore(sourceChoisie)) {
            sourceChoisie=ter.proche(centre,rayon,liquide==LAVA?2:14,q->ter.source(q,liquide)
                    && !rebuts.contains(q) && ter.libre(q.above()) && sourceAccessible(q),ter::distance);
            if (sourceChoisie==null) return false;
            postes.clear();
            log.accept("Source "+liquide+" choisie "+sourceChoisie);
        }
        var q=sourceChoisie;
        if (ter.viserSource(ter.oeil(),q)==null) {
            if (!sac.mc.player.onGround() || sac.mc.player.getDeltaMovement().horizontalDistance()>0.035) return true;
            var but=postes.size()>=3?null:posteLibre(q,4,v->ter.viserSource(v,q)!=null);
            if (but==null) {
                log.accept("Source masquée depuis les postes essayés "+q+", autre source");
                rebuts.add(q); sourceChoisie=null; postes.clear(); return true;
            }
            postes.add(but);
            ter.aller(but,null,()->ter.distance(but)<0.35 && sac.mc.player.onGround());
            return true;
        }
        if (ter.seau(ter.viserSource(ter.oeil(),q),true)) {
            attente=ter.t+6;
            sourceChoisie=null;
            postes.clear();
        } else { rebuts.add(q); sourceChoisie=null; }
        return true;
    }
    private boolean chantierLibre(Site s) {
        for (int z=-1;z<=4;z++) for(int x=0;x<=3;x++) {
            var b=s.p(x,0,z);
            if (!ter.stable(b) || ter.feuillage(b.below())) return false;
            for (int y=0;y<=(z<=1?5:3);y++) {
                BlockPos q=b.above(y);
                if (!air(q) && !vegetation(q)) return false;
            }
        }
        return true;
    }
    private boolean vegetation(BlockPos p) {
        Block b=ter.bloc(p);
        return b==SHORT_GRASS || b==TALL_GRASS || b==SNOW || b==LEAF_LITTER || b instanceof net.minecraft.world.level.block.LeavesBlock;
    }
    private Site trouverSite(BlockPos point) {
        double score=Double.POSITIVE_INFINITY;
        Site meilleur=null;
        for (BlockPos b:BlockPos.betweenClosed(point.offset(-18,-3,-18),point.offset(18,6,18))) {
            if (!ter.stable(b)) continue;
            for (var d:Direction.Plane.HORIZONTAL) {
                var c=b.relative(d,2).relative(d.getCounterClockWise());
                double r=c.distSqr(point)+ter.distance(c)*0.7;
                if (r>=score || c.distSqr(point)<20 || !ter.stable(c)) continue;
                Site candidat=new Site(b.immutable(),d);
                if (chantierLibre(candidat) && (acces==null || !acces.emprise(candidat) && ter.surface(c))) {
                    meilleur=candidat; score=r;
                }
            }
        }
        return meilleur;
    }
    // Pour une grotte, démontrer une liaison sèche dans les chunks du client
    // avant d'y envoyer Baritone. Aucune casse pour tenter d'atteindre la lave.
    private boolean riveReliee(Site s) {
        var depart=s.p(2,0,3);
        if (danger(depart)) return false;
        var file=new ArrayDeque<BlockPos>();
        var visites=new HashSet<BlockPos>();
        file.add(depart); visites.add(depart);
        var ici=ter.pieds();
        while (!file.isEmpty() && visites.size()<12000) {
            var p=file.removeFirst();
            if (p.equals(ici)) return true;
            for (var d:Direction.Plane.HORIZONTAL) for (int h=-1;h<=1;h++) {
                var q=p.relative(d).above(h);
                if (q.distSqr(depart)>14400 || !visites.add(q) || danger(q)) continue;
                if (h==1 && !ter.libre(p.above(2)) || h==-1 && !ter.libre(q.above(2))) {
                    visites.remove(q);
                    continue;
                }
                file.addLast(q);
            }
        }
        return false;
    }
    private boolean chercher() {
        // La même poche doit fournir les dix sources, sans transformer de lave courante.
        var q=Prospection.sources(sac.mc.level,ter.pieds(),LAVA,92,Math.max(24,ter.pieds().getY()-45),ter.pieds().getY()+28)
                .stream().filter(b->!rebuts.contains(b)).findFirst().orElse(null);
        if (q==null) return false;
        int nombre=0, ciel=0;
        for (var b:BlockPos.betweenClosed(q.offset(-10,-1,-10),q.offset(10,1,10))) {
            if (ter.source(b,LAVA) && ter.libre(b.above())) {
                nombre++; rebuts.add(b.immutable());
                if (sac.mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,b)<=b.getY()+1) ciel++;
            }
        }
        log.accept("Bassin "+q+" sources découvertes="+nombre+" à ciel ouvert="+ciel);
        if (nombre<10) return true;
        acces=null;
        site=trouverSite(q);
        if (ciel<2 && (site==null || Math.abs(site.base().getY()-q.getY()-1)>1 || !riveReliee(site))) {
            acces=AccesLave.planifier(ter,sac,q);
            if (acces==null) {
                log.accept("Aucun accès sec confirmé au bassin couvert");
                site=null; return true;
            }
            site=trouverSite(acces.entree());
            if (site!=null) log.accept("Escalier planifié depuis "+acces.entree()+" vers "+q);
        }
        if (site==null) { acces=null; log.accept("Rive trop irrégulière"); return true; }
        lac=q;
        if (acces==null) rebuts.clear();
        postes.clear(); sourceChoisie=null;
        log.accept("Site de coulée "+site);
        for (int y=0;y<=4;y++) for(int x:new int[]{3,0,2,1}) mur.add(p(x,y,-1));
        for (int z=3;z>=1;z--) for (int y=0;y<4-z;y++) marches.add(p(1,y,z));
        return true;
    }
    private boolean support(BlockPos q) {
        Block b=ter.bloc(q);
        return b==COBBLESTONE || b==DIRT || b==GRANITE || b==DIORITE || b==ANDESITE || b==COBBLED_DEEPSLATE;
    }
    private void demolir(BlockPos q) {
        if (ter.vue(q)==null) {
            poste(q,4,v->ter.vue(v,q)!=null && !BlockPos.containing(v.add(0,-1.62,0)).below().equals(q));
            return;
        }
        if (q.equals(ter.pieds().below())) throw new IllegalStateException("Appui occupé "+q);
        if (support(q) && ter.bloc(q)!=DIRT && sac.n(Items.STONE_PICKAXE)>0 && !sac.main(Items.STONE_PICKAXE)) return;
        blocEnCours=q; ter.casser(q);
    }
    private BlockHitResult dessus(Vec3 v,BlockPos q) {
        for (double x:new double[]{0,0.41,-0.41}) for(double z:new double[]{0,0.41,-0.41}) {
            Vec3 fin=Vec3.atBottomCenterOf(q).add(x,-0.006,z);
            if (v.distanceTo(fin)>4.38) continue;
            var hit=ter.rayon(v,fin);
            if (hit.getType()==HitResult.Type.BLOCK && hit.getDirection()==Direction.UP
                    && hit.getBlockPos().equals(q.below())) return hit;
        }
        return null;
    }
    private void construire(BlockPos q) {
        if (ter.bloc(q)!=AIR && !air(q)) throw new IllegalStateException("Obstacle au gabarit "+q);
        if (!sac.mc.player.onGround() || sac.mc.player.getDeltaMovement().horizontalDistance()>0.045) return;
        var r=sac.mc.player.getBoundingBox().intersects(new AABB(q)) ? null : dessus(ter.oeil(),q);
        if (r==null) r=ter.appui(q);
        if (r==null) {
            changerPoste(q,4,v->{
                var pieds=BlockPos.containing(v.add(0,-1.62,0));
                if (pieds.equals(q) || pieds.above().equals(q)) return false;
                if (mur.contains(pieds.below())) return false;
                return dessus(v,q)!=null;
            });
            return;
        }
        Item mat=null;
        for (Item item:List.of(Items.COBBLESTONE,Items.DIRT,Items.GRANITE,Items.DIORITE,Items.ANDESITE,Items.COBBLED_DEEPSLATE))
            if(sac.n(item)>0) { mat=item; break; }
        if(mat==null) throw new IllegalStateException("Manque de blocs pour le gabarit");
        if(!sac.main(mat)) return;
        ter.utiliser(r); attente=ter.t+5; postes.clear();
    }
    private boolean redescente;
    private void gabarit() {
        if (blocEnCours!=null) {
            if (!air(blocEnCours) && ter.vue(blocEnCours)!=null) { ter.casser(blocEnCours); return; }
            blocEnCours=null; ter.relacher(); attente=ter.t+4; postes.clear(); return;
        }
        if (!redescente) {
            for (int z=-1;z<=3;z++) for (int x=0;x<=3;x++) for(int y=0;y<5;y++) {
                var q=p(x,y,z);
                if (vegetation(q)) { demolir(q); return; }
            }
            for (var b:mur.subList(0,8)) if (!support(b)) { construire(b); return; }
            for (var b:marches) if (!support(b)) { construire(b); return; }
            for (var b:mur) if (!support(b)) { construire(b); return; }
            redescente=true; postes.clear();
            log.accept("Mur confirmé, retrait des marches");
        }
        if (ter.pieds().getY()!=site.base().getY() || ter.distance(p(2,0,3))>1.6) {
            var bas=p(2,0,3);
            if (ter.ignore(bas)) throw new IllegalStateException("Descente du gabarit impossible");
            ter.aller(bas,null,()->ter.pieds().equals(bas) && sac.mc.player.onGround()); return;
        }
        for (int i=marches.size()-1;i>=0;i--) {
            var q=marches.get(i);
            if (support(q) && ter.vue(q)!=null) { demolir(q); return; }
        }
        if (marches.stream().anyMatch(this::support)) throw new IllegalStateException("Marche résiduelle");
        pret=true; log.accept("Gabarit 4 x 5 prêt");
    }
    private BlockHitResult face(Vec3 oeil,BlockPos cible) {
        var fond=cible.relative(site.avant().getOpposite());
        if (!support(fond)) return null;
        for (double h:new double[]{0.50,0.87,0.13,0.96,0.04}) {
            for(double dx:new double[]{0,0.32,-0.32}) {
                Vec3 fin=Vec3.atBottomCenterOf(fond).add(0,h,0).relative(site.avant(),0.49)
                        .relative(site.avant().getCounterClockWise(),dx);
                if (oeil.distanceTo(fin)>4.39) continue;
                var hit=ter.rayon(oeil,fin);
                if (hit.getType()==HitResult.Type.BLOCK && hit.getBlockPos().equals(fond)
                        && hit.getDirection()==site.avant()) return hit;
            }
        }
        return null;
    }
    private boolean bonAngle(Vec3 v,BlockPos eau,BlockPos lave) {
        // La nouvelle obsidienne ne doit masquer ni le centre de la source ni
        // le trajet du seau vide. On vérifie le volume avant la première coulée.
        var centre=Vec3.atCenterOf(eau);
        if (v.distanceTo(centre)>4.36 || new AABB(lave).inflate(0.09).clip(v,centre).isPresent()) return false;
        var eauVue=ter.rayon(v,centre);
        if (eauVue.getType()==HitResult.Type.BLOCK && !eauVue.getBlockPos().equals(eau)) return false;
        return v.y>site.base().getY()+1.1 && v.y<site.base().getY()+2
                && v.subtract(Vec3.atCenterOf(lave)).dot(Vec3.ZERO.relative(site.avant(),1))>1.25
                && face(v,eau)!=null && face(v,lave)!=null;
    }
    private void couler() {
        Etape e=FORME.get(rang);
        var eau=p(e.eau,e.y,0);
        var lave=p(e.x,e.y,0);
        if (etat==Etat.EAU) {
            if (sac.n(Items.WATER_BUCKET)==0) throw new IllegalStateException("Eau perdue");
            if (sac.n(Items.LAVA_BUCKET)==0) {
                if (!puiser(LAVA,lac,12)) throw new IllegalStateException("Sources de lave accessibles épuisées après "+rang);
                return;
            }
            if (!poste(lave,5,v->bonAngle(v,eau,lave))) return;
            if (!sac.main(Items.WATER_BUCKET) || sac.mc.player.getDeltaMovement().horizontalDistance()>0.025) return;
            if (!air(eau) || !air(lave)) {
                if (++tentatives>80) throw new IllegalStateException("Zone de coulée encombrée "+lave);
                return;
            }
            if (ter.seau(face(ter.oeil(),eau),false)) { clic=ter.t; etat=Etat.LAVE; }
        } else if (etat==Etat.LAVE) {
            if (!ter.source(eau,WATER)) {
                if (ter.t-clic>12) throw new IllegalStateException("Eau non confirmée "+eau);
                return;
            }
            if (ter.t-clic>12) throw new IllegalStateException("Visée de la lave expirée");
            if (!sac.main(Items.LAVA_BUCKET)) return;
            if (air(lave) && bonAngle(ter.oeil(),eau,lave)) ter.seau(face(ter.oeil(),lave),false);
            etat=Etat.REPRISE; clic=ter.t;
        } else if (etat==Etat.REPRISE) {
            if (ter.t-clic>160) throw new IllegalStateException("Impossible de reprendre l'eau "+eau);
            if (!sac.main(Items.BUCKET)) return;
            if (ter.viserSource(ter.oeil(),eau)==null) {
                if (ter.source(eau,WATER)) poste(eau,4,v->ter.viserSource(v,eau)!=null);
                return;
            }
            if (ter.seau(ter.viserSource(ter.oeil(),eau),true)) {
                etat=Etat.VERIFIER; attente=ter.t+10;
            }
        } else {
            if (sac.n(Items.WATER_BUCKET)<1) throw new IllegalStateException("Seau d'eau non récupéré");
            if (ter.bloc(lave)==OBSIDIAN) {
                if (sac.n(Items.LAVA_BUCKET)>0) throw new IllegalStateException("Lave non consommée");
                log.accept("Obsidienne coulée "+(++rang)+"/10 "+lave);
                tentatives=0; echecs=0;
            } else if (++echecs>3) throw new IllegalStateException("Échec de solidification "+lave);
            postes.clear(); etat=Etat.EAU;
        }
    }
    private BlockHitResult seuil(Vec3 v) {
        var s=passage().below();
        var r=ter.rayon(v,Vec3.atBottomCenterOf(passage()).add(0,-0.03,0));
        return r.getType()==HitResult.Type.BLOCK && r.getBlockPos().equals(s) && r.getDirection()==Direction.UP
                && v.distanceTo(r.getLocation())<4.2 ? r:null;
    }
    boolean tick() {
        if (ter.t<attente) return true;
        if (site==null) {
            if (sac.n(Items.WATER_BUCKET)<1) {
                if (puiser(WATER,ter.pieds(),38)) return true;
                sourceChoisie=Prospection.sources(sac.mc.level,ter.pieds(),WATER,88,
                        ter.pieds().getY()-32,ter.pieds().getY()+18).stream()
                        .filter(q->!rebuts.contains(q) && !ter.ignore(q) && sourceAccessible(q)).findFirst().orElse(null);
                postes.clear();
                return sourceChoisie!=null;
            }
            return chercher();
        }
        if (acces!=null) {
            if (!acces.tick()) {
                ter.relacher();
                log.accept("Escalier inaccessible, bassin écarté "+lac);
                acces=null; site=null; lac=null; marches.clear(); mur.clear();
            } else if (acces.pret()) {
                acces=null; rebuts.clear();
            }
            return true;
        }
        if (!pret) { gabarit(); return true; }
        if (rang<10) { couler(); return true; }
        if (essaisFeu>=3) throw new IllegalStateException("Allumage non confirmé après trois essais");
        int vides=0;
        for (int x=1;x<=2;x++) for (int y=1;y<=3;y++)
            if (air(p(x,y,0)) && ter.sec(p(x,y,0))) vides++;
        if (!ouverture.seche(ter.t,vides)) {
            if (vides<6) log.accept("Drainage du cadre, cases libres "+vides+"/6");
            return true;
        }
        for (var q:FORME) if (ter.bloc(p(q.x,q.y,0))!=OBSIDIAN) throw new IllegalStateException("Cadre incomplet");
        if (!poste(passage(),4,v->seuil(v)!=null) || !sac.main(Items.FLINT_AND_STEEL)) return true;
        ter.utiliser(seuil(ter.oeil())); allumage=true; essaisFeu++; attente=ter.t+60;
        log.accept("Allumage demandé "+essaisFeu+"/3, attente du portail");
        return true;
    }
}
