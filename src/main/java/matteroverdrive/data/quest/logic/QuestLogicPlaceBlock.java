package matteroverdrive.data.quest.logic;

import cpw.mods.fml.common.eventhandler.Event;
import matteroverdrive.api.quest.IQuestReward;
import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.data.BlockPos;
import matteroverdrive.data.quest.LegacyQuestPosition;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Vec3;
import net.minecraftforge.event.world.BlockEvent;

import java.util.List;
import java.util.Random;

/**
 * Legacy Forge 1.7.10 implementation of CE's placed-block counter objective.
 * Existing constructors and NBT fields are retained for saved quests.
 */
public class QuestLogicPlaceBlock extends QuestLogicBlock {
    private int radius;
    String namePattern;
    int minBlockPlace;
    int maxBlockPlace;

    public QuestLogicPlaceBlock(int radius, ItemStack blockStack) {
        this(radius, blockStack, 1, 1);
    }

    public QuestLogicPlaceBlock(int radius, ItemStack blockStack, int minBlockPlace, int maxBlockPlace) {
        super(blockStack);
        this.radius = radius;
        this.minBlockPlace = minBlockPlace;
        this.maxBlockPlace = maxBlockPlace;
    }

    public QuestLogicPlaceBlock(int radius, Block block) {
        this(radius, block, -1, 1, 1);
    }

    public QuestLogicPlaceBlock(int radius, Block block, int blockMetadata) {
        this(radius, block, blockMetadata, 1, 1);
    }

    public QuestLogicPlaceBlock(int radius, Block block, int blockMetadata, int minBlockPlace, int maxBlockPlace) {
        super(block, blockMetadata);
        this.radius = radius;
        this.minBlockPlace = minBlockPlace;
        this.maxBlockPlace = maxBlockPlace;
    }

    @Override
    public String modifyInfo(QuestStack questStack, String info) {
        return info;
    }

    @Override
    public boolean isObjectiveCompleted(QuestStack questStack, EntityPlayer entityPlayer, int objectiveIndex) {
        return getBlockPlaced(questStack) >= getMaxBlockPlace(questStack);
    }

    @Override
    public String modifyObjective(QuestStack questStack, EntityPlayer entityPlayer, String objective,
                                  int objectiveIndex) {
        objective = replaceBlockNameInText(objective);
        BlockPos pos = getPos(questStack);
        if (pos != null) {
            double distance = Vec3.createVectorHelper(Math.floor(entityPlayer.posX), Math.floor(entityPlayer.posY),
                    Math.floor(entityPlayer.posZ)).distanceTo(Vec3.createVectorHelper(pos.x, pos.y, pos.z));
            objective = objective.replace("$distance",
                    Integer.toString((int) Math.max(distance - radius, 0)) + " blocks");
        } else {
            objective = objective.replace("$distance", "0 blocks");
        }
        return objective;
    }

    @Override
    public void initQuestStack(Random random, QuestStack questStack) {
        setMaxBlockPlace(questStack, random(random, minBlockPlace, maxBlockPlace));
    }

    @Override
    public boolean onEvent(QuestStack questStack, Event event, EntityPlayer entityPlayer) {
        if (!(event instanceof BlockEvent.PlaceEvent)) {
            return false;
        }

        BlockEvent.PlaceEvent placeEvent = (BlockEvent.PlaceEvent) event;
        boolean sameBlock = false;
        if (blockStack != null && placeEvent.itemInHand != null) {
            sameBlock = areBlockStackTheSame(placeEvent.itemInHand);
        } else if (areBlocksTheSame(placeEvent.block, placeEvent.blockMetadata)) {
            sameBlock = namePattern == null || placeEvent.itemInHand == null
                    || placeEvent.itemInHand.getDisplayName().matches(namePattern);
        }
        if (!sameBlock) {
            return false;
        }

        BlockPos target = getPos(questStack);
        if (target != null) {
            double distance = Vec3.createVectorHelper(placeEvent.x, placeEvent.y, placeEvent.z)
                    .distanceTo(Vec3.createVectorHelper(target.x, target.y, target.z));
            if (distance > radius) {
                return false;
            }
        }

        int placed = getBlockPlaced(questStack);
        int maximum = getMaxBlockPlace(questStack);
        if (placed >= maximum) {
            return false;
        }

        setBlockPlaced(questStack, placed + 1);
        if (autoComplete && isObjectiveCompleted(questStack, entityPlayer, 0)) {
            questStack.markComplited(entityPlayer, false);
        }
        return true;
    }

    @Override
    public void onTaken(QuestStack questStack, EntityPlayer entityPlayer) {
    }

    @Override
    public void onCompleted(QuestStack questStack, EntityPlayer entityPlayer) {
    }

    @Override
    public void modifyRewards(QuestStack questStack, EntityPlayer entityPlayer, List<IQuestReward> rewards) {
    }

    protected void setBlockPlaced(QuestStack questStack, int placed) {
        initTag(questStack);
        getTag(questStack).setShort("Placed", (short) placed);
    }

    protected int getBlockPlaced(QuestStack questStack) {
        return hasTag(questStack) ? getTag(questStack).getShort("Placed") : 0;
    }

    protected void setMaxBlockPlace(QuestStack questStack, int maxBlockPlace) {
        initTag(questStack);
        getTag(questStack).setShort("MaxPlaced", (short) maxBlockPlace);
    }

    protected int getMaxBlockPlace(QuestStack questStack) {
        return hasTag(questStack) ? getTag(questStack).getShort("MaxPlaced") : 0;
    }

    protected BlockPos getPos(QuestStack questStack) {
        return LegacyQuestPosition.getPosition(questStack);
    }

    public void setNamePattern(String namePattern) {
        this.namePattern = namePattern;
    }
}
