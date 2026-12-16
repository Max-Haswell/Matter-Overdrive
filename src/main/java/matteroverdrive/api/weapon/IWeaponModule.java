package matteroverdrive.api.weapon;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/**
 * Used by weapon modules. The legacy integer stat method remains the required
 * implementation point so existing 1.7.10 modules retain their binary and
 * source contracts.
 */
public interface IWeaponModule {
    /**
     * Shows the slot type the module can go into.
     *
     * @param module the module stack.
     * @return the slot type the module can go into.
     */
    int getSlot(ItemStack module);

    /**
     * Gets the module's model path.
     *
     * @return the path of the model resource file.
     */
    String getModelPath();

    /**
     * Gets the texture location for the module's model.
     *
     * @param module the module.
     * @return the location of the module's model texture.
     */
    ResourceLocation getModelTexture(ItemStack module);

    /**
     * Gets the name of the object inside the model.
     *
     * @param module the module.
     * @return the name of the object in the model.
     */
    String getModelName(ItemStack module);

    /**
     * Legacy 1.7.10 weapon-stat hook. Keep this descriptor for existing modules.
     *
     * @param statID the legacy stat type ID.
     * @param module the module stack.
     * @param weapon the weapon stack.
     * @param originalStat the original stat value.
     * @return the modified stat value.
     */
    float modifyWeaponStat(int statID, ItemStack module, ItemStack weapon, float originalStat);

    /**
     * CE-compatible typed stat hook. It delegates to the original legacy method
     * when a typed stat has a 1.7.10 equivalent; unknown custom stats are left
     * unchanged rather than being sent through an arbitrary integer ID.
     */
    default float modifyWeaponStat(IWeaponStat statID, ItemStack module, ItemStack weapon, float originalStat) {
        int legacyStatID = WeaponStats.getLegacyStatId(statID);
        return legacyStatID < 0 ? originalStat : modifyWeaponStat(legacyStatID, module, weapon, originalStat);
    }
}
