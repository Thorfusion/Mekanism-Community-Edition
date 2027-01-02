package mekanism.ultimate.common.content.chemical;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import javax.annotation.Nullable;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;
import mekanism.ultimate.api.UltimateAPI;
import mekanism.ultimate.api.chemical.ChemicalKind;
import mekanism.ultimate.api.chemical.IChemicalHandlerCE;
import mekanism.ultimate.api.chemical.IChemicalTypeCE;
import mekanism.ultimate.api.recipe.IPigmentRecipes;
import mekanism.ultimate.common.capability.UltimateChemicalCapabilities;
import mekanism.ultimate.common.integration.mekanism.MekGasChemicalType;
import mekanism.ultimate.common.recipe.UltimatePigmentRecipes;
import mekanism.ultimate.common.util.ChemicalTransferUtilsCE;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;

/** Module-owned identity registry for facade chemicals not supplied by old Mek gases. */
public final class UltimateChemicalRegistry extends UltimateAPI {

    public static final UltimateChemicalRegistry INSTANCE = new UltimateChemicalRegistry();

    private final Map<ChemicalKind, Map<String, IChemicalTypeCE>> types = new EnumMap<>(ChemicalKind.class);

    private UltimateChemicalRegistry() {
        for (ChemicalKind kind : ChemicalKind.values()) {
            types.put(kind, new LinkedHashMap<>());
        }
        for (PigmentTypeCE pigment : PigmentTypeCE.values()) {
            register(pigment);
        }
    }

    @Override
    public synchronized <TYPE extends IChemicalTypeCE> TYPE register(TYPE type) {
        Objects.requireNonNull(type, "type");
        ChemicalKind kind = Objects.requireNonNull(type.getKind(), "kind");
        String name = Objects.requireNonNull(type.getRegistryName(), "registryName");
        if (name.length() > 256 || !name.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) {
            throw new IllegalArgumentException("Invalid chemical registry name: " + name);
        }
        if (kind == ChemicalKind.GAS) {
            throw new IllegalArgumentException("Register gases with GasRegistry");
        }
        Map<String, IChemicalTypeCE> byName = types.get(kind);
        IChemicalTypeCE existing = byName.putIfAbsent(name, type);
        if (existing != null && existing != type) {
            throw new IllegalArgumentException("Duplicate " + type.getKind() + " chemical: " + name);
        }
        return type;
    }

    @Override
    public ChemicalStackCE stack(IChemicalTypeCE type, long amount) {
        IChemicalTypeCE registered = resolve(type.getKind(), type.getRegistryName());
        if (registered == null) {
            throw new IllegalArgumentException("Unknown chemical: " + type.getRegistryName());
        }
        return new ChemicalStackCE(registered, amount);
    }

    @Nullable
    @Override
    public IChemicalHandlerCE itemHandler(ItemStack stack) {
        return stack != null && stack.getCount() == 1 ? ChemicalTransferUtilsCE.itemHandler(stack) : null;
    }

    @Nullable
    @Override
    public IChemicalHandlerCE tileHandler(TileEntity tile, @Nullable EnumFacing side) {
        if (tile == null || tile.isInvalid()) {
            return null;
        }
        Capability<IChemicalHandlerCE> capability = UltimateChemicalCapabilities.CHEMICAL_HANDLER_CAPABILITY;
        if (capability != null && tile.hasCapability(capability, side)) {
            return tile.getCapability(capability, side);
        }
        IChemicalHandlerCE handler = tile instanceof IChemicalHandlerCE ? (IChemicalHandlerCE) tile : null;
        return handler == null ? null : IChemicalHandlerCE.forSide(handler, side);
    }

    @Override
    public IPigmentRecipes pigments() {
        return UltimatePigmentRecipes.INSTANCE;
    }

    @Nullable
    @Override
    public synchronized IChemicalTypeCE resolve(ChemicalKind kind, String registryName) {
        if (kind == null || registryName == null || registryName.isEmpty()) {
            return null;
        }
        if (kind == ChemicalKind.GAS) {
            Gas gas = GasRegistry.getGas(registryName);
            if (gas != null) {
                return new MekGasChemicalType(gas);
            }
        }
        return types.get(kind).get(registryName);
    }
}
