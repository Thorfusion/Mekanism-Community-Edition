package mekanism.api.gas;

import java.util.Locale;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidRegistry;

/**
 * Gas - a class used to set specific properties of gasses when used or seen in-game.
 * @author aidancbrady
 *
 */
public class Gas
{
	private String name;

	private String unlocalizedName;

	private Fluid fluid;
	private boolean ownsFluid;
	private boolean fluidEnabled = true;

	private IIcon icon;

	private boolean visible = true;

	private boolean from_fluid = false;

	/**
	 * Creates a new Gas object with a defined name or key value.
	 * @param s - name or key to associate this Gas with
	 */
	public Gas(String s)
	{
		unlocalizedName = name = s;
	}

	/**
	 * Creates a new Gas object that corresponds to the given Fluid
	 */
	public Gas(Fluid f)
	{
		unlocalizedName = name = f.getName();
		icon = f.getStillIcon();
		fluid = f;
		from_fluid = true;
	}

	/**
	 * Gets the name (key) of this Gas. This is NOT a translated or localized display name.
	 * @return this Gas's name or key
	 */
	public String getName()
	{
		return name;
	}

	/**
	 * Whether or not this is a visible gas.
	 * @return if this gas is visible
	 */
	public boolean isVisible()
	{
		return visible;
	}

	/**
	 * Sets this gas's "visible" state to a new value. Setting it to 'false' will treat this gas as an internal gas, and it will not be displayed or accessed by other mods.
	 * @param v - new visible state
	 * @return this Gas object
	 */
	public Gas setVisible(boolean v)
	{
		visible = v;

		return this;
	}

	/**
	 * Gets the unlocalized name of this Gas.
	 * @return this Gas's unlocalized name
	 */
	public String getUnlocalizedName()
	{
		return "gas." + unlocalizedName;
	}

	/**
	 * Translates this Gas's unlocalized name and returns it as localized.
	 * @return this Gas's localized name
	 */
	public String getLocalizedName()
	{
		if(from_fluid)
		{
			return fluid.getLocalizedName(new FluidStack(fluid, 1000));
		}
		return StatCollector.translateToLocal(getUnlocalizedName());
	}

	/**
	 * Sets the unlocalized name of this Gas.
	 * @param s - unlocalized name to set
	 * @return this Gas object
	 */
	public Gas setUnlocalizedName(String s)
	{
		unlocalizedName = s;

		return this;
	}

	/**
	 * Gets the IIcon associated with this Gas.
	 * @return associated IIcon
	 */
	public IIcon getIcon()
	{
		if(from_fluid)
		{
			return fluid.getIcon();
		}
		
		return icon;
	}

	/**
	 * Sets this gas's icon.
	 * @param i - IIcon to associate with this Gas
	 * @return this Gas object
	 */
	public Gas setIcon(IIcon i)
	{
		icon = i;

		if(ownsFluid)
		{
			fluid.setIcons(getIcon());
		}
		
		from_fluid = false;
		
		return this;
	}

	/**
	 * Gets the ID associated with this gas.
	 * @return the associated gas ID
	 */
	public int getID()
	{
		return GasRegistry.getGasID(this);
	}

	/**
	 * Writes this Gas to a defined tag compound.
	 * @param nbtTags - tag compound to write this Gas to
	 * @return the tag compound this gas was written to
	 */
	public NBTTagCompound write(NBTTagCompound nbtTags)
	{
		nbtTags.setString("gasName", getName());

		return nbtTags;
	}

	/**
	 * Returns the Gas stored in the defined tag compound.
	 * @param nbtTags - tag compound to get the Gas from
	 * @return Gas stored in the tag compound
	 */
	public static Gas readFromNBT(NBTTagCompound nbtTags)
	{
		if(nbtTags == null || nbtTags.hasNoTags())
		{
			return null;
		}

		return GasRegistry.getGas(nbtTags.getString("gasName"));
	}

	/**
	 * Whether or not this Gas has an associated fluid.
	 * @return if this gas has a fluid
	 */
	public boolean hasFluid()
	{
		return fluidEnabled && fluid != null;
	}

	/**
	 * Gets the fluid associated with this Gas.
	 * @return fluid associated with this gas
	 */
	public Fluid getFluid()
	{
		return fluidEnabled ? fluid : null;
	}

	/** Keep the Forge fluid registered for saved tanks even when conversion is disabled. */
	public void setFluidEnabled(boolean enabled)
	{
		if(fluidEnabled != enabled)
		{
			fluidEnabled = enabled;
			GasRegistry.invalidateFluidLookup();
		}
	}

	public boolean isFluid(Fluid candidate)
	{
		return fluid == candidate;
	}

	/**
	 * Registers a new fluid out of this Gas or gets one from the FluidRegistry.
	 * @return this Gas object
	 */
	public Gas registerFluid()
	{
		return registerFluid(getName());
	}

	public Gas registerFluid(String fluidName)
	{
		if(fluid == null)
		{
			// Forge lowercases the ID but keeps the original casing in the translation key.
			String id = fluidName.toLowerCase(Locale.ENGLISH);
			fluid = FluidRegistry.getFluid(id);
			if(fluid == null)
			{
				fluid = new Fluid(fluidName).setGaseous(true);
				ownsFluid = FluidRegistry.registerFluid(fluid);
				if(!ownsFluid)
				{
					fluid = FluidRegistry.getFluid(id);
				}
			}
			GasRegistry.invalidateFluidLookup();
		}
		return this;
	}

	@Override
	public String toString()
	{
		return name;
	}
}
