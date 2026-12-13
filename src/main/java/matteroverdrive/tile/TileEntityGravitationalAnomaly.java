/*
 * This file is part of Matter Overdrive
 * Copyright (c) 2015., Simeon Radivoev, All rights reserved.
 *
 * Matter Overdrive is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Matter Overdrive is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with Matter Overdrive.  If not, see <http://www.gnu.org/licenses>.
 */

package matteroverdrive.tile;

import matteroverdrive.compat.EventHelperBridge;
import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import matteroverdrive.Reference;
import matteroverdrive.api.IScannable;
import matteroverdrive.api.events.anomaly.MOEventGravitationalAnomalyConsume;
import matteroverdrive.api.gravity.AnomalySuppressor;
import matteroverdrive.api.gravity.IGravitationalAnomaly;
import matteroverdrive.api.gravity.IGravityEntity;
import matteroverdrive.client.sound.GravitationalAnomalySound;
import matteroverdrive.entity.player.AndroidPlayer;
import matteroverdrive.fx.GravitationalAnomalyParticle;
import matteroverdrive.init.MatterOverdriveBioticStats;
import matteroverdrive.items.SpacetimeEqualizer;
import matteroverdrive.machines.MachineNBTCategory;
import matteroverdrive.util.MOLog;
import matteroverdrive.util.MOStringHelper;
import matteroverdrive.util.MatterHelper;
import matteroverdrive.util.TimeTracker;
import matteroverdrive.util.math.MOMathHelper;
import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.util.*;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fluids.IFluidBlock;
import org.apache.logging.log4j.Level;
import org.lwjgl.util.vector.Vector3f;

import java.text.DecimalFormat;
import java.util.*;

/**
 * Created by Simeon on 5/11/2015.
 */
public class TileEntityGravitationalAnomaly extends MOTileEntity
		implements IScannable, IMOTickable, IGravitationalAnomaly
{
	public static boolean FALLING_BLOCKS = true;
	public static boolean BLOCK_ENTITIES = true;
	public static boolean VANILLA_FLUIDS = true;
	public static boolean FORGE_FLUIDS = true;
	public static boolean BLOCK_DESTRUCTION = true;
	public static boolean GRAVITATION = true;
	public static final float MAX_VOLUME = 0.5f;
	public static final int BLOCK_DESTORY_DELAY = 6;
	public static final int MAX_BLOCKS_PER_HARVEST = 6;
	public static final int MAX_LIQUIDS_PER_HARVEST = 32;
	public static final double STREHGTH_MULTIPLYER = 0.00001;
	public static final double G = 6.67384;
	public static final double G2 = G * 2;
	public static final double C = 2.99792458;
	public static final double CC = C * C;
	private static final double MAX_GRAVITATIONAL_SPEED = 2.0D;
	private static final double MAX_GRAVITATIONAL_SPEED_SQUARED = MAX_GRAVITATIONAL_SPEED * MAX_GRAVITATIONAL_SPEED;

	@SideOnly(Side.CLIENT)
	private GravitationalAnomalySound sound;
	private TimeTracker blockDestoryTimer;
	private long mass;
	PriorityQueue<PositionWrapper> blocks;
	List<AnomalySuppressor> supressors;
	private float suppression;

	private Vec3 blockPos;
	private Vec3 entityPos;
	private Vec3 dir;
	private Vec3 intersectDir;

	public final EventHelperBridge.FakePlayer fake = EventHelperBridge.wrap(this);

	//region Constructors
	public TileEntityGravitationalAnomaly()
	{
		this.blockDestoryTimer = new TimeTracker();
		this.mass = 2048 + Math.round(Math.random() * 8192);
		this.supressors = new ArrayList<>();
		this.blockPos = Vec3.createVectorHelper(0, 0, 0);
		this.entityPos = Vec3.createVectorHelper(0, 0, 0);
		this.dir = Vec3.createVectorHelper(0, 0, 0);
		this.intersectDir = Vec3.createVectorHelper(0, 0, 0);
	}

	public TileEntityGravitationalAnomaly(int mass)
	{
		this();
		this.mass = mass;
	}
	//endregion

	//region Updates
	@Override
	public void updateEntity()
	{
		super.updateEntity();
		if (this.worldObj.isRemote)
		{
			this.spawnParticles(this.worldObj);
			this.manageSound();
			this.manageClientEntityGravitation(this.worldObj);
		}
	}

	@Override
	public void onServerTick(TickEvent.Phase phase, World world)
	{
		if (this.worldObj == null)
			return;

		if (phase.equals(TickEvent.Phase.END))
		{
			float tmpSuppression = this.calculateSuppression();
			if (tmpSuppression != this.suppression)
			{
				this.suppression = tmpSuppression;
				this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
			}

			this.manageEntityGravitation(this.worldObj, 0);
			this.manageBlockDestory(this.worldObj);
		}
	}
	//endregion

	@SideOnly(Side.CLIENT)
	public void spawnParticles(World world)
	{
		double radius = (float) this.getBlockBreakRange();
		Vector3f point = MOMathHelper.randomSpherePoint(this.xCoord + 0.5, this.yCoord + 0.5, this.zCoord + 0.5, Vec3.createVectorHelper(radius, radius, radius), world.rand);
		GravitationalAnomalyParticle particle = new GravitationalAnomalyParticle(world, point.x, point.y, point.z, Vec3.createVectorHelper(this.xCoord + 0.5f, this.yCoord + 0.5f, this.zCoord + 0.5f));
		Minecraft.getMinecraft().effectRenderer.addEffect(particle);
	}

	private void addGravitationalVelocity(Entity entity, double velocityX, double velocityY, double velocityZ)
	{
		entity.addVelocity(velocityX, velocityY, velocityZ);

		double speedSquared = entity.motionX * entity.motionX + entity.motionY * entity.motionY + entity.motionZ * entity.motionZ;
		if (speedSquared > MAX_GRAVITATIONAL_SPEED_SQUARED)
		{
			double scale = MAX_GRAVITATIONAL_SPEED / Math.sqrt(speedSquared);
			entity.motionX *= scale;
			entity.motionY *= scale;
			entity.motionZ *= scale;
			entity.velocityChanged = true;
		}
	}

	@SideOnly(Side.CLIENT)
	public void manageClientEntityGravitation(World world)
	{
		if (!GRAVITATION)
			return;

		double rangeSq = this.getMaxRange() + 1;
		rangeSq *= rangeSq;
		this.blockPos.xCoord = this.xCoord + 0.5;
		this.blockPos.yCoord = this.yCoord + 0.5;
		this.blockPos.zCoord = this.zCoord + 0.5;
		this.entityPos.xCoord = Minecraft.getMinecraft().thePlayer.posX;
		this.entityPos.yCoord = Minecraft.getMinecraft().thePlayer.posY + Minecraft.getMinecraft().thePlayer.getEyeHeight() / 2;
		this.entityPos.zCoord = Minecraft.getMinecraft().thePlayer.posZ;

		double distanceSq = this.entityPos.squareDistanceTo(this.blockPos);
		if (distanceSq < rangeSq)
		{
			if (Minecraft.getMinecraft().thePlayer.getEquipmentInSlot(3) != null && Minecraft.getMinecraft().thePlayer.getEquipmentInSlot(3)
																													  .getItem() instanceof SpacetimeEqualizer || Minecraft
					.getMinecraft().thePlayer.capabilities.disableDamage || AndroidPlayer.get(Minecraft.getMinecraft().thePlayer)
																						 .isUnlocked(MatterOverdriveBioticStats.equalizer, 0))
				return;

			double acceleration = this.getAcceleration(distanceSq);
			this.dir.xCoord = this.blockPos.xCoord - this.entityPos.xCoord;
			this.dir.yCoord = this.blockPos.yCoord - this.entityPos.yCoord;
			this.dir.zCoord = this.blockPos.zCoord - this.entityPos.zCoord;
			this.normalize(this.dir);
			this.addGravitationalVelocity(Minecraft.getMinecraft().thePlayer, this.dir.xCoord * acceleration, this.dir.yCoord * acceleration, this.dir.zCoord * acceleration);
		}
	}

	public void manageEntityGravitation(World world, float ticks)
	{
		if (!GRAVITATION)
			return;

		double range = this.getMaxRange() + 1;
		AxisAlignedBB bb = AxisAlignedBB.getBoundingBox(this.xCoord - range, this.yCoord - range, this.zCoord - range, this.xCoord + range, this.yCoord + range, this.zCoord + range);
		List entities = world.getEntitiesWithinAABB(Entity.class, bb);
		this.blockPos.xCoord = this.xCoord + 0.5;
		this.blockPos.yCoord = this.yCoord + 0.5;
		this.blockPos.zCoord = this.zCoord + 0.5;

		for (Object entityObject : entities)
		{
			if (entityObject instanceof Entity)
			{
				Entity entity = (Entity) entityObject;
				if (entity instanceof IGravityEntity)
				{
					if (!((IGravityEntity) entity).isAffectedByAnomaly(this))
					{
						continue;
					}
				}
				this.entityPos.xCoord = entity.posX;
				this.entityPos.yCoord = entity.posY;
				this.entityPos.zCoord = entity.posZ;

				//pos.yCoord += entity.getEyeHeight();
				double distanceSq = this.entityPos.squareDistanceTo(this.blockPos);
				double acceleration = this.getAcceleration(distanceSq);
				double eventHorizon = this.getEventHorizon();
				this.dir.xCoord = this.blockPos.xCoord - this.entityPos.xCoord;
				this.dir.yCoord = this.blockPos.yCoord - this.entityPos.yCoord;
				this.dir.zCoord = this.blockPos.zCoord - this.entityPos.zCoord;
				this.normalize(this.dir);
				this.dir.xCoord *= acceleration;
				this.dir.yCoord *= acceleration;
				this.dir.zCoord *= acceleration;
				if (this.intersectsAnomaly(this.entityPos, this.dir, this.blockPos, eventHorizon))
				{
					this.consume(entity);
				}

				if (entityObject instanceof EntityLivingBase)
				{
					ItemStack eq = ((EntityLivingBase) entityObject).getEquipmentInSlot(3);
					if (eq != null && eq.getItem() instanceof SpacetimeEqualizer)
						continue;
				}

				this.addGravitationalVelocity(entity, this.dir.xCoord, this.dir.yCoord, this.dir.zCoord);
			}
		}
	}

	boolean intersectsAnomaly(Vec3 origin, Vec3 dir, Vec3 anomaly, double radius)
	{
		if (origin.distanceTo(anomaly) <= radius)
		{
			return true;
		}
		else
		{
			this.intersectDir.xCoord = origin.xCoord - anomaly.xCoord;
			this.intersectDir.yCoord = origin.yCoord - anomaly.yCoord;
			this.intersectDir.zCoord = origin.zCoord - anomaly.zCoord;
			double c = this.intersectDir.lengthVector();
			double v = this.intersectDir.dotProduct(dir);
			double d = radius * radius - (c * c - v * v);

			return !(d < 0);
		}
	}

	//region Sounds
	@SideOnly(Side.CLIENT)
	public void stopSounds()
	{
		if (this.sound != null)
		{
			this.sound.stopPlaying();
			FMLClientHandler.instance().getClient().getSoundHandler().stopSound(this.sound);
			this.sound = null;
		}
	}

	@SideOnly(Side.CLIENT)
	public void playSounds()
	{
		if (this.sound == null)
		{
			this.sound = new GravitationalAnomalySound(new ResourceLocation(Reference.MOD_ID + ":" + "windy"), this.xCoord, this.yCoord, this.zCoord, 0.2f, this
					.getMaxRange());
			FMLClientHandler.instance().getClient().getSoundHandler().playSound(this.sound);
		}
		else if (!FMLClientHandler.instance().getClient().getSoundHandler().isSoundPlaying(this.sound))
		{
			this.stopSounds();
			this.sound = new GravitationalAnomalySound(new ResourceLocation(Reference.MOD_ID + ":" + "windy"), this.xCoord, this.yCoord, this.zCoord, 0.2f, this
					.getMaxRange());
			FMLClientHandler.instance().getClient().getSoundHandler().playSound(this.sound);
		}
	}

	@SideOnly(Side.CLIENT)
	public void manageSound()
	{
		if (this.sound == null)
		{
			this.playSounds();
		}
		else
		{
			this.sound.setVolume(Math.min(MAX_VOLUME, this.getBreakStrength(0, (float) this.getMaxRange()) * 0.1f));
			this.sound.setRange(this.getMaxRange());
		}
	}
	//endregion

	//region Super Events
	@Override
	public void onAdded(World world, int x, int y, int z)
	{

	}

	@Override
	public void onPlaced(World world, EntityLivingBase entityLiving)
	{

	}

	@Override
	public void onDestroyed()
	{

	}

	@Override
	public void onNeighborBlockChange()
	{

	}

	@Override
	public void writeToDropItem(ItemStack itemStack)
	{

	}

	@Override
	public void readFromPlaceItem(ItemStack itemStack)
	{

	}

	@Override
	public void onScan(World world, double x, double y, double z, EntityPlayer player, ItemStack scanner)
	{

	}

	@Override
	public void onChunkUnload()
	{
		if (this.worldObj.isRemote)
		{
			this.stopSounds();
		}
	}

	@Override
	protected void onAwake(Side side)
	{

	}

	@Override
	public Packet getDescriptionPacket()
	{
		NBTTagCompound syncData = new NBTTagCompound();
		this.writeCustomNBT(syncData, MachineNBTCategory.ALL_OPTS, false);
		return new S35PacketUpdateTileEntity(this.xCoord, this.yCoord, this.zCoord, 1, syncData);
	}

	@Override
	public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt)
	{
		NBTTagCompound syncData = pkt.func_148857_g();
		if (syncData != null)
		{
			this.readCustomNBT(syncData, MachineNBTCategory.ALL_OPTS);
		}
	}

	@Override
	public void invalidate()
	{
		super.invalidate();
		if (this.worldObj.isRemote)
		{
			this.stopSounds();
		}
	}
	//endregion

	//region Events
	private boolean onEntityConsume(Entity entity, boolean pre)
	{
		if (entity instanceof IGravityEntity)
		{
			((IGravityEntity) entity).onEntityConsumed(this);
		}
		if (pre)
		{
			MinecraftForge.EVENT_BUS.post(new MOEventGravitationalAnomalyConsume.Pre(entity, this.xCoord, this.yCoord, this.zCoord));
		}
		else
		{
			MinecraftForge.EVENT_BUS.post(new MOEventGravitationalAnomalyConsume.Post(entity, this.xCoord, this.yCoord, this.zCoord));
		}

		return true;
	}
	//endregion

	public void manageBlockDestory(World world)
	{
		if (!BLOCK_DESTRUCTION)
			return;

		int solidCount = 0;
		int liquidCount = 0;
		int range = (int) Math.floor(this.getBlockBreakRange());
		double distance;
		double eventHorizon = this.getEventHorizon();
		int blockPosX, blockPosY, blockPosZ;
		float hardness;
		Block block;

		this.blocks = new PriorityQueue<>(1, new BlockComparitor(this.xCoord, this.yCoord, this.zCoord));

		if (this.blockDestoryTimer.hasDelayPassed(world, BLOCK_DESTORY_DELAY))
		{
			for (int x = -range; x < range; x++)
			{
				for (int y = -range; y < range; y++)
				{
					for (int z = -range; z < range; z++)
					{
						blockPosX = this.xCoord + x;
						blockPosY = this.yCoord + y;
						blockPosZ = this.zCoord + z;
						block = this.getBlock(world, blockPosX, blockPosY, blockPosZ);
						distance = MOMathHelper.distance(blockPosX, blockPosY, blockPosZ, this.xCoord, this.yCoord, this.zCoord);
						hardness = block.getBlockHardness(world, blockPosX, blockPosY, blockPosZ);
						if (block instanceof IFluidBlock || block instanceof BlockLiquid)
						{
							hardness = 1;
						}

						float strength = this.getBreakStrength((float) distance, range);
						if (block != null && block != Blocks.air && distance <= range && hardness >= 0 && (distance < eventHorizon || hardness < strength))
						{
							this.blocks.add(new PositionWrapper(blockPosX, blockPosY, blockPosZ));
						}
					}
				}
			}
		}

		for (PositionWrapper position : this.blocks)
		{
			block = world.getBlock(position.x, position.y, position.z);

			if (!this.cleanFlowingLiquids(block, position.x, position.y, position.z))
			{
				if (liquidCount < MAX_LIQUIDS_PER_HARVEST)
				{
					if (this.cleanLiquids(block, position.x, position.y, position.z))
					{
						liquidCount++;
						continue;
					}
				}
				if (solidCount < MAX_BLOCKS_PER_HARVEST)
				{
					try
					{
						distance = MOMathHelper.distance(position.x, position.y, position.z, this.xCoord, this.yCoord, this.zCoord);
						float strength = this.getBreakStrength((float) distance, range);
						if (this.brakeBlock(world, position.x, position.y, position.z, strength, eventHorizon, range))
						{
							solidCount++;
						}
					}
					catch (Exception e)
					{
						MOLog.log(Level.ERROR, e, "There was a problem while trying to brake block %s", block);
					}
				}
			}
		}
	}

	//region Consume Type Handlers
	public void consume(Entity entity)
	{

		if (!entity.isDead && this.onEntityConsume(entity, true))
		{

			boolean consumedFlag = false;

			if (entity instanceof EntityItem)
			{
				consumedFlag |= this.consumeEntityItem((EntityItem) entity);
			}
			else if (entity instanceof EntityFallingBlock)
			{
				consumedFlag |= this.consumeFallingBlock((EntityFallingBlock) entity);
			}
			else if (entity instanceof EntityLivingBase)
			{
				consumedFlag |= this.consumeLivingEntity((EntityLivingBase) entity, this.getBreakStrength((float) entity
						.getDistance(this.xCoord, this.yCoord, this.zCoord), (float) this.getMaxRange()));
			}

			if (consumedFlag)
			{
				this.onEntityConsume(entity, false);
				this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
			}
		}
	}

	private boolean consumeEntityItem(EntityItem entityItem)
	{
		ItemStack itemStack = entityItem.getEntityItem();
		if (itemStack != null)
		{
			try
			{
				this.mass = Math.addExact(this.mass, (long) MatterHelper.getMatterAmountFromItem(itemStack) * (long) itemStack.stackSize);
			}
			catch (ArithmeticException e)
			{
				return false;
			}

			entityItem.setDead();
			this.worldObj.removeEntity(entityItem);

			//Todo made the gravitational anomaly collapse on Antimatter
			if (entityItem.getEntityItem().getItem().equals(Items.nether_star))
			{
				this.collapse();
			}
			return true;
		}
		return false;
	}

	private boolean consumeFallingBlock(EntityFallingBlock fallingBlock)
	{
		ItemStack itemStack = new ItemStack(fallingBlock.func_145805_f(), 1, fallingBlock.field_145814_a);
		if (itemStack != null)
		{
			try
			{
				this.mass = Math.addExact(this.mass, (long) MatterHelper.getMatterAmountFromItem(itemStack) * (long) itemStack.stackSize);
			}
			catch (ArithmeticException e)
			{
				return false;
			}

			fallingBlock.setDead();
			this.worldObj.removeEntity(fallingBlock);
			return true;
		}
		return false;
	}

	private boolean consumeLivingEntity(EntityLivingBase entity, float strength)
	{
		try
		{
			long newMass = Math.addExact(this.mass, (long) Math.min(entity.getHealth(), strength));

			// TODO gamerforEA code start
			if (this.fake.cantDamage(entity))
				return false;
			// TODO gamerforEA code end

			this.mass = newMass;
		}
		catch (ArithmeticException e)
		{
			return false;
		}

		if (entity.getHealth() <= strength && !(entity instanceof EntityPlayer))
		{
			entity.setDead();
			this.worldObj.removeEntity(entity);
		}

		DamageSource damageSource = new DamageSource("blackHole");
		entity.attackEntityFrom(damageSource, strength);
		return true;
	}
	//endregion

	public boolean brakeBlock(World world, int x, int y, int z, float strength, double eventHorizon, int range)
	{
		Block block = world.getBlock(x, y, z);
		if (block == null)
			return true;

		float hardness = block.getBlockHardness(this.worldObj, x, y, z);
		double distance = MOMathHelper.distance(x, y, z, this.xCoord, this.yCoord, this.zCoord);
		if (distance <= range && hardness >= 0 && (distance < eventHorizon || hardness < strength))
		{
			// TODO gamerforEA code start
			if (this.fake.cantBreak(x, y, z))
				return false;
			// TODO gamerforEA code end

			int meta = this.worldObj.getBlockMetadata(x, y, z);
			if (BLOCK_ENTITIES)
			{
				if (FALLING_BLOCKS)
				{
					EntityFallingBlock fallingBlock = new EntityFallingBlock(world, x + 0.5, y + 0.5, z + 0.5, block, world
							.getBlockMetadata(x, y, z));
					fallingBlock.field_145812_b = 1;
					fallingBlock.noClip = true;
					world.spawnEntityInWorld(fallingBlock);
				}
				else
				{
					ItemStack bStack = this.createStackedBlock(block, meta);
					if (bStack != null)
					{
						EntityItem item = new EntityItem(world, x + 0.5, y + 0.5, z + 0.5, bStack);
						world.spawnEntityInWorld(item);
					}
				}

				block.breakBlock(world, x, y, z, block, 0);
				this.worldObj.playAuxSFXAtEntity(null, 2001, x, y, z, Block.getIdFromBlock(block) + (meta << 12));
				world.setBlock(x, y, z, Blocks.air, 0, 10);
				return true;
			}
			else
			{
				int matter = 0;

				if (block.canSilkHarvest(this.worldObj, null, x, y, z, meta))
				{
					matter += MatterHelper.getMatterAmountFromItem(this.createStackedBlock(block, meta));
				}
				else
				{
					for (ItemStack stack : block.getDrops(this.worldObj, x, y, z, meta, 0))
					{
						matter += MatterHelper.getMatterAmountFromItem(stack);
					}
				}

				this.worldObj.playAuxSFXAtEntity(null, 2001, x, y, z, Block.getIdFromBlock(block) + (meta << 12));

				List<EntityItem> result = this.worldObj.getEntitiesWithinAABB(EntityItem.class, AxisAlignedBB.getBoundingBox(x - 2, y - 2, z - 2, x + 3, y + 3, z + 3));
				for (EntityItem entityItem : result)
				{
					this.consumeEntityItem(entityItem);
				}

				try
				{
					this.mass = Math.addExact(this.mass, matter);
				}
				catch (ArithmeticException e)
				{
					return false;
				}

				world.setBlock(x, y, z, Blocks.air, 0, 10);
				this.worldObj.markBlockForUpdate(this.xCoord, this.yCoord, this.zCoord);
				return true;
			}
		}

		return false;
	}

	//region Helper Methods
	protected ItemStack createStackedBlock(Block block, int meta)
	{
		if (block != null)
		{
			Item item = Item.getItemFromBlock(block);
			if (item != null)
			{
				if (item.getHasSubtypes())
				{
					return new ItemStack(item, 1, meta);
				}
				return new ItemStack(item, 1, 0);
			}
		}
		return null;
	}

	public boolean cleanLiquids(Block block, int x, int y, int z)
	{
		if (block instanceof IFluidBlock && FORGE_FLUIDS)
		{
			if (((IFluidBlock) block).canDrain(this.worldObj, x, y, z))
			{
				// TODO gamerforEA code start
				if (this.fake.cantBreak(x, y, z))
					return false;
				// TODO gamerforEA code end

				if (FALLING_BLOCKS)
				{
					EntityFallingBlock fallingBlock = new EntityFallingBlock(this.worldObj, x + 0.5, y + 0.5, z + 0.5, block, this.worldObj
							.getBlockMetadata(x, y, z));
					fallingBlock.field_145812_b = 1;
					fallingBlock.noClip = true;
					this.worldObj.spawnEntityInWorld(fallingBlock);
				}

				((IFluidBlock) block).drain(this.worldObj, x, y, z, true);
				return true;
			}

		}
		else if (block instanceof BlockLiquid && VANILLA_FLUIDS)
		{
			// TODO gamerforEA code start
			if (this.fake.cantBreak(x, y, z))
				return false;
			// TODO gamerforEA code end

			if (this.worldObj.setBlock(x, y, z, Blocks.air, 0, 2))
			{
				if (FALLING_BLOCKS)
				{
					EntityFallingBlock fallingBlock = new EntityFallingBlock(this.worldObj, x + 0.5, y + 0.5, z + 0.5, block, this.worldObj
							.getBlockMetadata(x, y, z));
					fallingBlock.field_145812_b = 1;
					fallingBlock.noClip = true;
					this.worldObj.spawnEntityInWorld(fallingBlock);
				}
				return true;
			}
		}

		return false;
	}

	public boolean cleanFlowingLiquids(Block block, int x, int y, int z)
	{
		if (VANILLA_FLUIDS)
		{
			if (block == Blocks.flowing_water || block == Blocks.flowing_lava)
			{
				// TODO gamerforEA code start
				if (this.fake.cantBreak(x, y, z))
					return false;
				// TODO gamerforEA code end

				return this.worldObj.setBlock(x, y, z, Blocks.air, 0, 2);
			}
		}
		return false;
	}

	private Vec3 normalize(Vec3 vec3)
	{
		double d0 = MathHelper.sqrt_double(vec3.xCoord * vec3.xCoord + vec3.yCoord * vec3.yCoord + vec3.zCoord * vec3.zCoord);
		if (d0 < 1.0E-4D)
		{
			vec3.xCoord = 0;
			vec3.yCoord = 0;
			vec3.zCoord = 0;
		}
		else
		{
			vec3.xCoord = vec3.xCoord / d0;
			vec3.yCoord = vec3.yCoord / d0;
			vec3.zCoord = vec3.zCoord / d0;
		}
		return vec3;
	}
	//endregion

	@Override
	public void collapse()
	{
		this.worldObj.setBlockToAir(this.xCoord, this.yCoord, this.zCoord);

		// TODO gamerforEA use ExplosionByPlayer
		this.fake.createExplosion(null, this.xCoord, this.yCoord, this.zCoord, (float) this.getRealMassUnsuppressed() * 2, true);
	}

	@Override
	public void addInfo(World world, double x, double y, double z, List<String> infos)
	{
		DecimalFormat format = new DecimalFormat("#.##");
		infos.add(MOStringHelper.translateToLocal("info.gravitational_anomaly.mass") + ": " + this.mass);
		infos.add(MOStringHelper.translateToLocal("info.gravitational_anomaly.range") + ": " + format.format(this.getMaxRange()));
		infos.add(MOStringHelper.translateToLocal("info.gravitational_anomaly.break_range") + ": " + format.format(this.getBlockBreakRange()));
		infos.add(MOStringHelper.translateToLocal("info.gravitational_anomaly.horizon") + ": " + format.format(this.getEventHorizon()));
		infos.add(MOStringHelper.translateToLocal("info.gravitational_anomaly.break_strength") + ": " + format.format(this.getBreakStrength()));
	}

	@Override
	public void suppress(AnomalySuppressor suppressor)
	{
		for (AnomalySuppressor s : this.supressors)
		{
			if (s.update(suppressor))
			{
				return;
			}
		}

		this.supressors.add(suppressor);
	}

	private float calculateSuppression()
	{
		float suppression = 1;
		Iterator<AnomalySuppressor> iterator = this.supressors.iterator();
		while (iterator.hasNext())
		{
			AnomalySuppressor s = iterator.next();
			boolean isLoaded = this.worldObj.getChunkFromBlockCoords(s.getX(), s.getZ()).isChunkLoaded;
			if (!s.isValid() && isLoaded)
			{
				iterator.remove();
			}
			if (isLoaded)
			{
				s.tick();
			}
			suppression *= s.getAmount();
		}
		return suppression;
	}

	//region NBT
	@Override
	public void writeCustomNBT(NBTTagCompound nbt, EnumSet<MachineNBTCategory> categories, boolean toDisk)
	{
		if (categories.contains(MachineNBTCategory.DATA))
		{
			nbt.setLong("Mass", this.mass);
			nbt.setFloat("Suppression", this.suppression);
			if (toDisk)
			{
				NBTTagList suppressors = new NBTTagList();
				for (AnomalySuppressor s : this.supressors)
				{
					NBTTagCompound suppressorTag = new NBTTagCompound();
					s.writeToNBT(suppressorTag);
					suppressors.appendTag(suppressorTag);
				}
				nbt.setTag("suppressors", suppressors);
			}

			// TODO gamerforEA code start
			this.fake.writeToNBT(nbt);
			// TODO gamerforEA code end
		}
	}

	@Override
	public void readCustomNBT(NBTTagCompound nbt, EnumSet<MachineNBTCategory> categories)
	{
		if (categories.contains(MachineNBTCategory.DATA))
		{
			this.supressors.clear();
			this.mass = nbt.getLong("Mass");
			this.suppression = nbt.getFloat("Suppression");
			NBTTagList suppressors = nbt.getTagList("suppressors", Constants.NBT.TAG_COMPOUND);
			for (int i = 0; i < suppressors.tagCount(); i++)
			{
				NBTTagCompound suppressorTag = suppressors.getCompoundTagAt(i);
				AnomalySuppressor s = new AnomalySuppressor(suppressorTag);
				this.supressors.add(s);
			}

			// TODO gamerforEA code start
			this.fake.readFromNBT(nbt);
			// TODO gamerforEA code end
		}
	}
	//endregion

	//region Getters and Setters
	@Override
	@SideOnly(Side.CLIENT)
	public double getMaxRenderDistanceSquared()
	{
		return Math.max(Math.pow(this.getMaxRange(), 3), 2048);
	}

	public Block getBlock(World world, int x, int y, int z)
	{
		return world.getBlock(x, y, z);
	}

	@Override
	public int getX()
	{
		return this.xCoord;
	}

	@Override
	public int getY()
	{
		return this.yCoord;
	}

	@Override
	public int getZ()
	{
		return this.zCoord;
	}

	@Override
	public double getEventHorizon()
	{
		return Math.max(G2 * this.getRealMass() / CC, 0.5);
	}

	@Override
	public double getBlockBreakRange()
	{
		return this.getMaxRange() / 2;
	}

	@Override
	public double getMaxRange()
	{
		return Math.sqrt(this.getRealMass() * (G / 0.01));
	}

	@Override
	public double getAcceleration(double distanceSq)
	{
		return G * (this.getRealMass() / Math.max(distanceSq, 0.0001f));
	}

	@Override
	public double getRealMass()
	{
		return this.getRealMassUnsuppressed() * this.suppression;
	}

	@Override
	public double getRealMassUnsuppressed()
	{
		return Math.log1p(Math.max(this.mass, 0) * STREHGTH_MULTIPLYER);
	}

	@Override
	public float getBreakStrength(float distance, float maxRange)
	{
		return (float) this.getRealMass() * 4 * this.suppression * this.getDistanceFalloff(distance, maxRange);
	}

	@Override
	public float getDistanceFalloff(float distance, float maxRange)
	{
		return 1 - distance / maxRange;
	}

	@Override
	public float getBreakStrength()
	{
		return (float) this.getRealMass() * 4 * this.suppression;
	}
	//endregion

	//region Sub Classes
	public static class PositionWrapper
	{
		int x, y, z;

		public PositionWrapper(int x, int y, int z)
		{
			this.x = x;
			this.y = y;
			this.z = z;
		}
	}

	public static class BlockComparitor implements Comparator<PositionWrapper>
	{
		int posX, posY, posZ;

		public BlockComparitor(int x, int y, int z)
		{
			this.posX = x;
			this.posY = y;
			this.posZ = z;
		}

		@Override
		public int compare(PositionWrapper o1, PositionWrapper o2)
		{
			return Double.compare(MOMathHelper.distanceSqured(o1.x, o1.y, o1.z, this.posX, this.posY, this.posZ), MOMathHelper
					.distanceSqured(o2.x, o2.y, o2.z, this.posX, this.posY, this.posZ));
		}
	}
	//endregion
}
