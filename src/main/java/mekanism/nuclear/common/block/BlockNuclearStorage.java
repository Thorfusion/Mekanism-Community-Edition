package mekanism.nuclear.common.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;

/** Storage block for Nuclear materials. */
public class BlockNuclearStorage extends Block
{
    public BlockNuclearStorage()
    {
        super(Material.rock);
        setHardness(5F);
        setResistance(9F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 2);
    }

}
