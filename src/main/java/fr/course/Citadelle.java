package fr.course;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.phys.Vec3;
import static net.minecraft.world.level.block.Blocks.*;

/** Ne valide jamais une salle sur les seuls relevés des yeux. */
final class Citadelle {
    private final Terrain ter;
    private final Inventaire inv;
    private final Minecraft mc;
    private final Bail bail;
    private final Set<Integer> vus=new HashSet<>();
    private Relevement premier;
    private Relevement.Piste piste;
    private Vec3 depart;
    private int lancer, prochain, stock, controle, entree;
    private BlockPos centre, pose;
    private boolean autorise;
    Citadelle(Terrain terrain,Inventaire inv,Bail bail) {
        this.ter=terrain; this.inv=inv; this.mc=inv.mc; this.bail=bail;
    }
    boolean entreeAttendue() { return autorise; }
    boolean localisee() { return centre!=null; }
    private boolean cadreComplet(BlockPos c) {
        for (var d:Direction.Plane.HORIZONTAL) for (int i=-1;i<=1;i++) {
            var q=c.relative(d,2).relative(d.getClockWise(),i);
            if (ter.bloc(q)!=END_PORTAL_FRAME || mc.level.getBlockState(q).getValue(EndPortalFrameBlock.FACING)!=d.getOpposite()) return false;
        }
        return true;
    }
    private void rechercher() {
        prochain=ter.t+80;
        for (var p:Prospection.blocs(mc.level,ter.pieds(),END_PORTAL_FRAME,88,-64,100)) {
            var face=mc.level.getBlockState(p).getValue(EndPortalFrameBlock.FACING);
            for (int i=-1;i<=1;i++) {
                var c=p.relative(face,2).relative(face.getClockWise(),i);
                if (!cadreComplet(c)) continue;
                centre=c;
                ter.log.accept("Douze cadres orientés observés autour de "+centre);
                return;
            }
        }
    }
    private void mesurer() {
        if (depart==null) {
            if (inv.n(Items.ENDER_EYE)<=12) throw new IllegalStateException("Réserve d'yeux atteinte");
            if (!inv.main(Items.ENDER_EYE) || !mc.player.onGround() || mc.player.getDeltaMovement().horizontalDistance()>0.02) return;
            for (var e:mc.level.entitiesForRendering()) if (e instanceof EyeOfEnder) vus.add(e.getId());
            stock=inv.n(Items.ENDER_EYE);
            depart=mc.player.position(); lancer=ter.t;
            mc.player.setXRot(-55);
            mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);
            ter.log.accept("Lancer depuis "+depart);
            return;
        }
        if (ter.t-lancer>70) throw new IllegalStateException("Vol de l'œil non observé");
        if (ter.t-lancer<15 || inv.n(Items.ENDER_EYE)>=stock) return;
        for (var e:mc.level.entitiesForRendering()) {
            if (!(e instanceof EyeOfEnder) || vus.contains(e.getId())) continue;
            var delta=e.position().subtract(depart);
            if (delta.horizontalDistance()<3 || delta.horizontalDistance()>18) continue;
            var cap=new Relevement(depart.x,depart.z,delta.x,delta.z);
            ter.log.accept("Vol observé "+cap);
            if (premier!=null) {
                piste=premier.croiser(cap).orElse(null);
                if (piste!=null) ter.log.accept("Intersection à vérifier "+piste);
            }
            premier=cap; depart=null; vus.add(e.getId());
            return;
        }
    }
    private void marcher(double x,double z) {
        var ici=mc.player.position();
        var vecteur=new Vec3(x-ici.x,0,z-ici.z);
        var but=ici.add(vecteur.normalize().scale(Math.min(32,vecteur.length())));
        var poste=ter.proche(BlockPos.containing(but),9,13,q->ter.surface(q) && ter.distance(q)>4,
                q->Vec3.atBottomCenterOf(q).distanceTo(but));
        if (poste==null) throw new IllegalStateException("Pas de passage sec vers la piste");
        ter.aller(poste,null,()->ter.distance(poste)<1.2 && mc.player.onGround());
    }
    private BlockPos excavation;
    private void rejoindreSalle() {
        if (inv.n(Items.STONE_PICKAXE)==0) throw new IllegalStateException("Pioche nécessaire à la descente");
        if (!inv.main(Items.STONE_PICKAXE) || !mc.player.onGround()) return;
        var ici=ter.pieds();
        if (excavation==null || ici.equals(excavation) || ter.ignore(excavation)) {
            excavation=null;
            double meilleur=Double.POSITIVE_INFINITY;
            for (var d:Direction.Plane.HORIZONTAL) for (int dy:new int[]{0,-1}) {
                var p=ici.relative(d).above(dy);
                if (ter.ignore(p) || !ter.sec(p.below()) || !mc.level.getBlockState(p.below()).isCollisionShapeFullBlock(mc.level,p.below())) continue;
                boolean ok=true;
                for (int i=0;i<=1-dy;i++) {
                    var b=p.above(i);
                    if (!ter.sec(b) || (!ter.libre(b) && !ter.permis(ter.bloc(b)))) ok=false;
                    for (var f:Direction.values()) if (!ter.sec(b.relative(f))) ok=false;
                }
                if (ter.bloc(p.above(2-dy)) instanceof net.minecraft.world.level.block.FallingBlock) ok=false;
                double cout=p.distSqr(centre);
                if (ok && cout<meilleur && cout<ici.distSqr(centre)) { excavation=p; meilleur=cout; }
            }
        }
        if (excavation==null) throw new IllegalStateException("Descente sûre vers le cadre introuvable");
        var p=excavation;
        for (int i=1+ici.getY()-p.getY();i>=0;i--) {
            var b=p.above(i);
            if (!ter.libre(b)) {
                if (ter.vue(b)==null || ter.ignore(b)) throw new IllegalStateException("Descente obstruée");
                ter.casser(b); return;
            }
        }
        ter.relacher();
        ter.aller(p,null,()->ter.pieds().equals(p) && mc.player.onGround());
    }
    void tick() {
        if (depart!=null) { mesurer(); return; }
        if (centre==null && ter.t>=prochain) rechercher();
        if (centre==null) {
            var p=mc.player.position();
            if (piste!=null) {
                if (Math.hypot(piste.x()-p.x,piste.z()-p.z)<20) {
                    piste=null; premier=null;
                } else marcher(piste.x(),piste.z());
            } else if (premier==null || Math.hypot(premier.x()-p.x,premier.z()-p.z)>96) mesurer();
            else marcher(premier.x()-128*premier.dz(),premier.z()+128*premier.dx());
            return;
        }
        if (!cadreComplet(centre)) throw new IllegalStateException("Cadre de l'End perdu de vue");
        if (ter.distance(centre)>7) {
            if (Math.hypot(centre.getX()-mc.player.getX(),centre.getZ()-mc.player.getZ())>50)
                marcher(centre.getX(),centre.getZ());
            else rejoindreSalle();
            return;
        }
        if (pose!=null) {
            if (!mc.level.getBlockState(pose).getValue(EndPortalFrameBlock.HAS_EYE) || inv.n(Items.ENDER_EYE)>=stock) {
                if (ter.t-controle>35) throw new IllegalStateException("Insertion non confirmée");
                return;
            }
            ter.log.accept("Œil inséré "+pose); pose=null;
        }
        for (var d:Direction.Plane.HORIZONTAL) for (int i=-1;i<=1;i++) {
            var q=centre.relative(d,2).relative(d.getClockWise(),i);
            if (mc.level.getBlockState(q).getValue(EndPortalFrameBlock.HAS_EYE)) continue;
            if (inv.n(Items.ENDER_EYE)==0 || ter.ignore(q)) throw new IllegalStateException("Cadre inaccessible ou yeux épuisés");
            if (ter.vue(q)==null && ter.distance(centre)>4 && mc.player.getY()>centre.getY()+3) { rejoindreSalle(); return; }
            if (!inv.main(Items.ENDER_EYE) || !ter.approcher(q)) return;
            stock=inv.n(Items.ENDER_EYE); pose=q; controle=ter.t;
            ter.utiliser(ter.vue(q)); return;
        }
        for (int x=-1;x<=1;x++) for(int z=-1;z<=1;z++)
            if (ter.bloc(centre.offset(x,0,z))!=END_PORTAL) throw new IllegalStateException("Portail de l'End non confirmé");
        if (!autorise) {
            if (inv.n(Items.COBBLESTONE)+inv.n(Items.DIRT)+inv.n(Items.COBBLED_DEEPSLATE)<32)
                throw new IllegalStateException("Réserve de blocs insuffisante pour l'End");
            ter.log.accept("Portail de l'End actif "+centre);
            bail.attendre("minecraft:the_end"); autorise=true; entree=ter.t;
        }
        if (ter.t-entree>1200 || ter.ignore(centre)) throw new IllegalStateException("Transition de l'End expirée");
        if (ter.bloc(ter.pieds())!=END_PORTAL) ter.aller(centre,null,()->ter.bloc(ter.pieds())==END_PORTAL);
    }
}
