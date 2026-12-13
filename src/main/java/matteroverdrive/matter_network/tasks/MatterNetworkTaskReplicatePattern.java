package matteroverdrive.matter_network.tasks;

import matteroverdrive.api.network.IMatterNetworkConnection;
import matteroverdrive.api.network.MatterNetworkTask;
import matteroverdrive.data.ItemPattern;
import matteroverdrive.util.MatterHelper;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/** A queued request to replicate a pattern a fixed number of times. */
public class MatterNetworkTaskReplicatePattern extends MatterNetworkTask {
    private static final String AMOUNT_TAG = "amount";

    // Keep the legacy package-visible field for existing task extensions.
    ItemPattern pattern;
    private int amount;

    public MatterNetworkTaskReplicatePattern() {
        super();
        pattern = new ItemPattern();
    }

    public MatterNetworkTaskReplicatePattern(IMatterNetworkConnection sender, short itemID, short itemMetadata, byte amount) {
        super(sender);
        pattern = new ItemPattern(itemID, itemMetadata);
        setAmount(amount);
    }

    /** Legacy constructor: the 1.7.10 ItemPattern count doubles as the request amount. */
    public MatterNetworkTaskReplicatePattern(IMatterNetworkConnection sender, ItemPattern pattern) {
        this(sender, pattern, pattern == null ? 0 : pattern.getCount());
    }

    /** CE-style request amount, mirrored to ItemPattern.count for the legacy replicator binary. */
    public MatterNetworkTaskReplicatePattern(IMatterNetworkConnection sender, ItemPattern pattern, int amount) {
        super(sender);
        this.pattern = pattern == null ? new ItemPattern() : pattern.copy();
        setAmount(amount);
    }

    @Override
    protected void init() {
        setUnlocalizedName("replicate_pattern");
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        if (compound != null) {
            pattern.readFromNBT(compound.getCompoundTag("Pattern"));
            if (compound.hasKey(AMOUNT_TAG)) {
                setAmount(compound.getShort(AMOUNT_TAG));
            } else {
                // Existing 1.7.10 saves kept the request count inside ItemPattern.
                setAmount(pattern.getCount());
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        if (compound != null) {
            compound.setShort(AMOUNT_TAG, (short) getAmount());
            NBTTagCompound patternTag = new NBTTagCompound();
            pattern.writeToNBT(patternTag);
            compound.setTag("Pattern", patternTag);
        }
    }

    @Override
    public String getName() {
        return String.format("[%s] %s", getAmount(), pattern.getDisplayName());
    }

    public ItemPattern getPattern() {
        return pattern;
    }

    public int getAmount() {
        // Legacy code decrements ItemPattern.count directly after each successful item.
        // Treat that change as authoritative so CE-style callers, names and saves stay current.
        if (pattern != null && pattern.getCount() != amount) {
            amount = Math.max(0, Math.min(Short.MAX_VALUE, pattern.getCount()));
        }
        return amount;
    }

    public void setAmount(int amount) {
        // The CE task serializes this as a short; retain a bounded, non-negative value.
        this.amount = Math.max(0, Math.min(Short.MAX_VALUE, amount));
        // The 1.7.10 replicator is supplied by the base JAR and still reads/mutates
        // ItemPattern.count directly, so keep both representations synchronized.
        pattern.setCount(this.amount);
    }

    public boolean isValid(World world) {
        if (!super.isValid(world)) {
            return false;
        }
        return MatterHelper.getMatterAmountFromItem(pattern.toItemStack(false)) > 0;
    }
}
