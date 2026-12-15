package matteroverdrive.data.quest.rewards;

import cpw.mods.fml.common.registry.EntityRegistry;
import matteroverdrive.api.quest.IQuestReward;
import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.data.BlockPos;
import matteroverdrive.data.quest.LegacyQuestPosition;
import matteroverdrive.entity.EntityFailedPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

/** Spawns the legacy registered failed pig at the cargo-ship contract position. */
public final class FailedPigQuestReward implements IQuestReward {
    private static final String DIMENSION_TAG = "PosDimension";

    @Override
    public void giveReward(QuestStack questStack, EntityPlayer entityPlayer) {
        if (entityPlayer == null || entityPlayer.worldObj == null || entityPlayer.worldObj.isRemote
                || EntityRegistry.instance().lookupModSpawn(EntityFailedPig.class, true) == null) {
            return;
        }

        World spawnWorld = entityPlayer.worldObj;
        double x = entityPlayer.posX + 0.5D;
        double y = entityPlayer.posY - 2.0D;
        double z = entityPlayer.posZ + 0.5D;
        NBTTagCompound data = questStack == null ? null : questStack.getTagCompound();
        BlockPos position = LegacyQuestPosition.getPositionFromTag(data);
        if (position != null) {
            int dimensionId = data.hasKey(DIMENSION_TAG)
                    ? data.getInteger(DIMENSION_TAG) : entityPlayer.worldObj.provider.dimensionId;
            if (dimensionId == entityPlayer.worldObj.provider.dimensionId) {
                x = position.x + 0.5D;
                y = position.y - 2.0D;
                z = position.z + 0.5D;
            } else {
                WorldServer targetWorld = DimensionManager.getWorld(dimensionId);
                if (targetWorld != null) {
                    spawnWorld = targetWorld;
                    x = position.x + 0.5D;
                    y = position.y - 2.0D;
                    z = position.z + 0.5D;
                }
            }
        }

        EntityFailedPig failedPig = new EntityFailedPig(spawnWorld);
        failedPig.setPosition(x, y, z);
        spawnWorld.spawnEntityInWorld(failedPig);
    }
}
