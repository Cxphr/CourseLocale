package fr.course;

import java.util.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Lecture seule du cache client. getChunkNow retourne null pour un chunk absent. */
final class Prospection {
    private Prospection() {}
    static List<BlockPos> sources(ClientLevel monde,BlockPos centre,Block liquide,int rayon,int minY,int maxY) {
        return chercher(monde,centre,liquide,rayon,minY,maxY,true);
    }
    static List<BlockPos> blocs(ClientLevel monde,BlockPos centre,Block bloc,int rayon,int minY,int maxY) {
        return chercher(monde,centre,bloc,rayon,minY,maxY,false);
    }
    private static List<BlockPos> chercher(ClientLevel monde,BlockPos centre,Block cible,int rayon,int minY,int maxY,boolean liquide) {
        var resultat=new ArrayList<BlockPos>();
        for(int cx=(centre.getX()-rayon)>>4;cx<=((centre.getX()+rayon)>>4);cx++) {
            for(int cz=(centre.getZ()-rayon)>>4;cz<=((centre.getZ()+rayon)>>4);cz++) {
                var chunk=monde.getChunkSource().getChunkNow(cx,cz);
                if(chunk==null) continue;
                var sections=chunk.getSections();
                for(int i=sections.length-1;i>=0;i--) {
                    int bas=chunk.getSectionYFromSectionIndex(i)*16;
                    var section=sections[i];
                    if(bas>maxY || bas+15<minY || !section.maybeHas(s->s.getBlock()==cible)) continue;
                    for(int y=Math.min(15,maxY-bas);y>=Math.max(0,minY-bas);y--) {
                        for(int z=0;z<16;z++) for(int x=0;x<16;x++) {
                            var etat=section.getBlockState(x,y,z);
                            if(etat.getBlock()!=cible || (liquide && !etat.getFluidState().isSource())) continue;
                            var p=new BlockPos(16*cx+x,bas+y,16*cz+z);
                            if(Math.abs(p.getX()-centre.getX())>rayon || Math.abs(p.getZ()-centre.getZ())>rayon) continue;
                            if(liquide && !chunk.getBlockState(p.above()).isAir()) continue;
                            if(!liquide || cible==Blocks.LAVA || monde.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,p)<=p.getY()+1)
                                resultat.add(p);
                        }
                    }
                }
            }
        }
        resultat.sort(Comparator.comparingDouble(centre::distSqr));
        return resultat;
    }
}
