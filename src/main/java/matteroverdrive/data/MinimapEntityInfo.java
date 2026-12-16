package matteroverdrive.data;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

/**
 * Legacy-compatible minimap marker. Keep the original field visibility and
 * boolean/int wire order while safely handling a missing viewer.
 */
public class MinimapEntityInfo {
    boolean isAttacking;
    int entityID;

    public MinimapEntityInfo() {
    }

    public MinimapEntityInfo(EntityLivingBase entityLivingBase, EntityPlayer player) {
        if (entityLivingBase instanceof EntityLiving && ((EntityLiving) entityLivingBase).getAttackTarget() != null) {
            isAttacking = player != null && player.equals(((EntityLiving) entityLivingBase).getAttackTarget());
        }

        entityID = entityLivingBase.getEntityId();
    }

    public MinimapEntityInfo writeToBuffer(ByteBuf buf) {
        buf.writeBoolean(isAttacking);
        buf.writeInt(entityID);
        return this;
    }

    public MinimapEntityInfo readFromBuffer(ByteBuf buf) {
        isAttacking = buf.readBoolean();
        entityID = buf.readInt();
        return this;
    }

    public static boolean hasInfo(EntityLivingBase entityLivingBase, EntityPlayer player) {
        return entityLivingBase instanceof EntityLiving
                && ((EntityLiving) entityLivingBase).getAttackTarget() != null
                && player != null
                && player.equals(((EntityLiving) entityLivingBase).getAttackTarget());
    }

    public int getEntityID() {
        return entityID;
    }

    public void setEntityID(int entityID) {
        this.entityID = entityID;
    }

    public boolean isAttacking() {
        return isAttacking;
    }

    public void setIsAttacking(boolean isAttacking) {
        this.isAttacking = isAttacking;
    }
}
