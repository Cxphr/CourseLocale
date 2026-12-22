package fr.course;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.item.Item;
import net.minecraft.world.entity.boss.enderdragon.*;
import net.minecraft.world.phys.Vec3;
import static net.minecraft.world.item.Items.*;
import static net.minecraft.world.level.block.Blocks.END_STONE;

/** Tentative dans l'End. Une barre de boss absente ne suffit jamais. */
final class CombatEnd {
    private final Terrain ter;
    private final Inventaire inv;
    private final Expedition combat;
    private final net.minecraft.client.Minecraft mc;
    private final Map<Integer,Integer> tirs=new HashMap<>();
    private UUID vivant;
    private int bander, attendre, avance, pose, travail;
    private BlockPos roche;
    private int parcours, perdu, depart;
    private boolean dehors;
    private BlockPos bord, prochain;
    private Direction sens;
    private boolean accroupi;
    private Entity cible;
    private boolean cloche;
    private final Map<Integer,Integer> enVol=new HashMap<>();
    private int prochainRepas, repas, teleporte, prochainDeplacement, examen, eviterCentre;
    private float vie=-1;
    private Vec3 dernierePosition, vitesse=Vec3.ZERO, lancer;
    private final Set<Integer> cristaux=new HashSet<>();
    private final Map<Integer,Integer> interdits=new HashMap<>();
    CombatEnd(Terrain ter,Inventaire inv,Expedition combat) {
        this.ter=ter; this.inv=inv; this.combat=combat; this.mc=inv.mc;
    }
    void stop() {
        if (repas!=0) {
            mc.options.keyUse.setDown(false);
            if (mc.gameMode!=null && mc.player!=null && mc.player.isUsingItem()) mc.gameMode.releaseUsingItem(mc.player);
            repas=0;
        }
        if (accroupi) {
            mc.options.keyDown.setDown(false);
            mc.options.keyShift.setDown(false);
            accroupi=false;
        }
        if (cible!=null) {
            mc.options.keyUse.setDown(false);
            if (mc.player!=null && mc.gameMode!=null && mc.player.isUsingItem()) mc.gameMode.releaseUsingItem(mc.player);
            cible=null;
        }
        bord=null;
    }
    boolean mortObservee() {
        for (var e:mc.level.entitiesForRendering()) if (e instanceof EnderDragon dragon) {
            if (dragon.getHealth()>0 && dragon.isAlive() && vivant==null) {
                vivant=dragon.getUUID();
                ter.log.accept("Dragon vivant "+vivant+" vie="+dragon.getHealth());
            }
            if (!dragon.getUUID().equals(vivant)) continue;
            if (vie!=dragon.getHealth()) {
                vie=dragon.getHealth();
                ter.log.accept("Vie du dragon "+vie+" phase="+dragon.getPhaseManager().getCurrentPhase().getPhase());
            }
            if (dernierePosition!=null) {
                var pas=dragon.position().subtract(dernierePosition);
                if (pas.length()<3) vitesse=vitesse.scale(0.5).add(pas.scale(0.5));
            }
            dernierePosition=dragon.position();
            if (dragon.getHealth()<=0 && dragon.dragonDeathTime>=170) {
                ter.log.accept("Animation de mort du dragon "+vivant+" vie="+dragon.getHealth()+" durée="+dragon.dragonDeathTime);
                return true;
            }
        }
        return false;
    }
    boolean surveiller() {
        if (vivant!=null && vie==0) {
            stop(); ter.annuler();
            if (dernierePosition!=null) ter.viser(dernierePosition);
            return true;
        }
        var proches=new HashSet<Integer>();
        Enderman agresseur=null;
        Vec3 souffle=null;
        for (var e:mc.level.entitiesForRendering()) {
            if (e instanceof EndCrystal && e.isAlive()) proches.add(e.getId());
            if (e instanceof AreaEffectCloud && e.distanceTo(mc.player)<7) souffle=e.position();
            if (e instanceof Enderman m && m.isCreepy() && m.isAlive() && mc.player.isWithinEntityInteractionRange(m,0))
                agresseur=m;
        }
        if (!cristaux.equals(proches)) {
            cristaux.clear(); cristaux.addAll(proches);
            ter.log.accept("Cristaux chargés "+cristaux.size()+" "+cristaux);
        }
        if (repas!=0) {
            if (ter.t-repas>40 || (ter.t-repas>3 && !mc.player.isUsingItem())) {
                mc.options.keyUse.setDown(false); repas=0;
                prochainRepas=ter.t+65;
                ter.log.accept("Après repas vie="+mc.player.getHealth()+" absorption="+mc.player.getAbsorptionAmount());
            }
            return true;
        }
        if (bord!=null || !mc.player.onGround()) return false;
        if (souffle!=null && ter.t>=prochainDeplacement) {
            var endroit=mc.player.position().add(mc.player.position().subtract(souffle).normalize().scale(10));
            var q=ter.proche(BlockPos.containing(endroit),5,6,p->ter.stable(p) && ter.bloc(p.below())==END_STONE
                    && ter.distance(p)>6,ter::distance);
            if (q!=null) {
                stop(); ter.annuler(); prochainDeplacement=ter.t+50; eviterCentre=ter.t+175;
                ter.aller(q,null,()->ter.distance(q)<1.3); return true;
            }
        }
        if (agresseur!=null && mc.player.getAttackStrengthScale(0f)>0.95f) {
            stop(); ter.annuler(); combat.frapper(agresseur); return true;
        }
        if (ter.t>=prochainRepas) {
            Item nourriture=null;
            if (inv.n(GOLDEN_APPLE)>0 && (mc.player.getHealth()<16 || dehors && mc.player.getAbsorptionAmount()==0))
                nourriture=GOLDEN_APPLE;
            else if (mc.player.getFoodData().getFoodLevel()<=16)
                for (Item i:List.of(COOKED_BEEF,BREAD,BEEF,COOKED_PORKCHOP,PORKCHOP)) if(inv.n(i)>0){nourriture=i;break;}
            if (nourriture!=null) {
                stop(); ter.annuler();
                if (!inv.main(nourriture)) return true;
                mc.options.keyUse.setDown(true); repas=ter.t;
                mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);
                return true;
            }
        }
        return false;
    }
    private void pont() {
        if (ter.t-avance>120 || !mc.player.onGround()) throw new IllegalStateException("Appui du pont incertain");
        if (ter.stable(prochain)) {
            ter.log.accept("Appui confirmé "+prochain.below());
            stop(); attendre=ter.t+4; return;
        }
        if (pose!=0 && ter.t-pose>12) throw new IllegalStateException("Pose du pont non confirmée");
        if (pose!=0) return;
        var origine=Vec3.atBottomCenterOf(bord);
        double decalage=mc.player.position().subtract(origine).dot(Vec3.ZERO.relative(sens,1));
        // En marche arrière le décalage latéral doit diminuer. Regarder
        // vers le centre du bloc derrière amplifiait ce décalage à chaque pas.
        Vec3 position=mc.player.position();
        Vec3 axe=origine.relative(sens,decalage);
        ter.viser(position.relative(sens,-2).add(position.subtract(axe)));
        mc.options.keyShift.setDown(true); accroupi=true;
        mc.options.keyDown.setDown(ter.t-avance>5 && mc.player.isShiftKeyDown() && decalage<0.64);
        if (decalage<0.60 || mc.player.getDeltaMovement().horizontalDistance()>0.02) return;
        var appui=ter.appui(prochain.below());
        if (appui==null || !appui.getBlockPos().equals(bord.below())) return;
        for (var bloc:List.of(COBBLESTONE,DIRT,COBBLED_DEEPSLATE)) {
            if (inv.n(bloc)==0) continue;
            if (!inv.main(bloc)) return;
            ter.utiliser(appui); pose=ter.t; return;
        }
        throw new IllegalStateException("Blocs épuisés sur le pont");
    }
    private boolean zonePerle(BlockPos p) {
        if (p.getY()<58 || !ter.surface(p) || ter.bloc(p.below())!=END_STONE) return false;
        for (int x=-3;x<=4;x++) for (int z=-2;z<=2;z++) {
            var q=p.offset(x,0,z);
            if (ter.bloc(q.below(3))!=END_STONE || !ter.libre(q.above(2))) return false;
        }
        var origine=ter.oeil().add(0,-0.1,0);
        var delta=Vec3.atBottomCenterOf(p).subtract(origine);
        var vol=Balistique.viser(delta.horizontalDistance(),delta.y+2,1.5,0.03);
        if (vol==null) return false;
        var direction=delta.add(0,vol.hausse()+2,0).normalize().scale(1.5);
        for (int t=0;t<vol.temps()-1;t++) {
            var suivant=origine.add(direction);
            if (ter.rayon(origine,suivant).getType()==net.minecraft.world.phys.HitResult.Type.BLOCK) return false;
            origine=suivant; direction=direction.scale(0.99).add(0,-0.03,0);
        }
        return true;
    }
    private void traverser() {
        var p=ter.pieds();
        if (lancer!=null && ter.t-teleporte<75 && mc.player.position().distanceTo(lancer)<8) return;
        if (lancer!=null) { ter.log.accept("Position après perle "+p); lancer=null; }
        if (inv.n(ENDER_PEARL)>0 && (teleporte==0 || ter.t-teleporte>120)
                && Math.hypot(p.getX(),p.getZ())>70 && ter.surface(p) && ter.libre(p.above(2))) {
            var but=ter.proche(new BlockPos(57,62,0),16,12,q->ter.bloc(q.below())==END_STONE
                    && ter.distance(q)>18 && ter.distance(q)<54 && zonePerle(q),
                    q->Math.abs(ter.distance(q)-41)+Math.abs(q.getZ()));
            if (but!=null) {
                var delta=Vec3.atBottomCenterOf(but).subtract(ter.oeil());
                var v=Balistique.viser(delta.horizontalDistance(),delta.y+2.1,1.5,0.03);
                if (v!=null) {
                    if (!inv.main(ENDER_PEARL)) return;
                    ter.viser(Vec3.atBottomCenterOf(but).add(0,v.hausse()+2.1,0));
                    teleporte=ter.t; lancer=mc.player.position();
                    ter.log.accept("Lancer de perle vers "+but);
                    mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);
                    return;
                }
            }
        }
        if (!ter.stable(p)) throw new IllegalStateException("Sol de départ incertain "+mc.player.position()+" bloc="+ter.bloc(p.below()));
        sens=Math.abs(p.getX())>Math.abs(p.getZ()) ? (p.getX()>0?Direction.WEST:Direction.EAST)
                : (p.getZ()>0?Direction.NORTH:Direction.SOUTH);
        var q=p.relative(sens);
        if (!ter.charge(q) || ter.ignore(q)) throw new IllegalStateException("Île inaccessible");
        if (ter.stable(q) || ter.stable(q.above()) && ter.libre(p.above(2)) || ter.stable(q.below()) && ter.libre(q.above())) {
            var but=ter.stable(q)?q:ter.stable(q.above())?q.above():q.below();
            ter.aller(but,null,()->ter.pieds().equals(but) && mc.player.onGround()); return;
        }
        if (ter.bloc(q)==END_STONE || ter.bloc(q.above())==END_STONE) {
            if (inv.n(STONE_PICKAXE)==0) throw new IllegalStateException("Pioche absente dans l'End");
            if (!inv.main(STONE_PICKAXE)) return;
            boolean monte=ter.bloc(q)==END_STONE;
            // Conserver le bloc du bas, libérer la tête pendant le saut.
            for (var b:monte?List.of(p.above(2),q.above(),q.above(2)):List.of(q.above(),q)) {
                if (ter.libre(b)) continue;
                if (ter.bloc(b)!=END_STONE || ter.ignore(b) || ter.vue(b)==null)
                    throw new IllegalStateException("Sortie de plateforme obstruée "+b);
                roche=b; travail=ter.t; ter.casser(b); return;
            }
            throw new IllegalStateException("Marche impossible "+q);
        }
        if (!ter.libre(q) || !ter.libre(q.above()) || !ter.libre(q.below()))
            throw new IllegalStateException("Pont obstrué");
        bord=p.immutable(); prochain=q; avance=ter.t; pose=0; pont();
    }
    private void tirer() {
        if (!cible.isAlive()) { stop(); return; }
        Vec3 point;
        if (cible instanceof EnderDragon d) {
            // À courte distance, viser la tête avant que le dragon ne passe.
            point=d.distanceTo(mc.player)<35?d.head.getBoundingBox().getCenter():d.position().add(0,1.15,0);
        } else point=pointCristal(cible);
        var vise=point;
        for (int i=0;i<4;i++) {
            var delta=vise.subtract(ter.oeil());
            var v=Balistique.viser(delta.horizontalDistance(),delta.y+0.1,3,0.05,cloche);
            if (v==null) { stop(); return; }
            if (i==3) ter.viser(vise.add(0,v.hausse()+0.1,0));
            else if (cible instanceof EnderDragon) vise=point.add(vitesse.scale(v.temps()+1));
        }
        if (ter.t-bander>=21) {
            if (!mc.player.isUsingItem()) { ter.log.accept("Arc interrompu"); stop(); attendre=ter.t+6; return; }
            ter.log.accept("Tir vers "+cible.getType()+" "+cible.getId()+(cloche?" en cloche":""));
            if (cible instanceof EndCrystal) enVol.put(cible.getId(),ter.t+(cloche?110:37));
            if (tirs.merge(cible.getId(),1,Integer::sum)%3==0) interdits.put(cible.getId(),ter.t+300);
            stop(); attendre=ter.t+2;
        }
    }
    private Vec3 pointCristal(Entity c) {
        return c.getBoundingBox().getCenter().add(0,0.55,0);
    }
    // Une ligne droite peut couper le sommet de la tour alors que la flèche passe au-dessus.
    private boolean trajectoire(Vec3 oeil,EndCrystal cristal,boolean haut) {
        var origine=oeil.add(0,-0.1,0);
        var delta=pointCristal(cristal).subtract(origine);
        if (delta.length()<14 || delta.length()>100) return false;
        var v=Balistique.viser(delta.horizontalDistance(),delta.y,3,0.05,haut);
        if (v==null) return false;
        var direction=delta.add(0,v.hausse(),0).normalize().scale(3);
        var p=origine;
        for (int i=0;i<Math.ceil(v.temps());i++) {
            var suivant=p.add(direction);
            var choc=ter.rayon(p,suivant);
            var touche=cristal.getBoundingBox().clip(p,suivant);
            boolean obstacle=choc.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK;
            if (touche.isPresent()) return !obstacle || p.distanceTo(touche.get())<p.distanceTo(choc.getLocation());
            if (obstacle) return false;
            p=suivant;
            direction=direction.scale(0.99).add(0,-0.05,0);
        }
        return false;
    }
    private boolean nouveauPoste() {
        if (ter.t<examen || cristaux.isEmpty()) return false;
        examen=ter.t+100;
        List<EndCrystal> restants=new ArrayList<>();
        for (var e:mc.level.entitiesForRendering()) if (e instanceof EndCrystal c && c.isAlive()
                && tirs.getOrDefault(c.getId(),0)<9) restants.add(c);
        BlockPos choix=null;
        double score=0;
        for (int r:new int[]{23,31,38}) for(int i=0;i<16;i++) {
            double angle=i*Math.PI/8;
            var col=BlockPos.containing(r*Math.cos(angle),64,r*Math.sin(angle));
            if (!ter.charge(col)) continue;
            int y=mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,col);
            var p=new BlockPos(col.getX(),y,col.getZ());
            if (ter.ignore(p) || !ter.stable(p) || ter.bloc(p.below())!=END_STONE || ter.distance(p)<7) continue;
            var oeil=Vec3.atBottomCenterOf(p).add(0,1.62,0);
            double gain=0;
            for(var c:restants) if (trajectoire(oeil,c,false) || trajectoire(oeil,c,true)) gain+=100;
            gain-=ter.distance(p);
            if (p.getX()*mc.player.getX()+p.getZ()*mc.player.getZ()<0) gain-=80;
            if (gain>score) { choix=p; score=gain; }
        }
        if (choix==null) return false;
        var but=choix;
        ter.log.accept("Changement d'angle de tir "+but);
        ter.aller(but,null,()->ter.distance(but)<0.8 && mc.player.onGround());
        return true;
    }
    void tick() {
        if (depart==0) depart=ter.t;
        if (ter.t-depart<150 || (vivant==null && ter.t-depart<520)) return;
        if (ter.t<attendre) return;
        if (roche!=null) {
            if (ter.libre(roche)) {
                ter.relacher(); roche=null; attendre=ter.t+7; return;
            }
            if (ter.vue(roche)==null || !mc.player.onGround()) {
                ter.relacher(); roche=null; attendre=ter.t+10;
                if (++perdu>8) throw new IllegalStateException("Position instable dans l'escalier");
                return;
            }
            if (ter.t-travail>125 || ter.bloc(roche)!=END_STONE)
                throw new IllegalStateException("Marche non dégagée "+roche);
            ter.casser(roche); return;
        }
        if (bord!=null) { pont(); return; }
        if (cible!=null) { tirer(); return; }
        if (!mc.player.onGround()) return;
        if (!dehors) {
            if (mc.player.getDeltaMovement().horizontalDistance()>0.035) return;
            if (ter.surface(ter.pieds()) && ter.bloc(ter.pieds().below())==END_STONE
                    && Math.hypot(mc.player.getX(),mc.player.getZ())<=70) {
                dehors=true;
                ter.log.accept("Surface de l'île atteinte "+ter.pieds());
            } else {
                if (++parcours>1400) throw new IllegalStateException("Accès à l'île sans progression");
                traverser(); return;
            }
        }
        EnderDragon dragon=null;
        EndCrystal cristal=null;
        for (var e:mc.level.entitiesForRendering()) {
            if (e instanceof EnderDragon d) dragon=d;
            if (e instanceof EndCrystal c && c.isAlive() && tirs.getOrDefault(c.getId(),0)<9
                    && interdits.getOrDefault(c.getId(),0)<ter.t && enVol.getOrDefault(c.getId(),0)<ter.t
                    && (trajectoire(ter.oeil(),c,false) || trajectoire(ter.oeil(),c,true))
                    && (cristal==null || c.distanceTo(mc.player)<cristal.distanceTo(mc.player))) cristal=c;
        }
        boolean arc=inv.n(BOW)>0 && inv.n(ARROW)>0;
        double rayon=Math.hypot(mc.player.getX(),mc.player.getZ());
        if (arc && (rayon<18 || rayon>48) && ter.t>=eviterCentre) {
            var but=mc.player.position().multiply(1,0,1).normalize().scale(30);
            var centre=BlockPos.containing(but.x,64,but.z);
            var poste=ter.proche(centre,8,18,p->ter.surface(p) && ter.bloc(p.below())==END_STONE
                    && ter.distance(p)>5,p->p.distSqr(centre));
            if (poste!=null) {
                ter.aller(poste,null,()->ter.distance(poste)<1.2 && mc.player.onGround());
                return;
            }
        }
        if (dragon!=null && combat.frapper(dragon.head)) return;
        if (cristal==null && inv.n(BOW)>0 && inv.n(ARROW)>0 && nouveauPoste()) return;
        Entity ennemi=cristal!=null?cristal:dragon==null || dragon.getPhaseManager().getCurrentPhase().isSitting()?null:dragon;
        // Les cristaux ont déjà passé le test de collision sur toute la parabole.
        if (ennemi!=null && inv.n(BOW)>0 && inv.n(ARROW)>0 && (cristal!=null ||
                ennemi.distanceTo(mc.player)<95 && mc.player.hasLineOfSight(ennemi))) {
            if (!inv.main(BOW)) return;
            cloche=cristal!=null && !trajectoire(ter.oeil(),cristal,false);
            cible=ennemi; bander=ter.t;
            mc.options.keyUse.setDown(true);
            mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);
            tirer(); return;
        }
        if (arc || ter.t<eviterCentre) {
            // Un dragon posé repousse les flèches. Rester hors de portée des ailes.
            if (dragon!=null) ter.viser(dragon.position().add(0,10,0));
            attendre=ter.t+4; return;
        }
        if (dragon!=null && dragon.getPhaseManager().getCurrentPhase().isSitting()) {
            var cibleTete=dragon.head;
            var tete=cibleTete.getBoundingBox().getCenter();
            var poste=ter.proche(BlockPos.containing(tete),3,4,p->ter.stable(p) && ter.distance(p)>1.3
                    && Vec3.atBottomCenterOf(p).add(0,1.62,0).distanceTo(tete)<2.9,
                    p->ter.distance(p)+Vec3.atBottomCenterOf(p).distanceTo(tete));
            if (poste!=null) {
                ter.aller(poste,null,()->ter.distance(poste)<0.8 || mc.player.isWithinEntityInteractionRange(cibleTete,0));
                return;
            }
        }
        var sol=ter.proche(new BlockPos(0,ter.pieds().getY(),0),12,30,p->ter.surface(p)
                && ter.bloc(p.below())==END_STONE && ter.distance(p)>4,
                p->Math.hypot(p.getX(),p.getZ())+ter.distance(p)*0.1);
        if (sol!=null && Math.hypot(mc.player.getX(),mc.player.getZ())>9)
            ter.aller(sol,null,()->ter.distance(sol)<1.1 && ter.stable(ter.pieds()));
        else attendre=ter.t+8;
    }
}
