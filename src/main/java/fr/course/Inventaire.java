package fr.course;

import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import java.util.*;
import java.util.function.Consumer;
import static net.minecraft.world.item.Items.*;

final class Inventaire {
    static final Map<Item,Item> PLANCHES = Map.of(
            OAK_LOG,OAK_PLANKS, BIRCH_LOG,BIRCH_PLANKS, SPRUCE_LOG,SPRUCE_PLANKS,
            ACACIA_LOG,ACACIA_PLANKS, DARK_OAK_LOG,DARK_OAK_PLANKS, JUNGLE_LOG,JUNGLE_PLANKS,
            CHERRY_LOG,CHERRY_PLANKS, MANGROVE_LOG,MANGROVE_PLANKS, PALE_OAK_LOG,PALE_OAK_PLANKS,
            POPLAR_LOG,POPLAR_PLANKS);
    final Minecraft mc;
    final Consumer<String> log;
    private Item attendu;
    private int initial, delai;
    private boolean pris;
    Inventaire(Minecraft mc, Consumer<String> log) { this.mc = mc; this.log = log; }
    AbstractContainerMenu menu() { return mc.player.containerMenu; }
    Map<Item,Integer> objets() {
        Map<Item,Integer> stock = new LinkedHashMap<>();
        var sac = mc.player.getInventory();
        for (int i = 0; i < 36; i++) {
            var s = sac.getItem(i);
            if (!s.isEmpty()) stock.merge(s.getItem(),s.getCount(),Integer::sum);
        }
        return stock;
    }
    int n(Item type) { return objets().getOrDefault(type,0); }
    int bois() { return objets().entrySet().stream().filter(e -> PLANCHES.containsKey(e.getKey())).mapToInt(Map.Entry::getValue).sum(); }
    int planches() { return objets().entrySet().stream().filter(e -> PLANCHES.containsValue(e.getKey())).mapToInt(Map.Entry::getValue).sum(); }
    ItemStack slot(int id) { return menu().getSlot(id).getItem(); }
    void clic(int id, int touche, ContainerInput mode) {
        mc.gameMode.handleContainerInput(menu().containerId,id,touche,mode,mc.player);
    }
    int chercher(Item type) {
        for (Slot s : menu().slots)
            if (s.container == mc.player.getInventory() && s.getContainerSlot() < 36
                    && !s.getItem().isEmpty() && s.getItem().getItem() == type) return s.index;
        return -1;
    }
    boolean main(Item type) {
        var sac = mc.player.getInventory();
        if (mc.player.getMainHandItem().getItem() == type) return true;
        int id = chercher(type);
        if (id < 0) return false;
        int index = menu().getSlot(id).getContainerSlot();
        if (index < 9) sac.setSelectedSlot(index);
        else clic(id,sac.getSelectedSlot(),ContainerInput.SWAP);
        return false;
    }
    boolean fermer() {
        if (menu() == mc.player.inventoryMenu && mc.gui.screen() == null) return true;
        mc.player.closeContainer();
        return false;
    }
    void transfert(int source, int cible) {
        if (source < 0 || !menu().getCarried().isEmpty()) throw new IllegalStateException("Ingredient absent");
        clic(source,0,ContainerInput.PICKUP);
        clic(cible,1,ContainerInput.PICKUP);
        if (!menu().getCarried().isEmpty()) clic(source,0,ContainerInput.PICKUP);
    }
    void fabriquer(Item resultat, Item... recette) {
        int largeur = menu() instanceof CraftingMenu ? 3 : 2;
        if (largeur == 2 && menu() != mc.player.inventoryMenu || recette.length > largeur*largeur)
            throw new IllegalStateException("Grille inaccessible");
        if (!menu().getCarried().isEmpty() || !slot(0).isEmpty()) throw new IllegalStateException("Grille occupée");
        attendu = resultat;
        initial = n(resultat);
        delai = 0; pris = false;
        log.accept("Recette " + resultat + " grille " + largeur + "x" + largeur);
        for (int i=0;i<recette.length;i++) {
            Item type = recette[i];
            if (type == null) continue;
            if (type == OAK_PLANKS) type = objets().keySet().stream().filter(PLANCHES::containsValue).findFirst().orElseThrow();
            transfert(chercher(type),i+1);
        }
    }
    boolean enCours() { return attendu != null; }
    void verifier() {
        if (++delai > 70) throw new IllegalStateException("Recette non confirmée " + attendu + " sortie=" + slot(0));
        if (!pris && delai >= 3 && slot(0).getItem() == attendu) {
            clic(0,0,ContainerInput.QUICK_MOVE);
            pris = true;
            delai = 0;
        } else if (pris && delai >= 6 && n(attendu) > initial) {
            log.accept("Inventaire confirmé " + attendu + " x" + n(attendu));
            attendu = null;
        }
    }
    void convertir() {
        Item tronc = objets().keySet().stream().filter(PLANCHES::containsKey).findFirst().orElseThrow();
        fabriquer(PLANCHES.get(tronc),tronc);
    }
    void batons() {
        if (menu() instanceof CraftingMenu) fabriquer(STICK,OAK_PLANKS,null,null,OAK_PLANKS);
        else fabriquer(STICK,OAK_PLANKS,null,OAK_PLANKS);
    }
    void pioche(Item sortie, Item matiere) {
        fabriquer(sortie,matiere,matiere,matiere,null,STICK,null,null,STICK);
    }
}
