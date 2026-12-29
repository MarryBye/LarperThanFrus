package com.larper.wod;

import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManagerHell;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;

/** An empty dimension with one plate of bedrock: the bodies wait here while their owners sit at the table. */
public class Nowhere extends WorldProvider {

    @Override
    protected void registerWorldChunkManager() {
        worldChunkMgr = new WorldChunkManagerHell(BiomeGenBase.sky, 0F);
        hasNoSky = true;
        dimensionId = Wod.dim;
    }

    @Override
    public IChunkProvider createChunkGenerator() {
        return new Chunks(worldObj);
    }

    @Override
    public String getDimensionName() {
        return "World of Darkness";
    }

    @Override
    public boolean isSurfaceWorld() {
        return false;
    }

    @Override
    public boolean canRespawnHere() {
        return false;
    }

    @Override
    public int getRespawnDimension(EntityPlayerMP p) {
        return 0;
    }

    @Override
    public float calculateCelestialAngle(long t, float f) {
        return 0.5F;
    }

    @Override
    public ChunkCoordinates getSpawnPoint() {
        return new ChunkCoordinates(8, 65, 8);
    }

    @Override
    public void updateWeather() {}

    private static class Chunks implements IChunkProvider {

        private final World world;

        Chunks(World w) {
            world = w;
        }

        @Override
        public Chunk provideChunk(int cx, int cz) {
            Block[] b = new Block[65536];
            if (cx == 0 && cz == 0) for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) b[x << 12 | z << 8 | 63] = Blocks.bedrock;
            Chunk c = new Chunk(world, b, new byte[65536], cx, cz);
            c.generateSkylightMap();
            return c;
        }

        @Override
        public Chunk loadChunk(int x, int z) {
            return provideChunk(x, z);
        }

        @Override
        public boolean chunkExists(int x, int z) {
            return true;
        }

        @Override
        public void populate(IChunkProvider p, int x, int z) {}

        @Override
        public boolean saveChunks(boolean all, IProgressUpdate p) {
            return true;
        }

        @Override
        public boolean unloadQueuedChunks() {
            return false;
        }

        @Override
        public boolean canSave() {
            return false;
        }

        @Override
        public String makeString() {
            return "Nowhere";
        }

        @Override
        public List getPossibleCreatures(EnumCreatureType t, int x, int y, int z) {
            return Collections.emptyList();
        }

        @Override
        public ChunkPosition func_147416_a(World w, String s, int x, int y, int z) {
            return null;
        }

        @Override
        public int getLoadedChunkCount() {
            return 0;
        }

        @Override
        public void recreateStructures(int x, int z) {}

        @Override
        public void saveExtraData() {}
    }
}
