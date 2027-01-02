package mekanism.common.integration;

import mekanism.api.computer.IComputerPeripheral;
import mekanism.common.Mekanism;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import cpw.mods.fml.common.Optional;
import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.IPeripheralProvider;

/**
 * Created by aidancbrady on 7/20/15.
 */
@Optional.Interface(iface = "dan200.computercraft.api.peripheral.IPeripheral", modid = "ComputerCraft")
public class CCPeripheral implements IPeripheral
{
    public IComputerPeripheral computerTile;

    public CCPeripheral(IComputerPeripheral tile)
    {
        computerTile = tile;
    }

    @Override
    @Optional.Method(modid = "ComputerCraft")
    public String getType()
    {
        return computerTile.getComputerName();
    }

    @Override
    @Optional.Method(modid = "ComputerCraft")
    public String[] getMethodNames()
    {
        return computerTile.getMethods();
    }

    @Override
    @Optional.Method(modid = "ComputerCraft")
    public Object[] callMethod(IComputerAccess computer, ILuaContext context, int method, Object[] arguments) throws LuaException, InterruptedException
    {
        // OpenComputers can forward calls through a CC context with no task scheduler.
        // It already runs on the server thread. Only queue reads from a CC worker.
        if (computerTile.requiresServerThread(method) && !Mekanism.isServerThread()) {
            return context.executeMainThreadTask(() -> invoke(method, arguments));
        }
        return invoke(method, arguments);
    }

    private Object[] invoke(int method, Object[] arguments) {
        try {
            return computerTile.invoke(method, arguments);
        } catch(NoSuchMethodException e) {
            return new Object[] {"Unknown command."};
        } catch(Exception e) {
        	e.printStackTrace();
        	return new Object[] {"Error."};
        }
    }

    @Override
    @Optional.Method(modid = "ComputerCraft")
    public void attach(IComputerAccess computer) {}

    @Override
    @Optional.Method(modid = "ComputerCraft")
    public void detach(IComputerAccess computer) {}

    @Override
    @Optional.Method(modid = "ComputerCraft")
    public boolean equals(IPeripheral other)
    {
        return this == other;
    }

    public static class CCPeripheralProvider implements IPeripheralProvider
    {
        @Override
        public IPeripheral getPeripheral(World world, int x, int y, int z, int side)
        {
            TileEntity te = world.getTileEntity(x, y, z);

            if(te != null && te instanceof IComputerPeripheral)
            {
                return new CCPeripheral((IComputerPeripheral)te);
            }

            return null;
        }
    }
}
