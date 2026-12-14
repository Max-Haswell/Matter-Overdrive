package matteroverdrive.data.quest.logic;

import matteroverdrive.api.quest.QuestStack;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;

import java.util.Random;

/**
 * CE farm-animal targets with the original 1.7.10 KillType slots kept intact.
 * Saved contracts used 0=chicken, 1=cow, and 2=cow; new contracts choose one
 * of four unique animals through the appended slots instead of weighting cows twice.
 */
public class QuestLogicSacrifice extends QuestLogicKillCreature {
    private static final int[] NEW_TARGET_TYPES = {3, 1, 4, 0};

    public QuestLogicSacrifice(int minKillCount, int maxKillCount, int xpPerKill) {
        super(new Class[]{
                EntityChicken.class,
                EntityCow.class,
                EntityCow.class,
                EntityPig.class,
                EntitySheep.class
        }, minKillCount, maxKillCount, xpPerKill);
    }

    @Override
    public void initQuestStack(Random random, QuestStack questStack) {
        initTag(questStack);
        getTag(questStack).setInteger("MaxKillCount", random(random, minKillCount, maxKillCount));
        getTag(questStack).setByte("KillType", (byte) NEW_TARGET_TYPES[random.nextInt(NEW_TARGET_TYPES.length)]);
    }
}
