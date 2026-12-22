package fr.course;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.Vec3;
import static net.minecraft.world.level.block.Blocks.*;

/** Escalier rectiligne pour une poche proche de la surface. Le mur reste dehors. */
final class AccesLave {
    private final Terrain ter;
    private final Inventaire inv;
    private final List<BlockPos> marches;
    private int index, clic;
    private BlockPos enCours;
    // À une case au-dessus de la lave, la portée horizontale est inférieure à 4 blocs.
    static final List<BlockPos> PORTEE;
    static {
        var offsets=new ArrayList<BlockPos>();
        for (int x=-3;x<=3;x++) for (int z=-3;z<=3;z++) {
            int d=x*x+z*z;
            if (d>=2 && d<=15) offsets.add(new BlockPos(x,0,z));
        }
        PORTEE=List.copyOf(offsets);
    }
    private AccesLave(Terrain ter,Inventaire inv,List<BlockPos> chemin) {
        this.ter=ter; this.inv=inv; marches=List.copyOf(chemin);
    }
    BlockPos entree() { return marches.getFirst(); }
    private static boolean piedSur(Terrain t,Inventaire inv,BlockPos p) {
        var sol=p.below();
        if (!t.sec(sol) || t.feuillage(sol) || t.bloc(sol)==MAGMA_BLOCK || t.bloc(sol) instanceof FallingBlock
                || !inv.mc.level.getBlockState(sol).isCollisionShapeFullBlock(inv.mc.level,sol)) return false;
        for (var d:Direction.Plane.HORIZONTAL) if (t.bloc(sol.relative(d))==LAVA) return false;
        return true;
    }
    private static boolean sec(Terrain t,BlockPos p) {
        if (!t.sec(p)) return false;
        for (var d:Direction.values()) if (!t.sec(p.relative(d))) return false;
        var b=t.bloc(p);
        return t.libre(p) || t.permis(b) && !(b instanceof FallingBlock) && b!=CRAFTING_TABLE && b!=FURNACE;
    }
    private static boolean marche(Terrain t,Inventaire inv,BlockPos p) {
        return piedSur(t,inv,p) && sec(t,p) && sec(t,p.above()) && sec(t,p.above(2))
                && !(t.bloc(p.above(3)) instanceof FallingBlock);
    }
    static AccesLave planifier(Terrain t,Inventaire inv,BlockPos lac) {
        if (inv.n(Items.STONE_PICKAXE)<1) return null;
        var rives=new ArrayList<BlockPos>();
        var sources=new HashSet<BlockPos>();
        for (var q:BlockPos.betweenClosed(lac.offset(-12,1,-12),lac.offset(12,1,12))) {
            if (!t.stable(q) || !marche(t,inv,q)) continue;
            var v=Vec3.atBottomCenterOf(q).add(0,1.62,0);
            boolean lave=false;
            for (var offset:PORTEE) {
                var b=q.offset(offset).below();
                if (Math.abs(b.getX()-lac.getX())>12 || Math.abs(b.getZ()-lac.getZ())>12) continue;
                if (!t.source(b,LAVA) || !t.libre(b.above()) || t.viserSource(v,b)==null) continue;
                lave=true; sources.add(b.immutable());
            }
            if (lave) rives.add(q.immutable());
        }
        t.log.accept("Poche couverte, sources visibles depuis la rive="+sources.size());
        if (sources.size()<10) return null;
        // La case où le seau passe au-dessus du rebord peut être décalée
        // de quelques blocs par rapport au pied de l'escalier.
        var proches=new LinkedHashSet<>(rives);
        for (int rayon=0;rayon<3;rayon++) {
            for (var p:List.copyOf(proches)) for (var d:Direction.Plane.HORIZONTAL) {
                var q=p.relative(d);
                if (t.stable(q) && marche(t,inv,q)) proches.add(q);
            }
        }
        List<BlockPos> meilleure=null;
        double min=Double.POSITIVE_INFINITY;
        for (var rive:proches) for (var d:Direction.Plane.HORIZONTAL) {
            var escalier=new ArrayList<BlockPos>();
            escalier.add(rive);
            for (int i=1;i<=32;i++) {
                var p=rive.relative(d,i).above(i);
                if (!marche(t,inv,p)) break;
                escalier.add(p);
                if (!t.surface(p) || t.ignore(p)) continue;
                double cout=i*3+t.distance(p);
                if (cout<min) { meilleure=List.copyOf(escalier.reversed()); min=cout; }
                break;
            }
        }
        return meilleure==null?null:new AccesLave(t,inv,meilleure);
    }
    boolean pret() { return index>=marches.size(); }
    boolean emprise(Fonderie.Site site) {
        for (int x=0;x<=3;x++) for (int z=-1;z<=4;z++) {
            var caseSol=site.p(x,0,z);
            for (var p:marches) if (caseSol.distSqr(p)<6) return true;
        }
        return false;
    }
    boolean tick() {
        if (ter.t<clic) return true;
        if (enCours!=null && ter.libre(enCours)) {
            enCours=null; ter.relacher(); clic=ter.t+3; return true;
        }
        var but=marches.get(index);
        if (ter.ignore(but) || !ter.charge(but)) return false;
        if (!inv.mc.player.onGround()) return true;
        if (ter.pieds().equals(but)) {
            if (++index==marches.size()) ter.log.accept("Rive souterraine atteinte "+but);
            return true;
        }
        if (index>0) {
            if (!marche(ter,inv,but)) throw new IllegalStateException("Escalier devenu dangereux "+but);
            var haut=marches.get(index-1);
            if (!ter.pieds().equals(haut)) {
                if (!ter.charge(haut) || ter.ignore(haut)) return false;
                ter.aller(haut,null,()->ter.pieds().equals(haut) && inv.mc.player.onGround()); return true;
            }
            for (int y=2;y>=0;y--) {
                var q=but.above(y);
                if (ter.libre(q)) continue;
                if (ter.vue(q)==null || ter.ignore(q) || inv.n(Items.STONE_PICKAXE)==0) return false;
                if (!inv.main(Items.STONE_PICKAXE)) return true;
                enCours=q; ter.casser(q); return true;
            }
        }
        ter.aller(but,null,()->ter.pieds().equals(but) && inv.mc.player.onGround());
        return true;
    }
}
