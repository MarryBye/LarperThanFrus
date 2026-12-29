package com.larper.wod;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.play.server.S1FPacketSetExperience;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.DimensionManager;

/**
 * Where a player was before the campaign, one file per player in the world folder. The file is written before the
 * player is moved and deleted only after the return has been saved, so a crash at any point strands nobody.
 * The inventory is never touched: it stays with the body.
 */
public final class Home {

    private static File file(EntityPlayerMP p) {
        return new File(new File(DimensionManager.getCurrentSaveRootDirectory(), "wod_players"), p.getUniqueID() + ".dat");
    }

    public static boolean exists(EntityPlayerMP p) {
        return file(p).isFile();
    }

    public static void save(EntityPlayerMP p) throws IOException {
        NBTTagCompound t = new NBTTagCompound();
        p.writeToNBT(t);
        t.removeTag("Inventory");
        t.removeTag("EnderItems");
        t.setInteger("wodGameType", p.theItemInWorldManager.getGameType()
            .getID());
        File f = file(p), tmp = new File(f.getPath() + ".tmp");
        f.getParentFile()
            .mkdirs();
        try (FileOutputStream o = new FileOutputStream(tmp)) {
            CompressedStreamTools.writeCompressed(t, o);
        }
        Files.move(tmp.toPath(), f.toPath(), StandardCopyOption.REPLACE_EXISTING);
    }

    public static void restore(EntityPlayerMP p) throws IOException {
        File f = file(p);
        NBTTagCompound t = new NBTTagCompound();
        boolean known = f.isFile();
        if (known) try (FileInputStream in = new FileInputStream(f)) {
            t = CompressedStreamTools.readCompressed(in);
        }
        p.closeScreen();
        p.mountEntity(null);
        int dim = t.getInteger("Dimension");
        NBTTagList pos = t.getTagList("Pos", 6), rot = t.getTagList("Rotation", 5);
        double x = pos.func_150309_d(0), y = pos.func_150309_d(1), z = pos.func_150309_d(2);
        if (!known || dim == Wod.dim || MinecraftServer.getServer()
            .worldServerForDimension(dim) == null) {
            dim = 0;
            ChunkCoordinates c = DimensionManager.getWorld(0)
                .getSpawnPoint();
            x = c.posX + 0.5;
            y = DimensionManager.getWorld(0)
                .getTopSolidOrLiquidBlock(c.posX, c.posZ) + 0.1;
            z = c.posZ + 0.5;
        }
        teleport(p, dim, x, y, z, rot.func_150308_e(0), rot.func_150308_e(1));
        p.fallDistance = 0;
        if (!known) return;
        p.theItemInWorldManager.setGameType(WorldSettings.GameType.ADVENTURE); // so that the next call always resets
        p.setGameType(WorldSettings.GameType.getByID(t.getInteger("wodGameType")));
        p.capabilities.readCapabilitiesFromNBT(t);
        p.getFoodStats()
            .readNBT(t);
        p.experience = t.getFloat("XpP");
        p.experienceLevel = t.getInteger("XpLevel");
        p.experienceTotal = t.getInteger("XpTotal");
        p.clearActivePotions();
        NBTTagList fx = t.getTagList("ActiveEffects", 10);
        for (int i = 0; i < fx.tagCount(); i++) {
            PotionEffect e = PotionEffect.readCustomPotionEffectFromNBT(fx.getCompoundTagAt(i));
            if (e != null) p.addPotionEffect(e);
        }
        if (t.hasKey("HealF", 99)) p.setHealth(Math.max(1F, t.getFloat("HealF")));
        p.setAir(t.getShort("Air"));
        p.sendPlayerAbilities();
        p.playerNetServerHandler.sendPacket(new S1FPacketSetExperience(p.experience, p.experienceTotal, p.experienceLevel));
        p.sendContainerToPlayer(p.inventoryContainer);
        MinecraftServer.getServer()
            .getConfigurationManager()
            .saveAllPlayerData();
        Files.delete(f.toPath());
    }

    /** Safe between any two dimensions, the End included. */
    public static void teleport(EntityPlayerMP p, int dim, double x, double y, double z, float yaw, float pitch) {
        if (p.dimension != dim) {
            boolean fromEnd = p.dimension == 1;
            WorldServer to = MinecraftServer.getServer()
                .worldServerForDimension(dim);
            to.theChunkProviderServer.loadChunk((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4);
            MinecraftServer.getServer()
                .getConfigurationManager()
                .transferPlayerToDimension(p, dim, new Teleporter(to) {

                    @Override
                    public void placeInPortal(Entity e, double a, double b, double c, float f) {
                        e.setLocationAndAngles(x, y, z, yaw, pitch);
                        e.motionX = e.motionY = e.motionZ = 0;
                    }

                    @Override
                    public boolean placeInExistingPortal(Entity e, double a, double b, double c, float f) {
                        return true;
                    }

                    @Override
                    public boolean makePortal(Entity e) {
                        return true;
                    }

                    @Override
                    public void removeStalePortalLocations(long t) {}
                });
            // vanilla does not add a player who leaves the End to the new world
            if (fromEnd && !to.playerEntities.contains(p)) {
                p.setLocationAndAngles(x, y, z, yaw, pitch);
                to.spawnEntityInWorld(p);
                to.updateEntityWithOptionalForce(p, false);
            }
        }
        p.playerNetServerHandler.setPlayerLocation(x, y, z, yaw, pitch);
    }
}
