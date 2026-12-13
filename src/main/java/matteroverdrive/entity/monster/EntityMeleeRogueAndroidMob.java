package matteroverdrive.entity.monster;

import matteroverdrive.MatterOverdrive;
import matteroverdrive.entity.ai.AndroidTargetSelector;
import matteroverdrive.entity.ai.EntityAIAndroidAttackOnCollide;
import matteroverdrive.entity.ai.EntityAIMoveAlongPath;
import matteroverdrive.util.AndroidPartsFactory;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.*;
import net.minecraft.world.World;

public class EntityMeleeRogueAndroidMob extends EntityRogueAndroidMob {
    public EntityMeleeRogueAndroidMob(World world) {
        super(world);
        this.tasks.addTask(1, new EntityAISwimming(this));
        this.tasks.addTask(2, new EntityAIAndroidAttackOnCollide(this, EntityLivingBase.class, 1.0D, false));
        this.tasks.addTask(3, new EntityAIMoveAlongPath(this, 1.0D));
        this.tasks.addTask(4, new EntityAIWander(this, 1.0D));
        this.tasks.addTask(5, new EntityAIWatchClosest(this, EntityLivingBase.class, 8.0F));
        this.tasks.addTask(5, new EntityAILookIdle(this));

        this.targetTasks.addTask(1, new EntityAIHurtByTarget(this, false));
        this.targetTasks.addTask(2, new EntityAINearestAttackableTarget(this, EntityLivingBase.class, 0, false, true, new AndroidTargetSelector(this)));

        updateAttackDamage();
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(64.0D);
        this.getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.3D);
        this.getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(24);
    }

    @Override
    public void setAndroidLevel(int level) {
        super.setAndroidLevel(level);
        updateAttackDamage();
    }

    @Override
    public void setLegendary(boolean legendary) {
        super.setLegendary(legendary);
        updateAttackDamage();
    }

    private void updateAttackDamage() {
        double damage = getIsLegendary() ? 8.0D : 4.0D + getAndroidLevel();
        this.getEntityAttribute(SharedMonsterAttributes.attackDamage).setBaseValue(damage);
    }

    @Override
    protected void dropFewItems(boolean hit, int looting) {
        if (EntityRogueAndroid.dropItems && recentlyHit > 0) {
            float lootingModifier = (Math.min(looting, 10) / 10f);
            if (rand.nextFloat() < (0.1f + lootingModifier) || getIsLegendary()) {

                this.entityDropItem(MatterOverdrive.androidPartsFactory.generateRandomDecoratedPart(new AndroidPartsFactory.AndroidPartFactoryContext(androidLevel, this, getIsLegendary())), 0.0F);
            }
        }
    }

    @Override
    public IEntityLivingData onSpawnWithEgg(IEntityLivingData entityLivingData) {
        entityLivingData = super.onSpawnWithEgg(entityLivingData);
        this.addRandomArmor();
        this.enchantEquipment();
        return entityLivingData;
    }
}
