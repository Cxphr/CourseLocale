package fr.course;

import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import static net.minecraft.world.item.Items.*;

// Source compilée exclusivement par tests/dragon/Essai.ps1 dans un projet jetable.
final class DragonTest {
    static CompletableFuture<Void> preparer(Minecraft mc) {
        var s=mc.getSingleplayerServer();
        if (!"fixture-dragon".equals(System.getProperty("course.profil")) || s==null || s.isPublished()
                || !mc.gameDirectory.toPath().toAbsolutePath().normalize().endsWith("Fixture-Dragon"))
            throw new IllegalStateException("Profil de test requis");
        var id=mc.player.getUUID();
        return CompletableFuture.runAsync(()->{
            if (s.isPublished() || !s.getWorldData().getLevelName().startsWith("DRAGON-"))
                throw new IllegalStateException("Test refusé");
            var p=s.getPlayerList().getPlayer(id);
            var monde=s.overworld();
            if (p==null || p.level()!=monde || !p.getInventory().isEmpty()) throw new IllegalStateException("Joueur de test invalide");
            var ench=monde.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            var arc=new ItemStack(BOW);
            arc.enchant(ench.getOrThrow(Enchantments.POWER),5);
            arc.enchant(ench.getOrThrow(Enchantments.INFINITY),1);
            var lame=new ItemStack(NETHERITE_SWORD);
            lame.enchant(ench.getOrThrow(Enchantments.SHARPNESS),5);
            p.addItem(arc); p.addItem(lame); p.addItem(new ItemStack(ARROW,64));
            p.addItem(new ItemStack(STONE_PICKAXE)); p.addItem(new ItemStack(COBBLESTONE,64));
            p.addItem(new ItemStack(ENDER_PEARL,6)); p.addItem(new ItemStack(GOLDEN_APPLE,16));
            p.addItem(new ItemStack(COOKED_BEEF,16)); p.addItem(new ItemStack(WATER_BUCKET));
            var pieces=java.util.Map.of(EquipmentSlot.HEAD,NETHERITE_HELMET,EquipmentSlot.CHEST,NETHERITE_CHESTPLATE,
                    EquipmentSlot.LEGS,NETHERITE_LEGGINGS,EquipmentSlot.FEET,NETHERITE_BOOTS);
            pieces.forEach((slot,objet)->{
                var piece=new ItemStack(objet);
                piece.enchant(ench.getOrThrow(Enchantments.PROTECTION),4);
                if (slot==EquipmentSlot.FEET) piece.enchant(ench.getOrThrow(Enchantments.FEATHER_FALLING),4);
                p.setItemSlot(slot,piece);
            });
            p.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(TOTEM_OF_UNDYING));
            // Une seule modification du terrain, dans le monde de départ. Le jeu gère la traversée.
            monde.setBlock(p.blockPosition(),Blocks.END_PORTAL.defaultBlockState(),3,512);
        },s);
    }
}
