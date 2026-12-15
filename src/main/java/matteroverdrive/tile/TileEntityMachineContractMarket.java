package matteroverdrive.tile;

import cpw.mods.fml.relauncher.Side;
import matteroverdrive.MatterOverdrive;
import matteroverdrive.api.inventory.UpgradeTypes;
import matteroverdrive.api.quest.Quest;
import matteroverdrive.api.quest.QuestStack;
import matteroverdrive.data.Inventory;
import matteroverdrive.data.inventory.RemoveOnlySlot;
import matteroverdrive.data.inventory.Slot;
import matteroverdrive.data.inventory.SlotContract;
import matteroverdrive.data.quest.WeightedRandomQuest;
import matteroverdrive.init.MatterOverdriveQuests;
import matteroverdrive.machines.MOTileEntityMachine;
import matteroverdrive.machines.MachineNBTCategory;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.WeightedRandom;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

public class TileEntityMachineContractMarket extends MOTileEntityMachine {
    public static final int QUEST_GENERATE_DELAY_MIN = 20 * 60 * 30;
    public static final int QUEST_GENERATE_DELAY_PER_SLOT = 20 * 60 * 5;
    public static final int CONTRACT_SLOTS = 18;
    private long lastGenerationTime;

    public TileEntityMachineContractMarket() {
        super(0);
        playerSlotsMain = true;
        playerSlotsHotbar = true;
    }

    @Override
    protected void RegisterSlots(Inventory inventory) {
        super.RegisterSlots(inventory);
        inventory.AddSlot(new RemoveOnlySlot(true));
        for (int i = 0; i < CONTRACT_SLOTS; i++) {
            inventory.AddSlot(new SlotContract(false));
        }
    }

    @Override
    public void updateEntity() {
        super.updateEntity();
        if (!worldObj.isRemote) {
            manageContractGeneration();
        }
    }

    protected void manageContractGeneration() {
        if (getRedstoneActive() && getTimeUntilNextQuest() <= 0 && hasFreeContractSlot()) {
            generateContract();
        }
    }

    private boolean hasFreeContractSlot() {
        for (int i = 0; i < inventory.getSizeInventory(); i++) {
            Slot slot = inventory.getSlot(i);
            if (slot instanceof SlotContract && slot.getItem() == null) {
                return true;
            }
        }
        return false;
    }

    private void generateContract() {
        List<WeightedRandom.Item> generationPool = MatterOverdriveQuests.contractGeneration;
        if (generationPool.isEmpty()) {
            return;
        }

        List<WeightedRandom.Item> availableQuestTypes = getAvailableQuestTypes(generationPool);
        List<WeightedRandom.Item> selectionPool = availableQuestTypes.isEmpty() ? generationPool : availableQuestTypes;
        Quest quest = ((WeightedRandomQuest) WeightedRandom.getRandomItem(random, selectionPool)).getQuest();
        QuestStack questStack = MatterOverdrive.questFactory.generateQuestStack(random, quest);

        inventory.addItem(questStack.getContract());
        addGenerationDelay();
        forceSync();
    }

    /**
     * Prefer quest types not already in the market. If every type in the finite
     * pool is present, fall back to the full pool so the remaining contract slots
     * can still be stocked with fresh, independently generated quest stacks.
     */
    private List<WeightedRandom.Item> getAvailableQuestTypes(List<WeightedRandom.Item> generationPool) {
        List<WeightedRandom.Item> availableQuestTypes = new ArrayList<WeightedRandom.Item>();
        for (WeightedRandom.Item weightedQuest : generationPool) {
            Quest candidateQuest = ((WeightedRandomQuest) weightedQuest).getQuest();
            boolean alreadyInMarket = false;
            for (int i = 0; i < inventory.getSizeInventory(); i++) {
                ItemStack itemStack = inventory.getSlot(i).getItem();
                if (itemStack == null || itemStack.getTagCompound() == null) {
                    continue;
                }

                QuestStack existingQuestStack = QuestStack.loadFromNBT(itemStack.getTagCompound());
                // NBT lookup resolves registered quest IDs back to their singleton quest objects.
                if (existingQuestStack != null && existingQuestStack.getQuest() == candidateQuest) {
                    alreadyInMarket = true;
                    break;
                }
            }
            if (!alreadyInMarket) {
                availableQuestTypes.add(weightedQuest);
            }
        }
        return availableQuestTypes;
    }

    public void addGenerationDelay() {
        int freeSlots = getFreeSlots();
        lastGenerationTime = worldObj.getTotalWorldTime() + QUEST_GENERATE_DELAY_MIN + (inventory.getSizeInventory() - freeSlots) * QUEST_GENERATE_DELAY_PER_SLOT;
    }

    @Override
    public void readCustomNBT(NBTTagCompound nbt, EnumSet<MachineNBTCategory> categories) {
        super.readCustomNBT(nbt, categories);
        if (categories.contains(MachineNBTCategory.DATA)) {
            lastGenerationTime = nbt.getLong("LastGenerationTime");
        }
    }

    @Override
    public void writeCustomNBT(NBTTagCompound nbt, EnumSet<MachineNBTCategory> categories, boolean toDisk) {
        super.writeCustomNBT(nbt, categories, toDisk);
        if (categories.contains(MachineNBTCategory.DATA)) {
            nbt.setLong("LastGenerationTime", lastGenerationTime);
        }
    }

    public int getFreeSlots() {
        int freeSlots = 0;
        for (int i = 0; i < inventory.getSizeInventory(); i++) {
            if (inventory.getSlot(i).getItem() == null) {
                freeSlots++;
            }
        }
        return freeSlots;
    }

    public int getTimeUntilNextQuest() {
        return Math.max(0, (int) (lastGenerationTime - worldObj.getTotalWorldTime()));
    }

    @Override
    public String getSound() {
        return null;
    }

    @Override
    public boolean hasSound() {
        return false;
    }

    @Override
    public boolean getServerActive() {
        return false;
    }

    @Override
    public float soundVolume() {
        return 0;
    }

    @Override
    protected void onActiveChange() {

    }

    @Override
    public boolean isAffectedByUpgrade(UpgradeTypes type) {
        return false;
    }

    @Override
    protected void onAwake(Side side) {

    }

    @Override
    public void onAdded(World world, int x, int y, int z) {
        addGenerationDelay();
    }

    @Override
    public void onPlaced(World world, EntityLivingBase entityLiving) {

    }

    @Override
    public void onDestroyed() {

    }
}
