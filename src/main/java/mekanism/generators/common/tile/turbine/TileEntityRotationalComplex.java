package mekanism.generators.common.tile.turbine;

import mekanism.api.Coord4D;
import mekanism.common.multiblock.TileEntityInternalMultiblock;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;

public class TileEntityRotationalComplex extends TileEntityInternalMultiblock {

    @Override
    public void setMultiblock(String id) {
        super.setMultiblock(id);

        Coord4D coord = Coord4D.get(this).offset(EnumFacing.DOWN);
        TileEntity tile = coord.getTileEntity(world);
        if (tile instanceof TileEntityTurbineRotor) {
            ((TileEntityTurbineRotor) tile).updateRotors();
        }
    }
}