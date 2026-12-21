package fr.course;

import java.util.*;
import java.util.function.Consumer;
import net.minecraft.core.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.*;
import static net.minecraft.world.level.block.Blocks.*;

final class Ruines {
    private final Terrain terrain;
    private final Inventaire inv;
    private final Consumer<String> log;
    private final Set<BlockPos> inspectees=new HashSet<>();
    private final Set<BlockPos> fouilles=new HashSet<>();
    private BlockPos ruine, coffre, pose;
    private Plan plan;
    private int attente, ouvertures, essais;
    private boolean allume;

    Ruines(Terrain terrain, Inventaire inv, Consumer<String> log) {
        this.terrain=terrain; this.inv=inv; this.log=log;
    }
    record Plan(BlockPos origine, Direction axe, Cadre cadre) {
        BlockPos position(Cadre.Case c) { return origine.relative(axe,c.x()).above(c.y()); }
        List<BlockPos> bord() { return cadre.bord().stream().map(this::position).toList(); }
        List<BlockPos> centre() { return cadre.centre().stream().map(this::position).toList(); }
    }
    private boolean marqueur(BlockPos p) {
        var b=terrain.bloc(p);
        return b==OBSIDIAN || b==CRYING_OBSIDIAN || b==NETHERRACK || b==NETHER_PORTAL;
    }
    private boolean air(BlockPos p) { return terrain.charge(p) && inv.mc.level.getBlockState(p).isAir(); }
    private void reperer() {
        // Fenêtre bornée, aucune demande de chargement de chunk ni localisation serveur.
        var q=terrain.proche(terrain.pieds(),42,16,p->marqueur(p) && !inspectees.contains(p),
                terrain::distance);
        if (q==null) return;
        ruine=q;
        log.accept("Indice de ruine "+q+" "+terrain.bloc(q));
        for (var p:BlockPos.betweenClosed(q.offset(-15,-12,-15),q.offset(15,12,15)))
            if (marqueur(p)) inspectees.add(p.immutable());
        coffre=terrain.proche(q,13,8,p->terrain.bloc(p)==CHEST && !fouilles.contains(p),terrain::distance);
        essais=0; ouvertures=0;
    }
    private Plan cadre() {
        Plan meilleur=null;
        int cout=inv.n(OBSIDIAN.asItem())+1;
        Set<Plan> vus=new HashSet<>();
        for (var p:BlockPos.betweenClosed(ruine.offset(-12,-8,-12),ruine.offset(12,8,12))) {
            if (terrain.bloc(p)!=OBSIDIAN) continue;
            for (Direction axe:List.of(Direction.EAST,Direction.SOUTH)) {
                for (Cadre taille:List.of(new Cadre(2,3),new Cadre(2,4),new Cadre(3,3),new Cadre(3,4),new Cadre(4,5))) {
                    for (var c:taille.bord()) {
                        Plan essai=new Plan(p.relative(axe,-c.x()).below(c.y()).immutable(),axe,taille);
                        if (!vus.add(essai)) continue;
                        int manque=0;
                        boolean valide=true;
                        for (var b:essai.bord()) {
                            if (terrain.bloc(b)==OBSIDIAN) continue;
                            if (!air(b) || ++manque>=cout) { valide=false; break; }
                        }
                        if (!valide || essai.centre().stream().anyMatch(b->!air(b) && terrain.bloc(b)!=NETHER_PORTAL)) continue;
                        if (manque<cout) { cout=manque; meilleur=essai; }
                    }
                }
            }
        }
        return meilleur;
    }
    private void abandon(String motif) {
        log.accept(motif+" "+ruine);
        ruine=null; plan=null; coffre=null; pose=null; allume=false;
    }
    private void coffre() {
        if (inv.menu() instanceof ChestMenu menu) {
            for (int i=0;i<menu.getRowCount()*9;i++) {
                Item type=inv.slot(i).getItem();
                if (type==OBSIDIAN.asItem() || type==net.minecraft.world.item.Items.GOLDEN_APPLE ||
                        type==net.minecraft.world.item.Items.IRON_NUGGET) {
                    log.accept("Butin du coffre "+inv.slot(i));
                    inv.clic(i,0,ContainerInput.QUICK_MOVE);
                    attente=terrain.t+8;
                    return;
                }
            }
            inv.fermer(); fouilles.add(coffre); coffre=null; attente=terrain.t+5;
            log.accept("Butin observé "+inv.objets());
        } else if (terrain.ignore(coffre) || ouvertures>=3) {
            fouilles.add(coffre); coffre=null;
        } else if (terrain.approcher(coffre)) {
            ouvertures++;
            terrain.utiliser(terrain.vue(coffre));
            attente=terrain.t+14;
        }
    }
    private boolean placer() {
        if (!inv.main(OBSIDIAN.asItem())) return true;
        for (var b:plan.bord()) {
            if (!air(b) || terrain.ignore(b)) continue;
            var appui=terrain.appui(b);
            if (appui==null) continue;
            pose=b; terrain.utiliser(appui); attente=terrain.t+10; return true;
        }
        for (var b:plan.bord()) if (air(b)) {
            for (var d:Direction.values()) {
                var support=b.relative(d);
                if (terrain.bloc(support)!=OBSIDIAN || terrain.ignore(support)) continue;
                if (!terrain.approcher(support)) return true;
            }
        }
        return false;
    }
    boolean actif() { return plan!=null && plan.centre().stream().allMatch(b->terrain.bloc(b)==NETHER_PORTAL); }
    BlockPos passage() { return plan.centre().getFirst(); }
    boolean tick() {
        if (terrain.t<attente) return true;
        if (ruine==null) reperer();
        if (ruine==null) return false;
        if (coffre!=null) { coffre(); return true; }
        if (plan==null) {
            plan=cadre();
            if (plan==null) { abandon("Pas de cadre complétable avec le stock"); return false; }
            log.accept("Cadre candidat "+plan);
        }
        if (pose!=null) {
            if (terrain.bloc(pose)!=OBSIDIAN) terrain.exclure(pose);
            else log.accept("Obsidienne posée "+pose);
            pose=null;
        }
        if (actif()) return true;
        if (++essais>35 || allume) { abandon("Portail non confirmé"); return false; }
        if (plan.bord().stream().anyMatch(p->terrain.bloc(p)!=OBSIDIAN)) {
            if (inv.n(OBSIDIAN.asItem())==0 || !placer()) abandon("Cadre inaccessible");
            return true;
        }
        if (!inv.main(net.minecraft.world.item.Items.FLINT_AND_STEEL)) return true;
        var bas=passage().below();
        if (terrain.ignore(bas)) { abandon("Seuil inaccessible"); return false; }
        if (!terrain.approcher(bas)) return true;
        var r=terrain.rayon(inv.mc.player.getEyePosition(),Vec3.atBottomCenterOf(passage()).add(0,-0.02,0));
        if (r.getType()!=HitResult.Type.BLOCK || !r.getBlockPos().equals(bas) || r.getDirection()!=Direction.UP
                || r.getLocation().distanceTo(inv.mc.player.getEyePosition())>4.4) {
            abandon("Face supérieure du seuil masquée"); return false;
        }
        terrain.utiliser(r); allume=true; attente=terrain.t+15;
        return true;
    }
}
