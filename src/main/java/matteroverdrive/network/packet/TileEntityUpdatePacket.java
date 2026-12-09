package matteroverdrive.network.packet;

import io.netty.buffer.ByteBuf;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Created by Simeon on 3/6/2015.
 */
public class TileEntityUpdatePacket extends PacketAbstract
{
	public int x;
	public int y;
	public int z;

	public TileEntityUpdatePacket()
	{
	}

	public TileEntityUpdatePacket(int x, int y, int z)
	{
		this.x = x;
		this.y = y;
		this.z = z;
	}

	public TileEntityUpdatePacket(TileEntity entity)
	{
		this(entity.xCoord, entity.yCoord, entity.zCoord);
	}

	@Override
	public void fromBytes(ByteBuf buf)
	{
		this.x = buf.readInt();
		this.y = buf.readInt();
		this.z = buf.readInt();
	}

	@Override
	public void toBytes(ByteBuf buf)
	{
		buf.writeInt(this.x);
		buf.writeInt(this.y);
		buf.writeInt(this.z);
	}

	public TileEntity getTileEntity(World world)
	{
		// TODO gamerforEA code start
		if (!world.blockExists(this.x, this.y, this.z))
			return null;
		// TODO gamerforEA code end

		return world.getTileEntity(this.x, this.y, this.z);
	}
}
