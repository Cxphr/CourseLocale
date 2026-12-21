package fr.course;

import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.*;
import static net.minecraft.world.level.block.Blocks.*;

// Ce fichier n'est jamais compilé dans le mod de survie. Un projet jetable est créé
// pour ce seul test, dans un dossier et avec une propriété JVM différents.
final class PortailTest {
    private static final boolean ENTERRE=false;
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
            for(int x=-10;x<=10;x++) for(int z=-12;z<=10;z++) for(int y=-2;y<=6;y++)
                niveau.setBlock(centre.offset(x,y,z),(y<0?STONE:AIR).defaultBlockState(),3,512);
            if (ENTERRE) {
                for(int x=-10;x<=10;x++) for(int z=-12;z<=10;z++) for(int y=-8;y<=-3;y++) {
                    boolean poche=Math.abs(x)<=7 && z>=-10 && z<=-2 && y>=-6 && y<=-4;
                    niveau.setBlock(centre.offset(x,y,z),(poche?AIR:STONE).defaultBlockState(),3,512);
                }
            }
            for(int x=-3;x<=3;x++) for(int z=-7;z<=-5;z++)
                niveau.setBlock(centre.offset(x,ENTERRE?-7:-1,z),LAVA.defaultBlockState(),3,512);
            niveau.setBlock(centre.offset(-2,-1,1),WATER.defaultBlockState(),3,512);
            joueur.addItem(new ItemStack(Items.BUCKET,2));
            joueur.addItem(new ItemStack(Items.COBBLESTONE,40));
            joueur.addItem(new ItemStack(Items.STONE_PICKAXE));
            joueur.addItem(new ItemStack(Items.FLINT_AND_STEEL));
        },serveur);
    }
}
