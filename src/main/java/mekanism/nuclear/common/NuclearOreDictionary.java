package mekanism.nuclear.common;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/** Stable legacy interoperability names for Nuclear-owned materials. */
public final class NuclearOreDictionary
{
    public static final String ORE_LEAD = "oreLead";
    public static final String NUGGET_LEAD = "nuggetLead";
    public static final String INGOT_LEAD = "ingotLead";
    public static final String BLOCK_LEAD = "blockLead";
    public static final String INGOT_URANIUM = "ingotUranium";
    public static final String DUST_URANIUM = "dustUranium";
    public static final String ORE_URANIUM = "oreUranium";
    public static final String GEM_FLUORITE = "gemFluorite";
    public static final String DUST_FLUORITE = "dustFluorite";
    public static final String ORE_FLUORITE = "oreFluorite";
    public static final String BLOCK_FLUORITE = "blockFluorite";
    public static final String PELLET_PLUTONIUM = "pelletPlutonium";
    public static final String PELLET_POLONIUM = "pelletPolonium";
    public static final String PELLET_ANTIMATTER = "pelletAntimatter";
    /** Lets DefenseTech's eight-fragment Antimatter Explosive consume Nuclear pellets. */
    public static final String DEFENSETECH_ANTIMATTER_FRAGMENT = "antimatterGram";

    private NuclearOreDictionary()
    {
    }

    public static synchronized void register()
    {
        registerIfAbsent(NUGGET_LEAD, new ItemStack(NuclearItems.LeadNugget));
        registerIfAbsent(INGOT_LEAD, new ItemStack(NuclearItems.LeadIngot));
        registerIfAbsent(INGOT_URANIUM, new ItemStack(NuclearItems.UraniumIngot));
        registerIfAbsent(DUST_URANIUM, new ItemStack(NuclearItems.UraniumDust));
        registerIfAbsent(GEM_FLUORITE, new ItemStack(NuclearItems.FluoriteGem));
        registerIfAbsent(DUST_FLUORITE, new ItemStack(NuclearItems.FluoriteDust));
        registerIfAbsent(PELLET_PLUTONIUM, new ItemStack(NuclearItems.PlutoniumPellet));
        registerIfAbsent(PELLET_POLONIUM, new ItemStack(NuclearItems.PoloniumPellet));
        registerIfAbsent(PELLET_ANTIMATTER, new ItemStack(NuclearItems.AntimatterPellet));
        registerIfAbsent(DEFENSETECH_ANTIMATTER_FRAGMENT,
              new ItemStack(NuclearItems.AntimatterPellet));
    }

    public static synchronized void registerOreBlocks(Block uraniumOre,
          Block fluoriteOre, Block fluoriteBlock)
    {
        registerIfAbsent(ORE_URANIUM, new ItemStack(uraniumOre));
        registerIfAbsent(ORE_FLUORITE, new ItemStack(fluoriteOre));
        registerIfAbsent(BLOCK_FLUORITE, new ItemStack(fluoriteBlock));
    }

    public static synchronized void registerLeadBlocks(Block leadOre, Block leadBlock)
    {
        registerIfAbsent(ORE_LEAD, new ItemStack(leadOre));
        registerIfAbsent(BLOCK_LEAD, new ItemStack(leadBlock));
    }

    private static void registerIfAbsent(String name, ItemStack stack)
    {
        for (ItemStack existing : OreDictionary.getOres(name, false))
        {
            if (OreDictionary.itemMatches(existing, stack, false))
            {
                return;
            }
        }
        OreDictionary.registerOre(name, stack);
    }
}
