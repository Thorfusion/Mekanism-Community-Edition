package mekanism.common.integration.computer;

import dan200.computercraft.api.lua.ILuaContext;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.IPeripheralProvider;
import javax.annotation.Nonnull;
import mekanism.api.computer.IComputerPeripheral;
import mekanism.common.integration.MekanismHooks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Optional;

/**
 * Created by aidancbrady on 7/20/15.
 */
@Optional.Interface(iface = "dan200.computercraft.api.peripheral.IPeripheral", modid = MekanismHooks.COMPUTERCRAFT_MOD_ID)
public class CCPeripheral implements IPeripheral {

    public IComputerPeripheral computerTile;

    public CCPeripheral(IComputerPeripheral tile) {
        computerTile = tile;
    }

    @Nonnull
    @Override
    @Optional.Method(modid = MekanismHooks.COMPUTERCRAFT_MOD_ID)
    public String getType() {
        return computerTile.getComputerName();
    }

    @Nonnull
    @Override
    @Optional.Method(modid = MekanismHooks.COMPUTERCRAFT_MOD_ID)
    public String[] getMethodNames() {
        return computerTile.getMethods();
    }

    @Override
    @Optional.Method(modid = MekanismHooks.COMPUTERCRAFT_MOD_ID)
    public Object[] callMethod(@Nonnull IComputerAccess computer, @Nonnull ILuaContext context, int method, @Nonnull Object[] arguments) throws LuaException, InterruptedException {
        // OpenComputers can forward calls through a CC context with no task scheduler.
        // It already runs on the server thread. Only queue reads from a CC worker.
        if (computerTile.requiresServerThread(method)
              && !FMLCommonHandler.instance().getMinecraftServerInstance().isCallingFromMinecraftThread()) {
            return context.executeMainThreadTask(() -> invoke(method, arguments));
        }
        return invoke(method, arguments);
    }

    private Object[] invoke(int method, Object[] arguments) {
        try {
            return computerTile.invoke(method, arguments);
        } catch (NoSuchMethodException e) {
            return new Object[]{"Unknown command."};
        }
    }

    @Override
    @Optional.Method(modid = MekanismHooks.COMPUTERCRAFT_MOD_ID)
    public void attach(@Nonnull IComputerAccess computer) {
    }

    @Override
    @Optional.Method(modid = MekanismHooks.COMPUTERCRAFT_MOD_ID)
    public void detach(@Nonnull IComputerAccess computer) {
    }

    @Override
    @Optional.Method(modid = MekanismHooks.COMPUTERCRAFT_MOD_ID)
    public boolean equals(IPeripheral other) {
        return this == other;
    }

    public static class CCPeripheralProvider implements IPeripheralProvider {

        @Override
        public IPeripheral getPeripheral(@Nonnull World world, @Nonnull BlockPos pos, @Nonnull EnumFacing side) {
            TileEntity te = world.getTileEntity(pos);
            if (te instanceof IComputerPeripheral) {
                return new CCPeripheral((IComputerPeripheral) te);
            }
            return null;
        }
    }
}
