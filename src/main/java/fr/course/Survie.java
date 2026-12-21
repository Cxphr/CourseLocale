package fr.course;

import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import java.util.*;
import java.util.function.*;
import static net.minecraft.world.item.Items.*;

final class Survie {
    private final Minecraft mc;
    private final Terrain terrain;
    private final Inventaire inv;
    private final Exploration carte = new Exploration();
    private final Consumer<String> log;
    private int t, reprise, debutPhase, calme, attenteDrop, cuisson, debutRepas;
    private BlockPos etabli, four, pose, mine, base;
    private Item aPoser;
    private Block ancien;
    private boolean repli, repas, entree, combustible, extrait, fondu, surface;
    private BlockPos gravier, origine;
    private int recyclages;
    private final Ruines ruines;
    private final Bail bail;
    private int entreePortail;
    private int faim;
    String phase="DÉPART";
    Survie(Minecraft mc, LocalBaritoneDriver driver, Consumer<String> log, Bail bail) {
        this.mc=mc; this.log=log;
        this.bail=bail;
        terrain=new Terrain(mc,driver,log);
        inv=new Inventaire(mc,log);
        ruines=new Ruines(terrain,inv,log);
    }
    void stop() {
        terrain.annuler();
        if (mc.player!=null && mc.gameMode!=null && repas) {
            mc.options.keyUse.setDown(false);
            if (mc.player.isUsingItem()) mc.gameMode.releaseUsingItem(mc.player);
        }
    }
    private void phase(String nom) {
        if (phase.equals(nom)) return;
        phase=nom; debutPhase=t;
        if (nom.equals("PORTAIL")) LocalBaritoneDriver.marcheSurface();
        log.accept(nom+" "+instantane());
    }
    private String instantane() {
        return "pos="+terrain.pieds()+" vie="+mc.player.getHealth()+" faim="+mc.player.getFoodData().getFoodLevel()
                +" stock="+inv.objets()+" menu="+inv.menu().getClass().getSimpleName();
    }
    private Entity menace() {
        Entity proche=null;
        for (Entity e:mc.level.entitiesForRendering()) {
            if (!(e instanceof Monster) || !e.isAlive()) continue;
            double d=e.distanceTo(mc.player);
            if (d<(repli?14:e instanceof Creeper?10:6)
                    && (proche==null || d<proche.distanceTo(mc.player))) proche=e;
        }
        return proche;
    }
    private boolean securite() {
        var danger=menace();
        if (danger!=null || repli) {
            if (!repli) {
                stop(); repas=false; mine=null; repli=true;
                if (inv.enCours()) throw new IllegalStateException("Danger pendant fabrication");
                inv.fermer(); phase("REPLI");
            }
            if (danger!=null) calme=0;
            else if (++calme>=45) { terrain.annuler(); repli=false; return false; }
            if (!terrain.avance() && danger!=null) explorer(danger.position());
            return true;
        }
        if (repas) {
            if (mc.player.getFoodData().getFoodLevel()>faim || t-debutRepas>65) {
                mc.options.keyUse.setDown(false); repas=false;
                log.accept("Repas faim "+faim+" -> "+mc.player.getFoodData().getFoodLevel());
            }
            return true;
        }
        if (!inv.enCours() && mc.player.getFoodData().getFoodLevel()<=15) {
            for (Item aliment:List.of(BREAD,APPLE,COOKED_BEEF,COOKED_PORKCHOP,CARROT)) {
                if (inv.n(aliment)==0) continue;
                terrain.annuler(); mine=null;
                if (!inv.fermer() || !inv.main(aliment)) return true;
                faim=mc.player.getFoodData().getFoodLevel(); debutRepas=t; repas=true;
                mc.options.keyUse.setDown(true);
                mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND);
                return true;
            }
        }
        return false;
    }
    String tick() {
        terrain.t=++t;
        if (mc.level.dimension()==net.minecraft.world.level.Level.NETHER) {
            terrain.annuler();
            if (entreePortail==0) return "Nether inattendu";
            if (mc.gui.screen()!=null || !mc.player.onGround()) {
                if (t-entreePortail>500) return "Arrivée au Nether non stabilisée";
                return null;
            }
            phase("NETHER");
            log.accept("Point de retour du Nether "+terrain.pieds());
            return "Nether atteint, exploration non validée";
        }
        if (phase.equals("BOIS") || phase.equals("PORTAIL")) carte.observer(mc.player.getX(),mc.player.getZ());
        if (t%100==0) log.accept(phase+" "+instantane()+" action="+mine);
        if (t>18000 || t-debutPhase>(phase.equals("PORTAIL")?6400:3800)) return "Budget dépassé en "+phase;
        if (mc.player.isInLava() || mc.player.getHealth()<6) return "Danger critique";
        if (securite() || t<reprise) return null;
        if (inv.enCours()) { inv.verifier(); return null; }
        if (terrain.avance()) return null;
        if (pose!=null) {
            if (terrain.bloc(pose).asItem()==aPoser) {
                log.accept("Pose confirmée "+aPoser+" "+pose);
                if (aPoser==CRAFTING_TABLE) { etabli=pose; origine=terrain.pieds().immutable(); }
                else if (aPoser==GRAVEL) gravier=pose;
                else four=pose;
            } else terrain.exclure(pose);
            pose=null; return null;
        }
        if (mine!=null) {
            if (terrain.bloc(mine)==ancien && terrain.vue(mine)!=null && !terrain.ignore(mine)) {
                terrain.casser(mine); return null;
            }
            terrain.relacher();
            if (terrain.bloc(mine)!=ancien) {
                log.accept("Bloc retiré "+ancien+" "+mine);
                attenteDrop=t+14;
            }
            mine=null; return null;
        }
        if (t<attenteDrop || (prochaine==null && ramasser())) return null;
        if (terrain.coince()) terrain.recuperation();
        if (!mc.level.isBrightOutside() && !phase.equals("FER")) return "Nuit sans abri confirmé";
        if (inv.n(IRON_INGOT)>0 && !fondu) {
            if (!(extrait && entree && combustible)) return "Fer sans preuve complète";
            log.accept("FER FONDU "+instantane());
            fondu=true; prochaine=null; base=terrain.pieds().immutable();
            inv.fermer(); reprise=t+6;
            return null;
        }
        if (fondu) {
            if (inv.n(FLINT_AND_STEEL)==0) {
                phase("BRIQUET");
                briquet();
            } else {
                phase("PORTAIL");
                if (!surface) retourSurface();
                else if (ruines.actif()) {
                    if (entreePortail==0) {
                        entreePortail=t;
                        log.accept("Portail actif confirmé "+ruines.passage());
                        bail.attendre("minecraft:the_nether");
                    }
                    if (t-entreePortail>300) return "Transition du portail expirée";
                    if (terrain.bloc(terrain.pieds())!=Blocks.NETHER_PORTAL) {
                        if (terrain.ignore(ruines.passage())) return "Portail actif hors de portée";
                        terrain.aller(ruines.passage(),null,()->terrain.bloc(terrain.pieds())==Blocks.NETHER_PORTAL);
                    }
                } else if (entreePortail!=0) return "Portail interrompu";
                else if (!ruines.tick()) explorer(null);
            }
            return null;
        }
        if (inv.n(RAW_IRON)>0 && !extrait) { extrait=true; log.accept("Fer brut ramassé "+instantane()); }
        if (inv.menu() instanceof FurnaceMenu f) { fondre(f); return null; }
        if (inv.n(STONE_PICKAXE)==0 && inv.n(WOODEN_PICKAXE)==0) {
            if (etabli==null && inv.n(CRAFTING_TABLE)==0) {
                int besoin = terrain.coince() || t>1400 ? 12 : 16;
                if (inv.bois()*4+inv.planches()<besoin) {
                    phase("BOIS"); if (inv.fermer()) bois(); return null;
                }
                phase("ATELIER");
                if (inv.bois()>0) inv.convertir();
                else inv.fabriquer(CRAFTING_TABLE,OAK_PLANKS,OAK_PLANKS,OAK_PLANKS,OAK_PLANKS);
            } else if (etabli==null) poser(CRAFTING_TABLE);
            else if (inv.n(STICK)<2) inv.batons();
            else {
                phase("PIOCHE_BOIS");
                if (ouvrir(etabli,true)) inv.pioche(WOODEN_PICKAXE,OAK_PLANKS);
            }
        } else if (inv.n(STONE_PICKAXE)==0) {
            if (inv.n(COBBLESTONE)<11 || prochaine!=null) {
                phase("PIERRE");
                if (inv.fermer() && inv.main(WOODEN_PICKAXE)) pierre(false);
            } else {
                phase("OUTILS_PIERRE");
                if (ouvrir(etabli,true)) inv.pioche(STONE_PICKAXE,COBBLESTONE);
            }
        } else if (inv.n(FURNACE)==0 && four==null) {
            phase("FOUR");
            if (ouvrir(etabli,true)) inv.fabriquer(FURNACE,COBBLESTONE,COBBLESTONE,COBBLESTONE,
                    COBBLESTONE,null,COBBLESTONE,COBBLESTONE,COBBLESTONE,COBBLESTONE);
        } else if (!extrait) {
            phase("FER");
            if (inv.fermer() && inv.main(STONE_PICKAXE)) pierre(true);
        } else if (four==null) poser(FURNACE);
        else { phase("FONTE"); ouvrir(four,false); }
        return null;
    }
    private boolean ramasser() {
        if (inv.menu()!=mc.player.inventoryMenu) return false;
        for (Entity e:mc.level.entitiesForRendering()) {
            if (!(e instanceof ItemEntity obj) || !e.isAlive() || e.distanceTo(mc.player)>8) continue;
            Item i=obj.getItem().getItem();
            if (!(Inventaire.PLANCHES.containsKey(i) || i==COBBLESTONE || i==RAW_IRON || i==CRAFTING_TABLE
                    || i==APPLE || i==FURNACE || i==FLINT || i==GRAVEL && fondu)) continue;
            BlockPos p=e.blockPosition();
            if (terrain.ignore(p) || !terrain.sec(p) || terrain.distance(p)>5) continue;
            if (i==COBBLESTONE && (inv.n(COBBLESTONE)>=11 || inv.n(STONE_PICKAXE)>0)) continue;
            if (i==COBBLESTONE && p.getY()<terrain.pieds().getY() && !terrain.libre(p.above(2))) continue;
            if (e.distanceTo(mc.player)<1.1) { if (t%35==0) terrain.exclure(p); return true; }
            var q=terrain.stable(p)?p:terrain.proche(p,1,1,x->terrain.stable(x)
                    && Vec3.atBottomCenterOf(x).distanceTo(e.position())<1.22,terrain::distance);
            if (q==null || q.equals(terrain.pieds())) { terrain.exclure(p); continue; }
            int avant=inv.n(i);
            terrain.aller(q,p,()->inv.n(i)>avant || mc.player.distanceTo(e)<0.8);
            return true;
        }
        return false;
    }
    private void couper(BlockPos p) {
        if (terrain.approcher(p)) {
            ancien=terrain.bloc(p); mine=p;
            terrain.casser(p);
        }
    }
    private void bois() {
        if (terrain.feuillage(terrain.pieds().below()) || terrain.coince()) {
            var palier=terrain.palier();
            if (palier!=null) {
                log.accept("Descente contrôlée "+palier);
                terrain.aller(palier,null,()->terrain.pieds().equals(palier) && mc.player.onGround());
                return;
            }
            var issue=terrain.proche(terrain.pieds(),2,1,q->terrain.feuillage(q) && !q.equals(terrain.pieds().below())
                    && !mc.player.getBoundingBox().intersects(new AABB(q))
                    && q.getY()>=terrain.pieds().getY()-1 && terrain.vue(q)!=null
                    && (terrain.feuillage(q.below()) || mc.level.getBlockState(q.below()).isCollisionShapeFullBlock(mc.level,q.below())),
                    terrain::distance);
            if (issue!=null) { couper(issue); return; }
            if (terrain.coince()) throw new IllegalStateException("Pas de descente sûre à proximité");
        }
        var p=terrain.proche(terrain.pieds(),39,12,
                q->Inventaire.PLANCHES.containsKey(terrain.bloc(q).asItem()) && !q.equals(terrain.pieds().below()),
                q->terrain.distance(q)+Math.abs(q.getY()-terrain.pieds().getY()-1)*0.4
                        +(terrain.vue(q)==null?5:0));
        if (p==null) explorer(null); else couper(p);
    }
    private void explorer(Vec3 danger) {
        double angle=carte.angle();
        var but=danger==null ? mc.player.position().add(24*Math.cos(angle),0,24*Math.sin(angle))
                :mc.player.position().add(mc.player.position().subtract(danger).normalize().scale(15));
        var p=terrain.proche(BlockPos.containing(but),8,9,
                q->(danger==null && phase.equals("PORTAIL") ? terrain.surface(q) : terrain.stable(q))
                        && (danger!=null || carte.distance(q.getX(),q.getZ())>=12),
                q->Vec3.atBottomCenterOf(q).distanceTo(but));
        if (p==null) { if (danger==null) carte.obstacle(); reprise=t+10; }
        else if (danger!=null) terrain.aller(p,null,()->terrain.distance(p)<1.1);
        else terrain.parcourir(p,carte);
    }
    private void poser(Item type) {
        if (!inv.fermer() || !inv.main(type)) return;
        var p=terrain.proche(terrain.pieds(),3,1,x->terrain.support(x)!=null,
                x->Math.abs(terrain.distance(x)-2.1)+Math.abs(x.getY()-terrain.pieds().getY()));
        if (p==null) {
            if (type==GRAVEL) {
                var q=terrain.proche(terrain.pieds(),3,1,x->terrain.stable(x) && terrain.appui(x)!=null && terrain.distance(x)<2.4,
                        terrain::distance);
                if (q==null) throw new IllegalStateException("Pas de sol pour le gravier");
                pose=q; aPoser=type; terrain.utiliser(terrain.appui(q)); reprise=t+7; return;
            }
            explorer(null); return;
        }
        pose=p; aPoser=type;
        terrain.utiliser(terrain.support(p)); reprise=t+9;
    }
    private boolean ouvrir(BlockPos p, boolean atelier) {
        if (atelier ? inv.menu() instanceof CraftingMenu : inv.menu() instanceof FurnaceMenu) return true;
        if (!inv.fermer()) return false;
        if (p==null || terrain.ignore(p)) {
            if (!atelier || inv.planches()<4) throw new IllegalStateException("Poste inaccessible");
            etabli=null;
            inv.fabriquer(CRAFTING_TABLE,OAK_PLANKS,OAK_PLANKS,OAK_PLANKS,OAK_PLANKS);
            return false;
        }
        if (terrain.approcher(p)) { terrain.utiliser(terrain.vue(p)); reprise=t+10; }
        return false;
    }
    private boolean sansEau(BlockPos p) {
        for (Direction d:Direction.values()) if (!terrain.sec(p.relative(d))) return false;
        return true;
    }
    private boolean minerai(BlockPos p) {
        var b=terrain.bloc(p);
        return b==Blocks.IRON_ORE || b==Blocks.DEEPSLATE_IRON_ORE;
    }
    private void retourSurface() {
        if (terrain.distance(origine)<2.2) {
            surface=true;
            log.accept("Retour à la surface "+terrain.pieds());
            return;
        }
        if (terrain.ignore(origine)) throw new IllegalStateException("Sortie de la galerie inaccessible");
        terrain.aller(origine,null,()->terrain.distance(origine)<1.3 && mc.player.onGround());
    }
    private void briquet() {
        if (!inv.fermer()) return;
        if (four!=null) {
            if (terrain.bloc(four)==Blocks.FURNACE) {
                if (inv.main(STONE_PICKAXE)) couper(four);
                return;
            }
            four=null;
        }
        if (inv.n(FLINT)>0) {
            log.accept("Silex récupéré "+instantane());
            inv.fabriquer(FLINT_AND_STEEL,IRON_INGOT,FLINT);
            return;
        }
        if (gravier!=null && terrain.bloc(gravier)==Blocks.GRAVEL) {
            if (terrain.ignore(gravier)) throw new IllegalStateException("Gravier inaccessible");
            couper(gravier); return;
        }
        gravier=null;
        if (inv.n(GRAVEL)>0) {
            if (recyclages>50) throw new IllegalStateException("Silex absent après 50 essais");
            poser(GRAVEL); if (pose!=null) recyclages++;
            return;
        }
        if (prochaine==null) {
            var cible=terrain.proche(terrain.pieds(),4,3,q->terrain.bloc(q)==Blocks.GRAVEL && !sols.contains(q)
                    && !q.equals(terrain.pieds().below()) && sansEau(q) && terrain.vue(q)!=null
                    && q.getY()>=terrain.pieds().getY() && terrain.distance(q)<2.75,terrain::distance);
            if (cible!=null) { gravier=cible; couper(cible); return; }
        }
        if (inv.main(STONE_PICKAXE)) galerie(true);
    }
    private void pierre(boolean fer) {
        if (prochaine==null && fer && base!=null && !terrain.pieds().equals(base)) {
            var retour=base;
            if (terrain.ignore(retour)) { base=null; sens=null; }
            else { terrain.aller(retour,null,()->terrain.pieds().equals(retour)); return; }
        }
        if (prochaine==null && fer) {
            var visible=terrain.proche(terrain.pieds(),4,3,q->minerai(q) && sansEau(q)
                    && !sols.contains(q) && q.getY()>=terrain.pieds().getY() && terrain.vue(q)!=null,
                    terrain::distance);
            if (visible!=null) { couper(visible); return; }
        }
        galerie(fer);
    }
    private Direction sens;
    private int marches;
    private final Set<BlockPos> sols=new HashSet<>();
    private BlockPos prochaine;
    private boolean possible(BlockPos dest,int hauteur,boolean fer) {
        if (terrain.ignore(dest) || sols.contains(dest.below()) || !terrain.sec(dest.below())
                || !mc.level.getBlockState(dest.below()).isCollisionShapeFullBlock(mc.level,dest.below())
                || terrain.bloc(dest.below())==Blocks.MAGMA_BLOCK) return false;
        for (int i=0;i<=hauteur;i++) {
            var p=dest.above(i);
            if (sols.contains(p) || !sansEau(p) || !terrain.sec(p)) return false;
            if (terrain.libre(p)) continue;
            var b=terrain.bloc(p);
            if (!terrain.permis(b) || b==Blocks.CRAFTING_TABLE || b==Blocks.GRAVEL
                    || (!fer && minerai(p)) || terrain.ignore(p)) return false;
        }
        return !(terrain.bloc(dest.above(hauteur+1)) instanceof FallingBlock);
    }
    private void galerie(boolean fer) {
        if (!mc.player.onGround()) return;
        var ici=terrain.pieds().immutable();
        sols.add(ici.below());
        if (prochaine!=null && ici.equals(prochaine)) {
            base=ici; prochaine=null; marches++;
            reprise=t+4;
            return;
        }
        if (prochaine!=null && (terrain.ignore(prochaine) || terrain.distance(prochaine)>2.6)) prochaine=null;
        if (prochaine==null) {
            if (marches>=52) throw new IllegalStateException("Limite de la galerie atteinte");
            base=ici;
            var piste=fer ? terrain.proche(ici,14,14,q->(fondu?terrain.bloc(q)==Blocks.GRAVEL:minerai(q)) && !sols.contains(q)
                    && q.getY()<=ici.getY()+2 && sansEau(q),terrain::distance) : null;
            boolean descente=fer ? piste==null || piste.getY()<ici.getY() : inv.n(COBBLESTONE)==0;
            double min=Double.POSITIVE_INFINITY;
            Direction meilleur=null;
            for (var d:Direction.Plane.HORIZONTAL) for (int bas=0;bas<=1;bas++) {
                var q=ici.relative(d).below(bas);
                if (!possible(q,1+bas,fer)) continue;
                double cout=(bas==(descente?1:0)?0:4)+(sens==null || d==sens?0:1);
                if (piste!=null) cout+=q.distSqr(piste);
                if (fondu && piste!=null && q.distSqr(piste)<5 && q.getY()<piste.getY()-1) cout+=10;
                if (!fer && terrain.bloc(q)==Blocks.STONE) cout-=3;
                if (cout<min) { min=cout; prochaine=q; meilleur=d; }
            }
            if (prochaine==null) {
                if (marches>0) throw new IllegalStateException("Galerie sans prolongement sec");
                explorer(null); return;
            }
            sens=meilleur;
            log.accept("Galerie "+ici+" vers "+prochaine+" piste="+piste);
        }
        var dest=prochaine;
        int hauteur=1+ici.getY()-dest.getY();
        if (!possible(dest,hauteur,fer)) { terrain.exclure(dest); prochaine=null; return; }
        for (int i=hauteur;i>=0;i--) {
            var q=dest.above(i);
            if (terrain.libre(q)) continue;
            if (terrain.vue(q)==null) { terrain.exclure(dest); prochaine=null; return; }
            couper(q); return;
        }
        terrain.aller(dest,null,()->terrain.pieds().equals(dest) && mc.player.onGround());
    }
    private void fondre(FurnaceMenu f) {
        if (++cuisson>500) throw new IllegalStateException("Four sans résultat");
        if (inv.slot(2).getItem()==IRON_INGOT) {
            log.accept("Sortie du four "+inv.slot(2));
            inv.clic(2,0,ContainerInput.QUICK_MOVE); reprise=t+8; return;
        }
        if (!entree) {
            if (inv.slot(0).getItem()==RAW_IRON) {
                entree=true; log.accept("Entrée du four "+inv.slot(0));
            } else { inv.transfert(inv.chercher(RAW_IRON),0); reprise=t+7; return; }
        }
        if (!combustible) {
            if (f.isLit() || !inv.slot(1).isEmpty()) {
                combustible=true; log.accept("Combustible accepté four allumé="+f.isLit()+" slot="+inv.slot(1));
            } else {
                Item bois=inv.objets().keySet().stream().filter(Inventaire.PLANCHES::containsValue).findFirst().orElseThrow();
                log.accept("Combustible choisi "+bois);
                inv.transfert(inv.chercher(bois),1); reprise=t+8;
            }
        }
    }
}
