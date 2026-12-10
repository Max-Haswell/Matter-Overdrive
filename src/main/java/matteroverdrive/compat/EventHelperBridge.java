package matteroverdrive.compat;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Optional boundary between Matter Overdrive and the server-only EventHelper mod.
 * The client release ships this bridge without EventHelper implementation classes,
 * so loading common Matter Overdrive classes never resolves EventHelper types.
 */
public final class EventHelperBridge
{
	private static volatile Provider provider;

	private EventHelperBridge()
	{
	}

	public static void install(Provider provider)
	{
		if (provider == null)
			throw new IllegalArgumentException("provider cannot be null");
		EventHelperBridge.provider = provider;
	}

	public static FakePlayer wrap(Entity entity)
	{
		Provider current = provider;
		return current == null ? NoopFakePlayer.INSTANCE : current.wrap(entity);
	}

	public static FakePlayer wrap(TileEntity tileEntity)
	{
		Provider current = provider;
		return current == null ? NoopFakePlayer.INSTANCE : current.wrap(tileEntity);
	}

	public static boolean cantDamage(Entity source, Entity target)
	{
		Provider current = provider;
		return current != null && current.cantDamage(source, target);
	}

	public static boolean cantBreak(EntityPlayer player, int x, int y, int z)
	{
		Provider current = provider;
		return current != null && current.cantBreak(player, x, y, z);
	}

	public static void createExplosionByPlayer(EntityPlayer player, World world, Entity exploder,
											  double x, double y, double z, float strength, boolean flaming)
	{
		Provider current = provider;
		if (current != null)
			current.createExplosionByPlayer(player, world, exploder, x, y, z, strength, flaming);
		else if (world != null)
			world.createExplosion(player, x, y, z, strength, flaming);
	}

	public interface Provider
	{
		FakePlayer wrap(Entity entity);

		FakePlayer wrap(TileEntity tileEntity);

		boolean cantDamage(Entity source, Entity target);

		boolean cantBreak(EntityPlayer player, int x, int y, int z);

		void createExplosionByPlayer(EntityPlayer player, World world, Entity exploder,
										 double x, double y, double z, float strength, boolean flaming);
	}

	public interface FakePlayer
	{
		void setRealPlayer(EntityPlayer player);

		boolean cantDamage(Entity target);

		boolean cantBreak(int x, int y, int z);

		void createExplosion(Entity exploder, double x, double y, double z, float strength, boolean flaming);

		void writeToNBT(NBTTagCompound tag);

		void readFromNBT(NBTTagCompound tag);
	}

	private static final class NoopFakePlayer implements FakePlayer
	{
		private static final NoopFakePlayer INSTANCE = new NoopFakePlayer();

		@Override
		public void setRealPlayer(EntityPlayer player)
		{
		}

		@Override
		public boolean cantDamage(Entity target)
		{
			return false;
		}

		@Override
		public boolean cantBreak(int x, int y, int z)
		{
			return false;
		}

		@Override
		public void createExplosion(Entity exploder, double x, double y, double z, float strength, boolean flaming)
		{
		}

		@Override
		public void writeToNBT(NBTTagCompound tag)
		{
		}

		@Override
		public void readFromNBT(NBTTagCompound tag)
		{
		}
	}
}
