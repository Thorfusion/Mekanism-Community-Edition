package defense.common.explosion;

import mekanism.common.recipe.ShapedMekanismRecipe;
import mekanism.common.Tier.BaseTier;
import mekanism.common.util.MekanismUtils;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import defense.client.model.missile.ModelIncendiaryMissile;
import defense.client.model.missile.ModelMissileBase;
import defense.common.explosive.Explosive;
import defense.common.explosive.blast.BlastNuclear;

public class ExNuclear extends Explosion
{
    public ExNuclear(String mingZi, int tier)
    {
        super(mingZi, tier);
    }
    
    @Override
    @SideOnly(Side.CLIENT)
    public ModelMissileBase getMissileModel()
    {
        return new ModelIncendiaryMissile();
    }

    @Override
    public void init()
    {
        if (this.getTier() == 3)
        {
            Object material = thermobaric.getItemStack();
            if (!OreDictionary.getOres("pelletPlutonium", false).isEmpty())
            {
                material = "pelletPlutonium";
            }
            else if (!OreDictionary.getOres("ingotUranium", false).isEmpty())
            {
                material = "ingotUranium";
            }
            GameRegistry.addRecipe(new ShapedMekanismRecipe(getItemStack(),
                  "MCM", "MEM", "MMM", 'M', material, 'E', thermobaric.getItemStack(),
                  'C', MekanismUtils.getControlCircuit(BaseTier.ELITE)));
        }
        else
        {
            GameRegistry.addRecipe(new ShapedMekanismRecipe(this.getItemStack(), new Object[] { "CIC", "IRI", "CIC", 'R', Explosive.repulsive.getItemStack(), 'C', Explosive.chemical.getItemStack(), 'I', Explosive.incendiary.getItemStack() }));

        }
    }

    @Override
    public void doCreateExplosion(World world, double x, double y, double z, Entity entity)
    {
        if (this.getTier() == 3)
        {
            new BlastNuclear(world, entity, x, y, z, 50, 80).setNuclear().explode();
        }
        else
        {
            new BlastNuclear(world, entity, x, y, z, 30, 45).explode();
        }
    }
}
