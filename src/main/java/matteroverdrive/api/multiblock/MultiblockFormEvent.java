package matteroverdrive.api.multiblock;

import cpw.mods.fml.common.eventhandler.Cancelable;
import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraftforge.event.world.BlockEvent;

import java.util.Map;
import java.util.TreeMap;

/**
 * Fired immediately before a Matter Overdrive multiblock is formed.
 *
 * The inherited BlockEvent position and block state identify the controller
 * block that would become the multiblock's main block. Canceling this event
 * prevents formation and leaves the candidate structure untouched.
 */
@Cancelable
public class MultiblockFormEvent extends BlockEvent {
    private final Multiblock multiblock;

    /**
     * @param world world containing the candidate structure
     * @param x controller block x-coordinate
     * @param y controller block y-coordinate
     * @param z controller block z-coordinate
     * @param block block currently at the controller position
     * @param blockMetadata metadata currently at the controller position
     * @param multiblock type of structure that would be formed
     */
    public MultiblockFormEvent(World world, int x, int y, int z, Block block, int blockMetadata,
                               Multiblock multiblock) {
        super(x, y, z, world, block, blockMetadata);
        this.multiblock = multiblock;
    }

    public Multiblock getMultiblock() {
        return multiblock;
    }

    public enum Multiblock {
        PYLON("pylon");

        private static final Map<String, Multiblock> MAP = new TreeMap<String, Multiblock>();

        static {
            for (Multiblock multiblock : values()) {
                MAP.put(multiblock.name, multiblock);
            }
        }

        private final String name;

        Multiblock(String name) {
            this.name = name;
        }

        public static Multiblock getMultiblock(String name) {
            return MAP.get(name);
        }

        public boolean equals(Multiblock multiblock) {
            return this == multiblock;
        }

        public boolean equals(String name) {
            return getName().equals(name);
        }

        public String getName() {
            return name;
        }
    }
}
