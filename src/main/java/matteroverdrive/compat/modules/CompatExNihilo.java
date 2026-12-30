package matteroverdrive.compat.modules;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import matteroverdrive.compat.Compat;
import matteroverdrive.init.MatterOverdriveItems;
import matteroverdrive.util.MOLog;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * Compatibility for Ex Nihilo
 */
@Compat("exnihilo")
public class CompatExNihilo {

    private static Method registerSieve;

    @Compat.Init
    @SuppressWarnings("unchecked")
    public static void init(FMLInitializationEvent event) {
//		Create Method
        try {
            Class sieveRegistry = Class.forName("exnihilo.registries.SieveRegistry");
//			registerSieve(Block source, Item output, int outputMeta, int rarity)
            registerSieve = sieveRegistry.getMethod("register", Block.class, Item.class, int.class, int.class);
        } catch (ClassNotFoundException e) {
            MOLog.error("The Ex Nihilo sieve registry class could not be found.", e);
            return;
        } catch (NoSuchMethodException e) {
            MOLog.error("The register method of the Ex Nihilo sieve registry did not exist.", e);
            return;
        }

//		Register Sieve Rewards
//		Percent = 100 / rarity
        register(Blocks.gravel, MatterOverdriveItems.dilithium_crystal, 0, 50); // 2%
        register(Blocks.gravel, MatterOverdriveItems.tritanium_dust, 0, 25); // 4%
    }

    private static void register(Block source, Item output, int outputMeta, int rarity) {
        if (registerSieve == null) {
            return;
        }
        try {
            registerSieve.invoke(null, source, output, outputMeta, rarity);
        } catch (InvocationTargetException e) {
            MOLog.error("There was a problem invoking the register method of the Ex Nihilo sieve registry.", e);
        } catch (IllegalAccessException e) {
            MOLog.error("There was a problem accessing the register method of the Ex Nihilo sieve registry.", e);
        }
    }

}
