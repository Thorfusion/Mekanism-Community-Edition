package mekanism.mekasuit.common.integration;

import cpw.mods.fml.common.Optional;
import ganymedes01.etfuturum.ModEnchantments;
import mekanism.mekasuit.api.gear.ModuleData;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

/** Et Futurum's living update reads its registered enchantment from the worn boots. */
public final class EtFuturumFrostWalkerCompat
{
    private static final String GRANT = "MekaSuitFrostWalker";
    private static Enchantment frostWalker;

    private EtFuturumFrostWalkerCompat()
    {
    }

    @Optional.Method(modid = "etfuturum")
    public static void init()
    {
        frostWalker = ModEnchantments.frostWalker;
    }

    public static boolean isAvailable()
    {
        return frostWalker != null;
    }

    public static void synchronize(ItemStack boots, ModuleData module)
    {
        int id = isAvailable() ? frostWalker.effectId : -1;
        int level = id >= 0 && module != null && module.isEnabled() ? module.getInstalledCount() : 0;
        NBTTagCompound tag = boots.getTagCompound();
        boolean hasGrant = tag != null && tag.hasKey(GRANT, 10);
        if (level == 0 && !hasGrant)
        {
            return;
        }
        NBTTagList enchantments = boots.getEnchantmentTagList();
        if (hasGrant)
        {
            // Anvils rebuild the enchantment list, but preserve the grant on the item.
            NBTTagCompound grant = tag.getCompoundTag(GRANT);
            int oldId = grant.getShort("id");
            boolean reassigned = oldId != id && oldId >= 0 && oldId < Enchantment.enchantmentsList.length
                  && Enchantment.enchantmentsList[oldId] != null;
            int index = findEnchantment(enchantments, oldId, reassigned);
            if (index >= 0)
            {
                NBTTagCompound entry = enchantments.getCompoundTagAt(index);
                short applied = grant.getShort("lvl");
                if (entry.getShort("lvl") == applied)
                {
                    if (oldId == id && level == applied)
                    {
                        if (!entry.getBoolean(GRANT))
                        {
                            entry.setBoolean(GRANT, true);
                        }
                        return;
                    }
                    short original = grant.getShort("original");
                    if (original > 0)
                    {
                        entry.setShort("lvl", original);
                    }
                    else
                    {
                        enchantments.removeTag(index);
                        if (enchantments.tagCount() == 0)
                        {
                            tag.removeTag("ench");
                        }
                    }
                }
                entry.removeTag(GRANT);
            }
            tag.removeTag(GRANT);
        }
        if (level == 0)
        {
            return;
        }
        int index = findEnchantment(enchantments, id, false);
        NBTTagCompound entry;
        short original = 0;
        if (index < 0)
        {
            boots.addEnchantment(frostWalker, level);
            enchantments = boots.getEnchantmentTagList();
            entry = enchantments.getCompoundTagAt(enchantments.tagCount() - 1);
        }
        else
        {
            entry = enchantments.getCompoundTagAt(index);
            original = entry.getShort("lvl");
            if (original >= level)
            {
                return;
            }
            entry.setShort("lvl", (short)level);
        }
        // The marker distinguishes our entry if another enchantment takes the old ID.
        entry.setBoolean(GRANT, true);
        NBTTagCompound grant = new NBTTagCompound();
        grant.setShort("id", (short)id);
        grant.setShort("lvl", (short)level);
        grant.setShort("original", original);
        boots.setTagInfo(GRANT, grant);
    }

    private static int findEnchantment(NBTTagList enchantments, int id, boolean requireMarker)
    {
        for (int i = 0; enchantments != null && i < enchantments.tagCount(); i++)
        {
            NBTTagCompound entry = enchantments.getCompoundTagAt(i);
            if (entry.getShort("id") == id && (!requireMarker || entry.getBoolean(GRANT)))
            {
                return i;
            }
        }
        return -1;
    }
}
