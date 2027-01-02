package mekanism.common.integration;

import java.util.List;

import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;
import mekanism.api.EnumColor;
import mekanism.api.MekanismConfig.mekce_client;
import mekanism.api.transmitters.ITransmitterTile;
import mekanism.common.MekanismItems;
import mekanism.common.tile.TileEntityBin;
import mekanism.common.tile.TileEntityBoundingBlock;
import mekanism.common.tile.TileEntityEnergyCube;
import mekanism.common.tile.TileEntityFactory;
import mekanism.common.tile.TileEntityFluidTank;
import mekanism.common.tile.TileEntityGasTank;
import mekanism.common.tile.TileEntityInductionCell;
import mekanism.common.tile.TileEntityInductionProvider;
import mekanism.common.util.SecurityUtils;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import cpw.mods.fml.common.Optional.Interface;
import cpw.mods.fml.common.Optional.Method;

@Interface(iface = "mcp.mobius.waila.api.IWailaDataProvider", modid = "Waila")
public class WailaDataProvider implements IWailaDataProvider
{
	@Method(modid = "Waila")
	public static void register(IWailaRegistrar registrar)
	{
		WailaDataProvider provider = new WailaDataProvider();
		
		registrar.registerHeadProvider(provider, TileEntityInductionCell.class);
		registrar.registerHeadProvider(provider, TileEntityInductionProvider.class);
		registrar.registerHeadProvider(provider, TileEntityFactory.class);
		registrar.registerHeadProvider(provider, TileEntityBoundingBlock.class);
		registrar.registerHeadProvider(provider, TileEntityFluidTank.class);
		registrar.registerHeadProvider(provider, TileEntityGasTank.class);
		registrar.registerHeadProvider(provider, TileEntityBin.class);
		registrar.registerHeadProvider(provider, TileEntityEnergyCube.class);

		registrar.registerBodyProvider(provider, TileEntityBoundingBlock.class);
		registrar.registerNBTProvider(provider, TileEntityBoundingBlock.class);
		for(Class<?> type : WailaData.types())
		{
			registrar.registerBodyProvider(provider, type);
			registrar.registerNBTProvider(provider, type);
		}
	}
	
	private static TileEntity mainTile(TileEntity tile)
	{
		if(tile instanceof TileEntityBoundingBlock)
		{
			TileEntityBoundingBlock bound = (TileEntityBoundingBlock)tile;
			World world = tile.getWorldObj();
			if(!bound.receivedCoords || world == null || !world.blockExists(bound.mainX, bound.mainY, bound.mainZ))
			{
				return null;
			}
			return world.getTileEntity(bound.mainX, bound.mainY, bound.mainZ);
		}
		return tile;
	}

	@Override
	@Method(modid = "Waila")
	public ItemStack getWailaStack(IWailaDataAccessor accessor, IWailaConfigHandler config)
	{
		return null;
	}

	@Override
	@Method(modid = "Waila")
	public List<String> getWailaHead(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor, IWailaConfigHandler config)
	{
		TileEntity tile = mainTile(accessor.getTileEntity());
		if(currenttip.isEmpty())
		{
			return currenttip;
		}
		if(tile instanceof TileEntityInductionCell)
		{
			currenttip.set(0, EnumColor.WHITE + ((TileEntityInductionCell)tile).getInventoryName());
		}
		else if(tile instanceof TileEntityInductionProvider)
		{
			currenttip.set(0, EnumColor.WHITE + ((TileEntityInductionProvider)tile).getInventoryName());
		}
		else if(tile instanceof IInventory)
		{
			currenttip.set(0, EnumColor.WHITE + ((IInventory)tile).getInventoryName());
		}
		return currenttip;
	}

	@Override
	@Method(modid = "Waila")
	public List<String> getWailaBody(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor, IWailaConfigHandler config)
	{
		if(accessor.getTileEntity() instanceof ITransmitterTile && (itemStack == null || itemStack.getItem() != MekanismItems.PartTransmitter))
		{
			return currenttip;
		}
		NBTTagCompound tag = accessor.getNBTData();
		if(tag != null && tag.hasKey("mekanism"))
		{
			WailaData.append(tag.getCompoundTag("mekanism"), currenttip, mekce_client.showWailaTanks, mekce_client.showWailaEnergy);
		}
		return currenttip;
	}

	@Override
	@Method(modid = "Waila")
	public List<String> getWailaTail(ItemStack itemStack, List<String> currenttip, IWailaDataAccessor accessor, IWailaConfigHandler config)
	{
		return currenttip;
	}

	@Override
	@Method(modid = "Waila")
	public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity te, NBTTagCompound tag, World world, int x, int y, int z)
	{
		TileEntity tile = mainTile(te);
		if(tile != null && !tile.isInvalid() && SecurityUtils.canAccess(player, tile))
		{
			NBTTagCompound data = WailaData.collect(tile);
			if(!data.hasNoTags())
			{
				tag.setTag("mekanism", data);
			}
		}
		return tag;
	}
}
