package defense.common.block;

import java.util.Random;

import defense.common.CreativeTabHandler;
import defense.common.Reference;
import mekanism.common.MekanismItems;
import net.minecraft.block.BlockOre;
import net.minecraft.item.Item;

public class BlockSulfurOre extends BlockOre
{
    public BlockSulfurOre()
    {
        setBlockName("sulfurOre");
        setBlockTextureName(Reference.PREFIX + "oreSulfur");
        setCreativeTab(CreativeTabHandler.INSTANCE);
        setHardness(3F);
        setResistance(5F);
        setHarvestLevel("pickaxe", 1);
    }

    @Override
    public Item getItemDropped(int metadata, Random random, int fortune)
    {
        return MekanismItems.OtherDust;
    }

    @Override
    public int damageDropped(int metadata)
    {
        return 3; // Mekanism sulfur dust
    }
}
