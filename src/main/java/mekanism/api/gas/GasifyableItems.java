package mekanism.api.gas;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GasifyableItems {

    static HashMap<String, GasStack> gasifyableItems = new HashMap<>();
    static List<Gas> validGases = new ArrayList<>();

    /**
     * Registers a new item to gas conversion at a Chemical Injection Chamber.
     * @param oredict - oredicted item to add
     * @param gas gas output from oredict item
     * @param amount amount to create
     */
    public static void registerGasifyables(String oredict, Gas gas, Integer amount) {
        GasStack gasifyEntry = new GasStack(gas, amount);

        if (oredict != null)
            gasifyableItems.put(oredict, gasifyEntry);
        validGases.add(gas);
    }

    /**
     * Registers a new gas to be used at the Chemical Injection Chamber.
     * @param gas gases that can be used and accepted
     */
    public static void registerGasifyables(Gas gas) {
        validGases.add(gas);
    }

    /**
     * Returns gas associated to that item's oredict.
     * @param itemstack to be converted to gas
     * @return Gas output
     */
    public static GasStack getGasFromItem(ItemStack itemstack) {
        if (itemstack == null || itemstack.getItem() == null) {
            return null;
        }
        for (int id : OreDictionary.getOreIDs(itemstack)) {
            GasStack gas = gasifyableItems.get(OreDictionary.getOreName(id));
            if (gas != null) {
                return gas;
            }
        }
        return null;
    }

    /**
     * Returns the oredict associated to a gas.
     * @param gas type of gas to check its paired oredict
     * @return oredict associated to this gas
     */
    public static String getItemFromGas(Gas gas) {

        for (Map.Entry<String, GasStack> map : gasifyableItems.entrySet()) {
            if(map.getValue().getGas() == gas)
                return map.getKey();
        }
        return null;
    }


    /**
     * Defines which gases the Chemical Injection Chamber can accept.
     * @param gas type of gas to check validity
     * @return if block accepts gas
     */
    public static boolean isGasValidGasifyable(Gas gas) {
        return validGases.contains(gas);
    }
}
