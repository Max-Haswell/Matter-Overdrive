package matteroverdrive.multiblock;

public interface IMultiBlockTile {
    boolean canJoinMultiBlockStructure(IMultiBlockTileStructure structure);

    /**
     * Legacy hook retained for already-compiled 1.7.10 integrations.
     */
    boolean isMultiblockInvalid();

    /**
     * CE-compatible invalidity query. The default preserves the legacy
     * implementor contract while allowing the structure manager to use the
     * renamed hook.
     */
    default boolean isTileInvalid() {
        return isMultiblockInvalid();
    }

    IMultiBlockTileStructure getMultiBlockHandler();

    void setMultiBlockTileStructure(IMultiBlockTileStructure structure);
}
