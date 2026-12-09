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

package matteroverdrive.machines.configs;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;

/**
 * Created by Simeon on 8/16/2015.
 */
public class ConfigPropertyInteger extends ConfigPropertyAbstract
{
	private int min, max;
	private int value;

	public ConfigPropertyInteger(String name, String unlocalizedName, int min, int max, int def)
	{
		super(name, unlocalizedName);
		this.min = min;
		this.max = max;
		this.value = def;
	}

	@Override
	public Object getValue()
	{
		return this.value;
	}

	@Override
	public void setValue(Object value)
	{
		// TODO gamerforEA code replace, old code:
		// this.value = (int) value;
		this.value = MathHelper.clamp_int((int) value, this.min, this.max);
		// TODO gamerforEA code end
	}

	@Override
	public void writeToNBT(NBTTagCompound nbt)
	{
		nbt.setInteger(this.getUnlocalizedName(), this.value);
	}

	@Override
	public void readFromNBT(NBTTagCompound nbt)
	{
		// TODO gamerforEA code replace, old code:
		// this.value = nbt.getInteger(this.getUnlocalizedName());
		this.value = MathHelper.clamp_int(nbt.getInteger(this.getUnlocalizedName()), this.min, this.max);
		// TODO gamerforEA code end
	}

	@Override
	public Class getType()
	{
		return Integer.class;
	}

	public int getMin()
	{
		return this.min;
	}

	public int getMax()
	{
		return this.max;
	}
}
