package fr.course;

import baritone.api.pathing.goals.GoalBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import java.util.*;
import java.util.function.*;

public final class Terrain {
    private final Minecraft mc;
    final LocalBaritoneDriver pilote;
    final Consumer<String> log;
    final Map<BlockPos,Integer> exclus = new HashMap<>();
    private BlockPos but, cible;
    private BlockPos dernierBlocage;
    private int consecutifs;
    private Runnable succes, echec;
    private static BlockPos clic;
    private int debutClic;
    int t;
    Terrain(Minecraft mc, LocalBaritoneDriver pilote, Consumer<String> log) {
        this.mc=mc; this.pilote=pilote; this.log=log;
    }
    public static boolean clicEnCours() { return clic != null; }
    BlockPos pieds() { return mc.player.blockPosition(); }
    boolean charge(BlockPos p) { return mc.level.hasChunk(p.getX() >> 4,p.getZ() >> 4); }
    Block bloc(BlockPos p) { return charge(p) ? mc.level.getBlockState(p).getBlock() : Blocks.BARRIER; }
    boolean sec(BlockPos p) {
        return charge(p) && mc.level.getFluidState(p).isEmpty() && bloc(p)!=Blocks.FIRE && bloc(p)!=Blocks.POWDER_SNOW;
    }
    boolean libre(BlockPos p) {
        return sec(p) && mc.level.getBlockState(p).getCollisionShape(mc.level,p).isEmpty();
    }
    boolean stable(BlockPos p) {
        return libre(p) && libre(p.above()) && sec(p.below()) && bloc(p.below()) != Blocks.MAGMA_BLOCK
                && mc.level.getBlockState(p.below()).isCollisionShapeFullBlock(mc.level,p.below());
    }
    boolean surface(BlockPos p) {
        if (!charge(p) || !stable(p)) return false;
        int haut=mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,p);
        return haut<=p.getY()+1;
    }
    double distance(BlockPos p) { return mc.player.position().distanceTo(Vec3.atBottomCenterOf(p)); }
    BlockHitResult rayon(Vec3 origine,Vec3 point) {
        return mc.level.clip(new ClipContext(origine,point,ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,mc.player));
    }
    BlockHitResult vue(Vec3 origine, BlockPos p) {
        var centre = Vec3.atCenterOf(p);
        if (!charge(p) || origine.distanceTo(centre) > mc.player.blockInteractionRange()+0.5) return null;
        for (int i=0;i<7;i++) {
            var fin = i==0 ? centre : centre.relative(Direction.values()[i-1],0.47);
            var r = rayon(origine,fin);
            if (r.getType()==HitResult.Type.BLOCK && r.getBlockPos().equals(p)
                    && origine.distanceTo(r.getLocation()) < mc.player.blockInteractionRange()-0.05) return r;
        }
        return null;
    }
    BlockHitResult vue(BlockPos p) { return vue(mc.player.getEyePosition(),p); }
    void viser(Vec3 v) {
        Vec3 d = v.subtract(mc.player.getEyePosition());
        mc.player.setYRot((float)Math.toDegrees(Math.atan2(-d.x,d.z)));
        mc.player.setXRot((float)-Math.toDegrees(Math.atan2(d.y,d.horizontalDistance())));
    }
    boolean permis(Block b) {
        return b instanceof LeavesBlock || b==Blocks.SNOW || Inventaire.PLANCHES.containsKey(b.asItem()) || b==Blocks.STONE || b==Blocks.IRON_ORE
                || b==Blocks.DEEPSLATE_IRON_ORE || b==Blocks.DIRT || b==Blocks.GRASS_BLOCK
                || b==Blocks.COBBLESTONE || b==Blocks.DEEPSLATE || b==Blocks.TUFF || b==Blocks.NETHERRACK
                || b==Blocks.COBBLED_DEEPSLATE || b==Blocks.LEAF_LITTER
                || b==Blocks.STONE_BRICKS || b==Blocks.MOSSY_STONE_BRICKS || b==Blocks.CRACKED_STONE_BRICKS || b==Blocks.END_STONE
                || b==Blocks.GRAVEL || b==Blocks.GRANITE || b==Blocks.ANDESITE || b==Blocks.DIORITE
                || b==Blocks.SHORT_GRASS || b==Blocks.TALL_GRASS || b==Blocks.CRAFTING_TABLE || b==Blocks.FURNACE;
    }
    void casser(BlockPos p) {
        var b = bloc(p);
        var r = vue(p);
        if (r==null || !permis(b) || p.equals(pieds().below()) || !sec(p))
            throw new IllegalStateException("Casse interdite "+p+" "+b);
        viser(r.getLocation());
        if (!p.equals(clic)) {
            relacher();
            clic=p; debutClic=t;
            log.accept("Clic gauche "+b+" "+p);
            mc.gameMode.startDestroyBlock(p,r.getDirection());
        } else {
            if (t-debutClic>150) { exclure(p); relacher(); return; }
            mc.gameMode.continueDestroyBlock(p,r.getDirection());
        }
        mc.player.swing(InteractionHand.MAIN_HAND,mc.player.getMainHandItem().getAttackAnimation(),true);
    }
    void relacher() {
        if (clic!=null) {
            clic=null;
            if (mc.gameMode!=null && mc.player!=null && mc.level!=null && mc.gameMode.isDestroying())
                mc.gameMode.stopDestroyBlock();
        }
    }
    void annuler() {
        but=null; cible=null; succes=null; echec=null;
        try { pilote.stop(); } finally { relacher(); }
    }
    void exclure(BlockPos p) { exclus.put(p.immutable(),t+1800); }
    void nouvelleDimension() {
        annuler(); exclus.clear(); dernierBlocage=null; consecutifs=0;
    }
    boolean ignore(BlockPos p) { return exclus.getOrDefault(p,0)>t; }
    boolean avance() {
        if (but == null) return false;
        pilote.progression(t,distance(but));
        var r=pilote.tick(t);
        if (r==LocalBaritoneDriver.Result.RUNNING) return true;
        log.accept("Trajet "+r+" "+but+" pieds="+pieds());
        if (r!=LocalBaritoneDriver.Result.ARRIVED) {
            if (dernierBlocage==null || pieds().distSqr(dernierBlocage)>4) {
                dernierBlocage=pieds().immutable(); consecutifs=0;
            }
            consecutifs++;
            exclure(but);
            if (cible!=null) exclure(cible);
        } else if (dernierBlocage!=null && pieds().distSqr(dernierBlocage)>4) consecutifs=0;
        Runnable suite=r==LocalBaritoneDriver.Result.ARRIVED ? succes : echec;
        but=null; cible=null; succes=null; echec=null;
        if (suite!=null) suite.run();
        return true;
    }
    boolean coince() { return consecutifs>=2; }
    void recuperation() {
        if (consecutifs>=4) throw new IllegalStateException("Quatre trajets bloqués dans la même zone");
    }
    boolean feuillage(BlockPos p) { return bloc(p) instanceof LeavesBlock || bloc(p)==Blocks.SNOW; }
    BlockPos palier() {
        var ici=pieds();
        return proche(ici,4,3,p->{
            int chute=ici.getY()-p.getY();
            if (chute<1 || chute>3 || !stable(p) || ignore(p)) return false;
            for(int i=2;i<=chute+1;i++) if(!libre(p.above(i))) return false;
            return true;
        },p -> distance(p)+(feuillage(p.below())?3:0));
    }
    void parcourir(BlockPos but, Exploration carte) {
        aller(but,null,()->distance(but)<1.1);
        succes=carte::atteint;
        echec=carte::obstacle;
    }
    void aller(BlockPos p, BlockPos cibleAction, BooleanSupplier arrive) {
        relacher();
        // Une traversée à la nage peut dépasser 300 ticks. Le contrôle de
        // progression reste à 85 ticks, quelle que soit la longueur du trajet.
        int budget=Math.clamp(Math.round(distance(p)*15)+100,300,1700);
        if (but!=null || !charge(p) || !pilote.start(new GoalBlock(p),arrive,t,budget))
            throw new IllegalStateException("Trajet refusé");
        but=p; cible=cibleAction;
        log.accept("Trajet "+p+" pour "+cibleAction);
    }
    boolean approcher(BlockPos p) {
        if (vue(p)!=null) return true;
        var q = proche(p,3,3,x -> stable(x) && !x.equals(pieds())
                && vue(Vec3.atBottomCenterOf(x).add(0,1.62,0),p)!=null,
                x -> distance(x)+0.7*x.distSqr(p));
        if (q==null) exclure(p);
        else aller(q,p,()->distance(p)<5.5 && vue(p)!=null && mc.player.onGround());
        return false;
    }
    BlockPos proche(BlockPos centre,int rayon,int hauteur,Predicate<BlockPos> filtre,ToDoubleFunction<BlockPos> score) {
        BlockPos choix=null;
        double cout=Double.POSITIVE_INFINITY;
        for (BlockPos p:BlockPos.betweenClosed(centre.offset(-rayon,-hauteur,-rayon),centre.offset(rayon,hauteur,rayon))) {
            if (!charge(p) || !filtre.test(p) || ignore(p)) continue;
            double d=score.applyAsDouble(p);
            if (d<cout) { choix=p.immutable(); cout=d; }
        }
        return choix;
    }
    void utiliser(BlockHitResult r) {
        relacher();
        viser(r.getLocation());
        var resultat=mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,r);
        log.accept("Clic droit "+r.getBlockPos()+" face="+r.getDirection()+" "+resultat);
    }
    Vec3 oeil() { return mc.player.getEyePosition(); }
    boolean source(BlockPos p, Block liquide) {
        return bloc(p)==liquide && mc.level.getFluidState(p).isSource();
    }
    BlockHitResult viserSource(Vec3 oeil,BlockPos p) {
        if (!charge(p) || oeil.distanceTo(Vec3.atCenterOf(p))>4.5) return null;
        var r=mc.level.clip(new ClipContext(oeil,Vec3.atCenterOf(p),ClipContext.Block.OUTLINE,
                ClipContext.Fluid.SOURCE_ONLY,mc.player));
        return r.getType()==HitResult.Type.BLOCK && r.getBlockPos().equals(p) ? r:null;
    }
    // BucketItem effectue un nouveau lancer de rayon côté serveur. Refaire le
    // même contrôle avec la rotation réellement appliquée juste avant le clic.
    boolean seau(BlockHitResult r, boolean puiser) {
        if (r==null) return false;
        relacher();
        viser(r.getLocation());
        var fin=oeil().add(mc.player.getViewVector(1f).scale(mc.player.blockInteractionRange()));
        var reel=mc.level.clip(new ClipContext(oeil(),fin,ClipContext.Block.OUTLINE,
                puiser?ClipContext.Fluid.SOURCE_ONLY:ClipContext.Fluid.NONE,mc.player));
        if (reel.getType()!=HitResult.Type.BLOCK || !r.getBlockPos().equals(reel.getBlockPos())
                || (!puiser && r.getDirection()!=reel.getDirection())) return false;
        var tenu=mc.player.getMainHandItem().getItem();
        var resultat=mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);
        log.accept("Seau "+tenu+" sur "+r.getBlockPos()+" face="+r.getDirection()+" "+resultat);
        return true;
    }
    BlockHitResult appui(BlockPos vide) {
        if (!charge(vide) || !mc.level.getBlockState(vide).isAir() ||
                mc.player.getBoundingBox().intersects(new AABB(vide))) return null;
        for (Direction d : Direction.values()) {
            BlockPos solide=vide.relative(d);
            if (!sec(solide) || !mc.level.getBlockState(solide).isCollisionShapeFullBlock(mc.level,solide)
                    || bloc(solide)==Blocks.CHEST || bloc(solide)==Blocks.CRAFTING_TABLE || bloc(solide)==Blocks.FURNACE) continue;
            var r=rayon(mc.player.getEyePosition(),Vec3.atCenterOf(vide).relative(d,0.51));
            if (r.getType()==HitResult.Type.BLOCK && r.getBlockPos().equals(solide) &&
                    r.getDirection()==d.getOpposite() && mc.player.getEyePosition().distanceTo(r.getLocation())<4.4) return r;
        }
        return null;
    }
    BlockHitResult support(BlockPos p) {
        if (!stable(p) || !mc.level.getBlockState(p).isAir()
                || mc.player.getBoundingBox().intersects(new AABB(p))) return null;
        var r=rayon(mc.player.getEyePosition(),Vec3.atBottomCenterOf(p).add(0,-0.02,0));
        if (!r.getBlockPos().equals(p.below()) || r.getDirection()!=Direction.UP
                || r.getType()!=HitResult.Type.BLOCK || mc.player.getEyePosition().distanceTo(r.getLocation())>4) return null;
        int sorties=0;
        for (var d:Direction.Plane.HORIZONTAL) {
            var q=pieds().relative(d);
            if (!q.equals(p) && stable(q)) sorties++;
        }
        return sorties>0 ? r:null;
    }
}
