package matteroverdrive.api;

/**
 * Inter-mod communication message keys for Matter Overdrive Megadrive.
 * Existing keys and formats are stable; the Inscriber key accepts both the
 * original NBTTagCompound payload and the additive CE-style XML string form.
 *
 * <p>Legacy Inscriber NBT payload:</p>
 * <pre>
 * NBTTagCompound data = new NBTTagCompound();
 * data.setTag("Main", new ItemStack(Items.carrot).writeToNBT(new NBTTagCompound()));
 * data.setTag("Sec", new ItemStack(Items.gold_nugget).writeToNBT(new NBTTagCompound()));
 * data.setTag("Output", new ItemStack(Items.golden_carrot).writeToNBT(new NBTTagCompound()));
 * data.setInteger("Energy", 16000);
 * data.setInteger("Time", 200);
 * FMLInterModComms.sendMessage("mo", IMC.INSCRIBER_RECIPE, data);
 * </pre>
 *
 * <p>CE-style XML payload (item names use registry IDs; the CE
 * {@code matteroverdrive:} namespace is accepted as an alias for legacy
 * {@code mo:}):</p>
 * <pre>
 * String xml = "&lt;recipes&gt;&lt;recipe energy=\"16000\" time=\"200\">"
 *     + "&lt;primary modid=\"minecraft\" name=\"carrot\" meta=\"0\" count=\"1\"/&gt;"
 *     + "&lt;secondary modid=\"minecraft\" name=\"gold_nugget\" meta=\"0\" count=\"1\"/&gt;"
 *     + "&lt;output modid=\"minecraft\" name=\"golden_carrot\" meta=\"0\" count=\"1\"/&gt;"
 *     + "&lt;/recipe&gt;&lt;/recipes&gt;";
 * FMLInterModComms.sendMessage("mo", IMC.INSCRIBER_RECIPE, xml);
 * </pre>
 */
public interface IMC {
    String MATTER_REGISTRY_BLACKLIST = "registry:blacklist:add";
    String MATTER_REGISTRY_BLACKLIST_MOD = "registry:blacklist:mod:add";
    String MATTER_REGISTER = "registry:matter:add";
    String INSCRIBER_RECIPE = "registry:inscriber:recipe:add";
}
