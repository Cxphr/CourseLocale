package fr.course;

import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import static net.minecraft.world.level.block.Blocks.*;

// Ce fichier n'est jamais compilé dans le mod de survie. Un projet jetable est créé
// pour ce seul test, dans un dossier et avec une propriété JVM différents.
final class PortailTest {
    static CompletableFuture<Void> preparer(Minecraft mc) {
        var serveur=mc.getSingleplayerServer();
        if (!"fixture-portail".equals(System.getProperty("course.profil")) || serveur==null || serveur.isPublished()
                || !mc.gameDirectory.toPath().toAbsolutePath().normalize().endsWith("Fixture-Portail"))
            throw new IllegalStateException("Profil de test requis");
        var id=mc.player.getUUID();
        return CompletableFuture.runAsync(()->{
            if (serveur.isPublished() || !serveur.getWorldData().getLevelName().startsWith("FIXTURE-"))
                throw new IllegalStateException("Test refusé");
            var joueur=serveur.getPlayerList().getPlayer(id);
            if (joueur==null || !joueur.getInventory().isEmpty()) throw new IllegalStateException("Départ de test invalide");
            var niveau=serveur.overworld();
            var centre=joueur.blockPosition().immutable();
            for(int x=-5;x<=5;x++) for(int z=-6;z<=4;z++) for(int y=-1;y<=5;y++)
                niveau.setBlock(centre.offset(x,y,z),(y<0?STONE:AIR).defaultBlockState(),3,512);
            var base=centre.offset(-1,-1,-3);
            for (var c:new Cadre(2,3).bord()) {
                if (c.x()==3 && c.y()==2) continue;
                niveau.setBlock(base.offset(c.x(),c.y(),0),OBSIDIAN.defaultBlockState(),3,512);
            }
            BlockPos coffre=centre.offset(-2,0,-1);
            niveau.setBlock(coffre,CHEST.defaultBlockState(),3,512);
            ((ChestBlockEntity)niveau.getBlockEntity(coffre)).setItem(0,new ItemStack(Items.OBSIDIAN,1));
            joueur.addItem(new ItemStack(Items.FLINT_AND_STEEL));
        },serveur);
    }
}
