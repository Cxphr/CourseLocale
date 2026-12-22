package fr.course;

import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.spider.Spider;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.sheep.Sheep;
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
    private Exploration carte = new Exploration();
    private Expedition expedition;
    private Expedition chasse;
    private Citadelle citadelle;
    private CombatEnd combatEnd;
    private int retourAttendu;
    private boolean revenu;
    private final Consumer<String> log;
    private final Conseil conseil;
    private int t, reprise, debutPhase, calme, attenteDrop, debutRepas;
    private final Fonte fonte=new Fonte();
    private BlockPos etabli, four, pose, mine, base;
    private Item aPoser;
    private Block ancien;
    private boolean repli, repas, entree, combustible, extrait, fondu, surface;
    private String phaseSuspendue;
    private int debutSuspendu, prochainRepli;
    private BlockPos gravier, origine;
    private int recyclages, quantiteFer, combustibleCharge;
    private static final int FER_NECESSAIRE=7;
    private final Fonderie portail;
    private final Bail bail;
    private int entreePortail;
    private int faim;
    private String dernierEtat;
    private int sansChangement;
    private int prochainBord;
    String phase="DÉPART";
    Survie(Minecraft mc, LocalBaritoneDriver driver, Consumer<String> log, Bail bail) {
        this.mc=mc; this.log=log;
        conseil=new Conseil(log);
        this.bail=bail;
        terrain=new Terrain(mc,driver,log);
        inv=new Inventaire(mc,log);
        portail=new Fonderie(terrain,inv,log);
    }
    void stop() {
        conseil.fermer();
        portail.relacherSaut();
        if (combatEnd!=null) combatEnd.stop();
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
            if (expedition!=null && !repli && mc.player.getHealth()>=12 && mc.player.hasLineOfSight(e)
                    && (e instanceof Blaze && !revenu || e instanceof Enderman && revenu
                    || e instanceof Skeleton && phase.equals("ARC"))) continue;
            double d=e.distanceTo(mc.player);
            if (e instanceof Creeper && d<10) return e;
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
                phaseSuspendue=phase; debutSuspendu=debutPhase; calme=0;
                prochainRepli=t;
                carte.eviter(danger.getX()-mc.player.getX(),danger.getZ()-mc.player.getZ());
                carte.observer(danger.getX(),danger.getZ());
                log.accept("Menace "+danger.getType()+" en "+phase+" distance="+danger.distanceTo(mc.player));
                LocalBaritoneDriver.sprintRepli();
                inv.fermer(); phase("REPLI");
            }
            if (danger!=null) calme=0;
            else if (++calme>=45) {
                terrain.annuler(); repli=false;
                if (surface) LocalBaritoneDriver.marcheSurface();
                phase(phaseSuspendue); debutPhase=debutSuspendu;
                log.accept("Zone dégagée depuis 45 ticks, reprise "+phase);
                return false;
            }
            if ((danger instanceof Zombie || danger instanceof Spider || danger instanceof Skeleton)
                    && inv.n(STONE_SWORD)>0 && mc.player.hasLineOfSight(danger) && mc.gui.screen()==null) {
                if (mc.player.getMainHandItem().getItem()!=STONE_SWORD) inv.main(STONE_SWORD);
                else if (mc.player.getAttackStrengthScale(0f)>=0.97f && mc.player.isWithinEntityInteractionRange(danger,0)) {
                    if (chasse==null) chasse=new Expedition(terrain,inv,terrain.pieds());
                    if (chasse.frapper(danger)) return true;
                }
            }
            if (!terrain.avance() && danger!=null && t>=prochainRepli) {
                explorer(danger.position()); prochainRepli=t+8;
            }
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
            for (Item aliment:List.of(BREAD,APPLE,COOKED_BEEF,COOKED_PORKCHOP,CARROT,BEEF,PORKCHOP,MUTTON)) {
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
        if (expedition!=null) return suite();
        if (mc.level.dimension()==net.minecraft.world.level.Level.NETHER) {
            portail.relacherSaut();
            terrain.annuler();
            if (entreePortail==0) return "Nether inattendu";
            if (mc.gui.screen()!=null || !mc.player.onGround()) {
                if (t-entreePortail>1600) return "Arrivée au Nether non stabilisée";
                return null;
            }
            phase("NETHER");
            var portailRetour=terrain.proche(terrain.pieds(),4,3,p->terrain.bloc(p)==Blocks.NETHER_PORTAL
                    && terrain.stable(p),terrain::distance);
            if (portailRetour==null) return "Portail de retour non observé";
            log.accept("Point de retour du Nether "+portailRetour);
            terrain.nouvelleDimension();
            carte=new Exploration();
            expedition=new Expedition(terrain,inv,portailRetour);
            return null;
        }
        if (phase.equals("BOIS") || phase.equals("PORTAIL")) carte.observer(mc.player.getX(),mc.player.getZ());
        if (t%100==0) {
            var etat=phase+" "+instantane()+" action="+mine;
            log.accept(etat);
            if (etat.equals(dernierEtat) && !phase.equals("FONTE") && entreePortail==0 && !conseil.attend(t)) {
                if (++sansChangement>=4) return "Aucun changement observé depuis 400 ticks en "+phase;
            } else sansChangement=0;
            dernierEtat=etat;
        }
        if (t>38500 || t-debutPhase>switch(phase) {
            case "PORTAIL" -> 18000;
            case "FER" -> 9000;
            case "FONTE" -> 6200;
            default -> 4200;
        }) return "Budget dépassé en "+phase;
        if (mc.player.isInLava() || mc.player.getHealth()<6) return "Danger critique";
        if (securite() || t<reprise || conseil.attend(t)) return null;
        if (inv.enCours()) { inv.verifier(); return null; }
        if (terrain.avance()) return null;
        if (surface && mc.player.isInWater() && !mc.player.onGround()) {
            if (t<prochainBord) return null;
            prochainBord=t+12;
            var rive=terrain.proche(terrain.pieds(),32,7,q->terrain.stable(q) && terrain.surface(q),
                    q->terrain.distance(q)+Math.abs(q.getY()-terrain.pieds().getY())*1.5);
            if (rive==null) return "Aucune rive sûre à portée";
            log.accept("Sortie de l'eau vers "+rive);
            terrain.aller(rive,null,()->mc.player.onGround() && !mc.player.isInWater() && terrain.distance(rive)<1.3);
            return null;
        }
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
        if (t<attenteDrop || (!surface && prochaine==null && ramasser())) return null;
        if (terrain.coince()) terrain.recuperation();
        if (!mc.level.isBrightOutside() && !Set.of("FER","FONTE","BRIQUET","PORTAIL","SEAUX").contains(phase))
            return "Nuit sans abri confirmé";
        if (inv.n(IRON_INGOT)>=FER_NECESSAIRE && !fondu) {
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
            } else if (!surface && inv.n(BUCKET)<2) {
                phase("SEAUX");
                if (inv.n(IRON_INGOT)<3) return "Fer insuffisant pour le second seau";
                if (etabli==null && inv.n(CRAFTING_TABLE)>0) poser(CRAFTING_TABLE);
                else if (ouvrir(etabli,true)) inv.fabriquer(BUCKET,IRON_INGOT,null,IRON_INGOT,null,IRON_INGOT);
            } else if (!surface && inv.menu() instanceof CraftingMenu && inv.n(STONE_SWORD)==0
                    && inv.n(COBBLESTONE)>=2 && (inv.n(STICK)>0 || inv.planches()>=2)) {
                if (inv.n(STICK)==0) inv.batons();
                else inv.fabriquer(STONE_SWORD,COBBLESTONE,null,null,COBBLESTONE,null,null,STICK);
            } else if (!inv.fermer()) return null;
            else {
                phase("PORTAIL");
                if (!surface) retourSurface();
                else if (portail.actif()) {
                    if (entreePortail==0) {
                        entreePortail=t;
                        log.accept("Portail actif confirmé "+portail.passage());
                        bail.attendre("minecraft:the_nether");
                    }
                    if (t-entreePortail>1200) return "Transition du portail expirée";
                    portail.entrer();
                } else if (entreePortail!=0) return "Portail interrompu";
                else if (!portail.tick()) {
                    if (mc.player.getFoodData().getFoodLevel()<=15) {
                        if (chasse==null) chasse=new Expedition(terrain,inv,terrain.pieds());
                        if (chasse.chasser(Cow.class,BEEF) || chasse.chasser(Pig.class,PORKCHOP)
                                || chasse.chasser(Sheep.class,MUTTON)) return null;
                    }
                    explorer(null);
                }
            }
            return null;
        }
        if (!extrait && inv.n(RAW_IRON)>quantiteFer) {
            quantiteFer=inv.n(RAW_IRON);
            log.accept("Fer brut ramassé "+quantiteFer+"/"+FER_NECESSAIRE+" "+instantane());
            extrait=quantiteFer>=FER_NECESSAIRE;
            if (extrait) prochaine=null;
        }
        if (inv.menu() instanceof FurnaceMenu f) { fondre(f); return null; }
        if (inv.n(STONE_PICKAXE)==0 && inv.n(WOODEN_PICKAXE)==0) {
            if (etabli==null && inv.n(CRAFTING_TABLE)==0) {
                int besoin = 16;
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
            // 8 pour le four, 3 par pioche. Deux planches pour les bâtons
            // supplémentaires ne doivent pas entamer la réserve de combustible.
            int besoin=inv.n(FURNACE)>0 ? 3 : inv.planches()>=7 ? 14 : 11;
            if (inv.n(COBBLESTONE)<besoin || prochaine!=null && inv.n(FURNACE)==0) {
                phase("PIERRE");
                if (inv.fermer() && inv.main(WOODEN_PICKAXE)) pierre(false);
            } else {
                phase("OUTILS_PIERRE");
                prochaine=null;
                if (ouvrir(etabli,true)) {
                    if (inv.n(STICK)<2) inv.batons();
                    else inv.pioche(STONE_PICKAXE,COBBLESTONE);
                }
            }
        } else if (inv.n(FURNACE)==0 && four==null) {
            phase("FOUR");
            if (ouvrir(etabli,true)) {
                if (inv.n(STONE_PICKAXE)==1 && inv.n(COBBLESTONE)>=11 && inv.planches()>=7 && inv.n(STICK)<2)
                    inv.batons();
                else if (inv.n(STONE_PICKAXE)==1 && inv.n(COBBLESTONE)>=11 && inv.n(STICK)>=2)
                    inv.pioche(STONE_PICKAXE,COBBLESTONE);
                else inv.fabriquer(FURNACE,COBBLESTONE,COBBLESTONE,COBBLESTONE,
                        COBBLESTONE,null,COBBLESTONE,COBBLESTONE,COBBLESTONE,COBBLESTONE);
            }
        } else if (!extrait) {
            phase("FER");
            if (inv.fermer() && inv.main(STONE_PICKAXE)) pierre(true);
        } else if (four==null) {
            if (!inv.fermer()) return null;
            poser(FURNACE);
        }
        else { phase("FONTE"); ouvrir(four,false); }
        return null;
    }
    private String suite() {
        if (t>135000 || t-debutPhase>24000) return "Budget dépassé en "+phase;
        boolean regenerer=combatEnd!=null && mc.player.isAlive()
                && mc.player.hasEffect(net.minecraft.world.effect.MobEffects.REGENERATION);
        if (mc.player.isInLava() || mc.player.getHealth()<6 && !regenerer) return "Danger critique";
        if (t%100==0) log.accept(phase+" "+instantane());
        if (mc.level.dimension()==net.minecraft.world.level.Level.END) {
            if (citadelle==null || !citadelle.entreeAttendue()) return "End inattendu";
            if (combatEnd==null) {
                terrain.nouvelleDimension(); phase("END");
                if (mc.gui.screen()!=null || !mc.player.onGround()) return null;
                combatEnd=new CombatEnd(terrain,inv,expedition);
            }
            if (combatEnd.mortObservee()) return "Mort du dragon observée, vidéo à vérifier";
            if (combatEnd.surveiller() || terrain.avance()) return null;
            terrain.recuperation();
            phase("DRAGON");
            combatEnd.tick();
            return null;
        }
        if (!revenu && mc.level.dimension()==net.minecraft.world.level.Level.OVERWORLD) {
            if (retourAttendu==0) return "Retour inattendu";
            terrain.nouvelleDimension();
            if (mc.gui.screen()!=null || !mc.player.onGround()) {
                return t-retourAttendu>600 ? "Retour non stabilisé":null;
            }
            revenu=true; carte=new Exploration(); phase("PERLES");
        }
        if (securite() || t<reprise || conseil.attend(t)) return null;
        if (inv.enCours()) { inv.verifier(); return null; }
        carte.observer(mc.player.getX(),mc.player.getZ());
        if (!revenu && retourAttendu==0) expedition.observer();
        if (terrain.avance()) return null;
        terrain.recuperation();
        if (!revenu) {
            if (inv.n(BLAZE_ROD)<8) {
                phase("BLAZES");
                if (!expedition.chasser(Blaze.class,BLAZE_ROD) && !expedition.forteresse()) explorer(null);
            } else {
                phase("RETOUR");
                if (retourAttendu==0) {
                    retourAttendu=t;
                    bail.attendre("minecraft:overworld");
                }
                if (terrain.bloc(terrain.pieds())!=Blocks.NETHER_PORTAL) expedition.rentrer();
            }
        } else if (citadelle!=null) {
            phase(citadelle.localisee()?"STRONGHOLD":"YEUX");
            citadelle.tick();
        } else if (inv.n(ENDER_EYE)<16) {
            phase("PERLES");
            if (inv.n(ENDER_PEARL)==0) {
                if (!expedition.chasser(Enderman.class,ENDER_PEARL)) explorer(null);
            } else if (inv.n(BLAZE_POWDER)==0) {
                if (inv.n(BLAZE_ROD)==0) return "Bâtons épuisés";
                inv.fabriquer(BLAZE_POWDER,BLAZE_ROD);
            } else inv.fabriquer(ENDER_EYE,ENDER_PEARL,BLAZE_POWDER);
        } else if (inv.n(BOW)==0 || inv.n(ARROW)<24) {
            phase("ARC");
            if (!expedition.chasser(Skeleton.class,ARROW,BOW)) explorer(null);
        } else citadelle=new Citadelle(terrain,inv,bail);
        return null;
    }
    private boolean ramasser() {
        if (inv.menu()!=mc.player.inventoryMenu) return false;
        for (Entity e:mc.level.entitiesForRendering()) {
            if (!(e instanceof ItemEntity obj) || !e.isAlive() || e.distanceTo(mc.player)>8) continue;
            Item i=obj.getItem().getItem();
            if (!(Inventaire.PLANCHES.containsKey(i) || i==COBBLESTONE || i==RAW_IRON || i==CRAFTING_TABLE
                    || i==APPLE || i==FURNACE || i==FLINT || i==GRAVEL && (fondu || phase.equals("FER")))) continue;
            BlockPos p=e.blockPosition();
            if (terrain.ignore(p) || !terrain.sec(p) || terrain.distance(p)>5) continue;
            if (i==COBBLESTONE && (inv.n(COBBLESTONE)>=14 || inv.n(STONE_PICKAXE)>0)) continue;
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
        if (conseil.disponible("BOIS") && mc.player.onGround()) {
            var ici=terrain.pieds().immutable();
            var arbres=new ArrayList<BlockPos>();
            for (var q:BlockPos.betweenClosed(ici.offset(-20,-3,-20),ici.offset(20,3,20))) {
                if (!terrain.ignore(q) && Inventaire.PLANCHES.containsKey(terrain.bloc(q).asItem())
                        && !q.equals(ici.below()) && !Inventaire.PLANCHES.containsKey(terrain.bloc(q.below()).asItem()))
                    arbres.add(q.immutable());
            }
            arbres.sort(Comparator.comparingDouble(terrain::distance));
            var choix=arbres.stream().limit(5).toList();
            var options=choix.stream().map(q->{
                int n=1;
                while(n<6 && Inventaire.PLANCHES.containsKey(terrain.bloc(q.above(n)).asItem())) n++;
                int acces=0;
                for(var d:Direction.Plane.HORIZONTAL) if(terrain.stable(q.relative(d))) acces++;
                return q.subtract(ici).toShortString()+" buches="+n+" acces="+acces+" aPortee="+(terrain.vue(q)!=null);
            }).toList();
            int i=conseil.choisir("BOIS",t,"Choisis un arbre pour 4 buches. Positions relatives x,y,z. Favorise proximite et acces secs.",options);
            if (i<0) return;
            if (choix.size()>1) { couper(choix.get(i)); return; }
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
        if (danger!=null) but=new Vec3(but.x,mc.player.getY(),but.z);
        final var destination=but;
        var p=terrain.proche(BlockPos.containing(but),8,danger==null?9:4,
                q->(danger==null && phase.equals("PORTAIL") ? terrain.surface(q) : terrain.stable(q))
                        && (danger!=null || carte.distance(q.getX(),q.getZ())>=12),
                q->Vec3.atBottomCenterOf(q).distanceTo(destination)
                        +(danger==null?0:Math.abs(q.getY()-terrain.pieds().getY())*1.7));
        if (p==null && danger!=null) {
            // Si la fuite directe mène dans l'eau, essayer la rive latérale.
            double initial=mc.player.position().distanceTo(danger);
            var lateral=terrain.proche(terrain.pieds(),10,3,q->terrain.stable(q) && terrain.distance(q)>=3
                    && Vec3.atBottomCenterOf(q).distanceTo(danger)>initial+1.5,
                    q->-Vec3.atBottomCenterOf(q).distanceTo(danger)+Math.abs(q.getY()-terrain.pieds().getY())*1.5);
            if (lateral!=null) terrain.aller(lateral,null,()->terrain.distance(lateral)<1.1);
            return;
        }
        if (danger==null && p!=null && conseil.disponible(phase+"-CAP")) {
            var ici=terrain.pieds().immutable();
            carte.observer(ici.getX(),ici.getZ());
            var routes=new ArrayList<BlockPos>(); routes.add(p);
            for (int biais:new int[]{-1,1,-2,2}) {
                double a=angle+biais*Math.PI/4;
                var butBis=ici.offset((int)(20*Math.cos(a)),0,(int)(20*Math.sin(a)));
                var autre=terrain.proche(butBis,5,5,q->(phase.equals("PORTAIL")?terrain.surface(q):terrain.stable(q))
                        && carte.distance(q.getX(),q.getZ())>=12,q->q.distSqr(butBis));
                if (autre!=null && !routes.contains(autre)) routes.add(autre);
            }
            var options=routes.stream().map(q->{
                int sol=0;
                for (var b:BlockPos.betweenClosed(q.offset(-2,0,-2),q.offset(2,0,2))) if (terrain.stable(b)) sol++;
                return q.subtract(ici).toShortString()+" solPlat="+sol+"/25 distanceAuxTraces="+(int)carte.distance(q.getX(),q.getZ());
            }).toList();
            int i=conseil.choisir(phase+"-CAP",t,"Exploration "+phase+". Choisis un cap vers un terrain plat inexplore. Deplacements x,y,z.",options);
            if(i<0) return;
            var route=routes.get(i);
            carte.orienter(route.getX()-ici.getX(),route.getZ()-ici.getZ());
            terrain.parcourir(route,carte); return;
        }
        if (p==null) { carte.obstacle(); reprise=t+10; }
        else if (danger!=null) terrain.aller(p,null,()->terrain.distance(p)<1.1);
        else terrain.parcourir(p,carte);
    }
    private void poser(Item type) {
        if (!inv.fermer() || !inv.main(type)) return;
        var p=terrain.proche(terrain.pieds(),3,1,x->terrain.support(x)!=null,
                x->Math.abs(terrain.distance(x)-2.1)+Math.abs(x.getY()-terrain.pieds().getY()));
        if (p==null) {
            if (type==GRAVEL || type==FURNACE) {
                var q=terrain.proche(terrain.pieds(),3,1,x->terrain.stable(x) && terrain.appui(x)!=null && terrain.distance(x)<2.4,
                        terrain::distance);
                if (q==null) {
                    if (type==FURNACE && origine!=null && !terrain.ignore(origine) && terrain.distance(origine)>3) {
                        terrain.aller(origine,null,()->terrain.distance(origine)<1.3 && mc.player.onGround()); return;
                    }
                    throw new IllegalStateException("Pas de sol pour "+type);
                }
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
                if (inv.n(STONE_PICKAXE)==0 || inv.main(STONE_PICKAXE)) couper(four);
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
            // Une poche peut rester juste au-dessus d'une paroi de galerie.
            // Faire tomber le gravier dans une niche latérale sans s'y engager.
            for (var d:Direction.Plane.HORIZONTAL) {
                var paroi=terrain.pieds().relative(d).above();
                var bloc=terrain.bloc(paroi);
                if (terrain.bloc(paroi.above())!=Blocks.GRAVEL || !sansEau(paroi.above())
                        || terrain.ignore(paroi) || !terrain.permis(bloc) || !terrain.sec(paroi)
                        || bloc==Blocks.CRAFTING_TABLE || bloc==Blocks.FURNACE || bloc instanceof FallingBlock
                        || terrain.libre(paroi) || sols.contains(paroi) || !sansEau(paroi)
                        || mc.player.getBoundingBox().intersects(new AABB(paroi)) || terrain.vue(paroi)==null) continue;
                if (inv.n(STONE_PICKAXE)>0 && !inv.main(STONE_PICKAXE)) return;
                log.accept("Ouverture latérale sous gravier "+paroi);
                couper(paroi); return;
            }
        }
        if (inv.n(STONE_PICKAXE)==0 && inv.n(WOODEN_PICKAXE)==0)
            throw new IllegalStateException("Pioches épuisées pendant la recherche de gravier");
        if (inv.main(inv.n(STONE_PICKAXE)>0?STONE_PICKAXE:WOODEN_PICKAXE)) galerie(true);
    }
    private void pierre(boolean fer) {
        if (prochaine==null && fer && base!=null && !terrain.pieds().equals(base)) {
            var retour=base;
            if (terrain.ignore(retour)) { base=null; sens=null; }
            else { terrain.aller(retour,null,()->terrain.pieds().equals(retour)); return; }
        }
        if (prochaine==null && fer) {
            if (inv.n(GRAVEL)==0 && inv.n(FLINT)==0) {
                var poche=terrain.proche(terrain.pieds(),2,2,q->terrain.bloc(q)==Blocks.GRAVEL
                        && q.getY()>=terrain.pieds().getY() && !sols.contains(q)
                        && !(terrain.bloc(q.above()) instanceof FallingBlock)
                        && sansEau(q) && terrain.distance(q)<2.45 && terrain.vue(q)!=null,terrain::distance);
                if (poche!=null) { couper(poche); return; }
            }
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
    private final Set<BlockPos> impasses=new HashSet<>();
    private int detours;
    private void bifurquer(BlockPos ici,BlockPos piste,boolean fer) {
        impasses.add(ici);
        if (++detours>14) throw new IllegalStateException("Détours de galerie épuisés");
        BlockPos choix=null;
        double minimum=Double.POSITIVE_INFINITY;
        for (var sol:sols) {
            var poste=sol.above();
            if (impasses.contains(poste) || terrain.ignore(poste) || !terrain.stable(poste)) continue;
            for (var d:Direction.Plane.HORIZONTAL) for (int bas=0;bas<=1;bas++) {
                var q=poste.relative(d).below(bas);
                if (!possible(q,1+bas,fer)) continue;
                double cout=terrain.distance(poste)+(piste==null?0:Math.sqrt(q.distSqr(piste))*1.7);
                if (cout<minimum) { minimum=cout; choix=poste; }
            }
        }
        if (choix==null) throw new IllegalStateException("Aucune bifurcation sèche sur les sols visités");
        var retour=choix;
        log.accept("Impasse "+ici+", reprise depuis "+retour);
        sens=null; base=retour;
        terrain.aller(retour,null,()->terrain.pieds().equals(retour) && mc.player.onGround());
    }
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
            if (marches>=110) throw new IllegalStateException("Limite de la galerie atteinte");
            base=ici;
            var piste=fer ? terrain.proche(ici,14,14,q->(fondu?terrain.bloc(q)==Blocks.GRAVEL:minerai(q)) && !sols.contains(q)
                    && q.getY()<=ici.getY()+2 && sansEau(q),terrain::distance) : null;
            boolean descente=fer ? piste==null || piste.getY()<ici.getY() : inv.n(COBBLESTONE)==0;
            double min=Double.POSITIVE_INFINITY;
            Direction meilleur=null;
            var voies=new ArrayList<BlockPos>();
            for (var d:Direction.Plane.HORIZONTAL) for (int bas=0;bas<=1;bas++) {
                var q=ici.relative(d).below(bas);
                if (!possible(q,1+bas,fer)) continue;
                double cout=(bas==(descente?1:0)?0:4)+(sens==null || d==sens?0:1);
                if (piste!=null) cout+=q.distSqr(piste);
                if (fondu && piste!=null && q.distSqr(piste)<5 && q.getY()<piste.getY()-1) cout+=10;
                if (!fer && terrain.bloc(q)==Blocks.STONE) cout-=3;
                voies.add(q);
                if (cout<min) { min=cout; prochaine=q; meilleur=d; }
            }
            if (prochaine==null) {
                if (marches>0) { bifurquer(ici,piste,fer); return; }
                explorer(null); return;
            }
            if (fer && !fondu && piste!=null && voies.size()>1 && conseil.disponible("FER")) {
                voies.remove(prochaine); voies.addFirst(prochaine);
                var options=voies.stream().map(q->q.subtract(ici).toShortString()+" distanceCarree="+
                        (int)q.distSqr(piste)+" libre="+terrain.libre(q)+" fer="+minerai(q)).toList();
                int i=conseil.choisir("FER",t,"Choisis la prochaine marche seche vers le fer a "+
                        piste.subtract(ici).toShortString()+". Coordonnees relatives x,y,z. Evite de descendre sous la cible.",options);
                if(i<0) { prochaine=null; return; }
                prochaine=voies.get(i);
                for (var d:Direction.Plane.HORIZONTAL) if (ici.relative(d).atY(prochaine.getY()).equals(prochaine)) meilleur=d;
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
        int sortie=inv.slot(2).getItem()==IRON_INGOT ? inv.slot(2).getCount() : 0;
        if (fonte.observer(t,sortie)) log.accept("Production du four "+sortie+"/"+FER_NECESSAIRE);
        if (inv.slot(2).getItem()==IRON_INGOT && inv.slot(2).getCount()>=FER_NECESSAIRE) {
            log.accept("Sortie du four "+inv.slot(2));
            inv.clic(2,0,ContainerInput.QUICK_MOVE); reprise=t+8; return;
        }
        if (!entree) {
            if (inv.slot(0).getItem()==RAW_IRON && inv.slot(0).getCount()>=FER_NECESSAIRE) {
                entree=true; log.accept("Entrée du four "+inv.slot(0));
            } else { inv.transfert(inv.chercher(RAW_IRON),0); reprise=t+4; return; }
        }
        if (!combustible) {
            if (combustibleCharge>=5 && f.isLit()) {
                combustible=true; log.accept("Combustible accepté four allumé="+f.isLit()+" slot="+inv.slot(1));
            } else {
                if (combustibleCharge>=5) return;
                Item bois=inv.objets().keySet().stream().filter(Inventaire.PLANCHES::containsValue)
                        .filter(b->inv.slot(1).isEmpty() || inv.slot(1).getItem()==b).findFirst().orElse(null);
                if (bois==null) return;
                log.accept("Combustible choisi "+bois);
                inv.transfert(inv.chercher(bois),1); combustibleCharge++; reprise=t+5;
            }
        }
    }
}
