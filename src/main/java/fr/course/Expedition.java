package fr.course;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import static net.minecraft.world.item.Items.STONE_SWORD;
import static net.minecraft.world.item.Items.STONE_AXE;
import static net.minecraft.world.item.Items.STONE_PICKAXE;
import static net.minecraft.world.item.Items.WOODEN_PICKAXE;
import static net.minecraft.world.level.block.Blocks.*;

/** Étapes après la première traversée. Seul Survie pilote le trajet et le bail. */
final class Expedition {
    private final Terrain ter;
    private final Inventaire inv;
    private final net.minecraft.client.Minecraft mc;
    final BlockPos retour;
    private final Deque<BlockPos> chemin=new ArrayDeque<>();
    private BlockPos indice;
    private int recherche, prochainCoup, dernierStock=-1;
    private final Set<Integer> horsPortee=new HashSet<>();
    Expedition(Terrain ter,Inventaire inv,BlockPos retour) {
        this.ter=ter; this.inv=inv; this.mc=inv.mc; this.retour=retour;
        chemin.push(retour);
    }
    void observer() {
        var p=ter.pieds();
        if (p.distSqr(chemin.peek())>81 && mc.player.onGround() && ter.stable(p)) chemin.push(p.immutable());
    }
    private boolean sol(BlockPos p) {
        if (!ter.stable(p) || ter.bloc(p)==NETHER_PORTAL) return false;
        for (var d:Direction.Plane.HORIZONTAL) {
            var voisin=p.relative(d);
            if (ter.bloc(voisin)==LAVA || ter.bloc(voisin.below())==LAVA || ter.bloc(voisin)==FIRE) return false;
        }
        return true;
    }
    private boolean atteindre(Entity e) {
        return e.isAlive() && mc.player.hasLineOfSight(e) && mc.player.isWithinEntityInteractionRange(e,0);
    }
    boolean frapper(Entity e) {
        if (!atteindre(e)) return false;
        ter.annuler();
        if (ter.t<prochainCoup || mc.player.getAttackStrengthScale(0f)<0.97f) return true;
        for (Item type:List.of(net.minecraft.world.item.Items.NETHERITE_SWORD,net.minecraft.world.item.Items.DIAMOND_SWORD,
                net.minecraft.world.item.Items.IRON_SWORD,STONE_SWORD,STONE_AXE,STONE_PICKAXE,WOODEN_PICKAXE)) {
            if (inv.n(type)==0) continue;
            if (!inv.main(type)) return true;
            break;
        }
        ter.viser(e.getBoundingBox().getCenter());
        mc.gameMode.attack(mc.player,e);
        mc.player.swing(InteractionHand.MAIN_HAND,mc.player.getMainHandItem().getAttackAnimation(),true);
        prochainCoup=ter.t+8;
        ter.log.accept("Attaque "+e.getType()+" "+e.getId());
        return true;
    }
    boolean chasser(Class<? extends Entity> cible,Item gain,Item... autres) {
        int stock=inv.n(gain);
        if (stock!=dernierStock) {
            ter.log.accept("Stock observé "+gain+" x"+stock);
            dernierStock=stock;
        }
        Entity mob=null, objet=null;
        for (var e:mc.level.entitiesForRendering()) {
            if (!e.isAlive() || e.distanceTo(mc.player)>36 || horsPortee.contains(e.getId())) continue;
            if (e instanceof ItemEntity i && (i.getItem().getItem()==gain || Arrays.asList(autres).contains(i.getItem().getItem())) &&
                    (objet==null || e.distanceTo(mc.player)<objet.distanceTo(mc.player))) objet=e;
            if (cible.isInstance(e) && mc.player.hasLineOfSight(e) &&
                    (mob==null || e.distanceTo(mc.player)<mob.distanceTo(mc.player))) mob=e;
        }
        if (mob!=null && frapper(mob)) return true;
        if (objet==null && mob==null) return false;
        Entity cibleVue=objet!=null?objet:mob;
        boolean prise=objet!=null;
        var p=cibleVue.blockPosition();
        var poste=ter.proche(p,prise?1:3,3,q->sol(q) && !q.equals(ter.pieds())
                && Vec3.atBottomCenterOf(q).add(0,prise?0:1.62,0).distanceTo(cibleVue.getBoundingBox().getCenter())<(prise?1.2:2.85),
                ter::distance);
        if (poste==null) { horsPortee.add(cibleVue.getId()); return false; }
        ter.aller(poste,null,()->!cibleVue.isAlive() || (prise?inv.n(gain)>stock:atteindre(cibleVue))
                || cibleVue.blockPosition().distSqr(p)>9 || ter.distance(poste)<0.65);
        return true;
    }
    boolean forteresse() {
        if (ter.t>=recherche) {
            recherche=ter.t+80;
            var marqueurs=Prospection.blocs(mc.level,ter.pieds(),NETHER_BRICK_FENCE,92,24,119);
            indice=null;
            for (var p:marqueurs) {
                if (ter.ignore(p) || ter.distance(p)<5) continue;
                if (ter.bloc(p.below())==NETHER_BRICKS || ter.bloc(p.above())==NETHER_BRICKS) {
                    indice=p; ter.log.accept("Indice de forteresse "+p); break;
                }
            }
        }
        if (indice==null || ter.ignore(indice) || ter.distance(indice)<5) return false;
        var q=ter.proche(indice,5,4,p->sol(p) && ter.bloc(p.below())==NETHER_BRICKS
                && ter.distance(p)>3,ter::distance);
        if (q==null) { ter.exclure(indice); indice=null; return false; }
        ter.aller(q,indice,()->ter.distance(q)<1.1 && sol(ter.pieds()));
        return true;
    }
    void rentrer() {
        if (ter.charge(retour)) {
            if (ter.bloc(retour)!=NETHER_PORTAL || ter.ignore(retour))
                throw new IllegalStateException("Portail de retour inaccessible");
            ter.aller(retour,null,()->ter.bloc(ter.pieds())==NETHER_PORTAL);
            return;
        }
        while (!chemin.isEmpty() && ter.distance(chemin.peek())<3) chemin.pop();
        if (chemin.isEmpty() || !ter.charge(chemin.peek()) || ter.ignore(chemin.peek()))
            throw new IllegalStateException("Retour interrompu");
        var p=chemin.peek();
        ter.aller(p,null,()->ter.distance(p)<1.5);
    }
}
