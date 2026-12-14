package matteroverdrive.data;

import net.minecraft.item.ItemStack;
import net.minecraft.util.WeightedRandom;

public class WeightedRandomItemStack extends WeightedRandom.Item {
    private final ItemStack stack;

    public WeightedRandomItemStack(ItemStack stack) {
        this(stack, 100);
    }

    public WeightedRandomItemStack(ItemStack stack, int weight) {
        super(weight);
        this.stack = stack;
    }

    public ItemStack getStack() {
        // ItemStack.isEmpty() is not available on the 1.7.10 API. Treat the
        // legacy null/invalid/zero-size forms as the equivalent empty stack.
        if (stack == null || stack.stackSize <= 0 || stack.getItem() == null) {
            return null;
        }
        return stack.copy();
    }
}
