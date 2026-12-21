package fr.course;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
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
    private int bander, attendre, avance, pose;
    private BlockPos bord, prochain;
    private Direction sens;
    private boolean accroupi;
    private Entity cible;
    CombatEnd(Terrain ter,Inventaire inv,Expedition combat) {
        this.ter=ter; this.inv=inv; this.combat=combat; this.mc=inv.mc;
    }
    void stop() {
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
            if (dragon.getUUID().equals(vivant) && dragon.getHealth()<=0 && dragon.dragonDeathTime>=20) {
                ter.log.accept("Animation de mort du dragon "+vivant+" vie="+dragon.getHealth()+" durée="+dragon.dragonDeathTime);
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
        ter.viser(origine.relative(sens,-2));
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
    private void traverser() {
        var p=ter.pieds();
        if (!ter.stable(p)) throw new IllegalStateException("Sol de départ incertain");
        sens=Math.abs(p.getX())>Math.abs(p.getZ()) ? (p.getX()>0?Direction.WEST:Direction.EAST)
                : (p.getZ()>0?Direction.NORTH:Direction.SOUTH);
        var q=p.relative(sens);
        if (!ter.charge(q) || ter.ignore(q)) throw new IllegalStateException("Île inaccessible");
        if (ter.stable(q) || ter.stable(q.above())) {
            var but=ter.stable(q)?q:q.above();
            ter.aller(but,null,()->ter.distance(but)<0.35 && mc.player.onGround()); return;
        }
        if (ter.bloc(q)==END_STONE && inv.n(STONE_PICKAXE)>0) {
            if (!inv.main(STONE_PICKAXE)) return;
            var b=ter.bloc(q.above())==END_STONE?q.above():q;
            if (ter.ignore(b) || ter.vue(b)==null) throw new IllegalStateException("Sortie de plateforme obstruée");
            ter.casser(b); return;
        }
        if (!ter.libre(q) || !ter.libre(q.above()) || !ter.libre(q.below()))
            throw new IllegalStateException("Pont obstrué");
        bord=p.immutable(); prochain=q; avance=ter.t; pose=0; pont();
    }
    private void tirer() {
        if (!cible.isAlive() || !mc.player.hasLineOfSight(cible)) { stop(); return; }
        var point=cible.getBoundingBox().getCenter();
        double temps=ter.oeil().distanceTo(point)/2.8;
        ter.viser(point.add(cible.getDeltaMovement().scale(temps)).add(0,0.026*temps*temps,0));
        if (ter.t-bander>=24) {
            if (!mc.player.isUsingItem()) throw new IllegalStateException("Armement de l'arc interrompu");
            ter.log.accept("Tir vers "+cible.getType()+" "+cible.getId());
            tirs.merge(cible.getId(),1,Integer::sum);
            stop(); attendre=ter.t+32;
        }
    }
    void tick() {
        if (ter.t<attendre) return;
        if (bord!=null) { pont(); return; }
        if (cible!=null) { tirer(); return; }
        if (!mc.player.onGround()) return;
        if (Math.hypot(mc.player.getX(),mc.player.getZ())>56) { traverser(); return; }
        EnderDragon dragon=null;
        EndCrystal cristal=null;
        for (var e:mc.level.entitiesForRendering()) {
            if (e instanceof EnderDragon d) dragon=d;
            if (e instanceof EndCrystal c && c.isAlive() && c.distanceTo(mc.player)>14 && c.distanceTo(mc.player)<78
                    && tirs.getOrDefault(c.getId(),0)<4 && mc.player.hasLineOfSight(c)
                    && (cristal==null || c.distanceTo(mc.player)<cristal.distanceTo(mc.player))) cristal=c;
        }
        if (dragon!=null && combat.frapper(dragon.head)) return;
        Entity ennemi=cristal!=null?cristal:dragon==null?null:dragon.head;
        if (ennemi!=null && inv.n(BOW)>0 && inv.n(ARROW)>0 && ennemi.distanceTo(mc.player)<75 && mc.player.hasLineOfSight(ennemi)) {
            if (!inv.main(BOW)) return;
            cible=ennemi; bander=ter.t;
            mc.options.keyUse.setDown(true);
            mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);
            tirer(); return;
        }
        var sol=ter.proche(new BlockPos(0,ter.pieds().getY(),0),9,24,p->ter.surface(p)
                && ter.bloc(p.below())==END_STONE && ter.distance(p)>4,
                p->Math.hypot(p.getX(),p.getZ())+ter.distance(p)*0.1);
        if (sol!=null && Math.hypot(mc.player.getX(),mc.player.getZ())>9)
            ter.aller(sol,null,()->ter.distance(sol)<1.1 && ter.stable(ter.pieds()));
        else attendre=ter.t+8;
    }
}
