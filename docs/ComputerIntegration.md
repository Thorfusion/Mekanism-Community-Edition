# Computer monitoring

Connect an OpenComputers Adapter to a machine, port or logic adapter. In ComputerCraft, connect a peripheral cable or place the computer next to the block. Both integrations use the same method names. The new readings take no arguments. Existing operations keep their original method order.

## Reading a fission reactor with OpenComputers

```lua
local component = require("component")
local address = component.list("fission_reactor_port", true)()
             or component.list("fission_reactor_logic_adapter", true)()
assert(address, "Connect an adapter to a reactor port or logic adapter")
local reactor = component.proxy(address)

if reactor.isFormed() then
  print("Fuel (mB)", reactor.getFuel(), "/", reactor.getFuelCapacity())
  print("Waste (mB)", reactor.getWaste(), "/", reactor.getWasteCapacity())
  print("Temperature (K)", reactor.getTemperature())
  print("Actual burn (mB/t)", reactor.getLastBurnRate())
else
  print("Reactor unformed or controller unavailable")
end
```

Use `component.methods(address)` to discover the available methods. In ComputerCraft, use `peripheral.getMethods(side)` and `peripheral.wrap(side)`. For multiple machines, select a specific address or side. Poll only the values your display needs.

### Reactor ports and logic adapters

Both `fission_reactor_port` and `fission_reactor_logic_adapter` read the same controller. `isFormed()` returns false if the controller is unavailable. Check it before displaying the other values. A read does not load a missing controller chunk.

| Reading | Methods |
| --- | --- |
| State | `isFormed`, `isActive`, `isForceDisabled`, `getMode` |
| Heat and damage | `getTemperature` in K, `getEnvironmentLoss` in K/t, `getDamage` in percent |
| Fuel and waste in mB | `getFuel`, `getFuelCapacity`, `getWaste`, `getWasteCapacity` |
| Coolant | `getCoolant`, `getCoolantCapacity`, `getCoolantType`, `getHeatedCoolant`, `getHeatedCoolantCapacity`, `getHeatedCoolantType` |
| Processing | `getBurnRate` for the setpoint, `getLastBurnRate` for actual use, `getMaxBurnRate`, `getLastBoilRate` in mB/t and `getBoilEfficiency` as a fraction |
| Structure | `getWidth`, `getHeight`, `getLength`, `getFuelAssemblies`, `getControlRods` |
| Connection | `isController` on ports, `isOutputting` on logic adapters |

### SPS, radiation and other Nuclear machines

- `sps_port` exposes `isFormed`, `isController`, `isOutput`, `getCoils`, `getPolonium`, `getPoloniumCapacity`, `getAntimatter`, `getAntimatterCapacity`, `getEnergyUsage`, `getProcessedThisTick`, `getProcessRate` and `getProgress`. The port's own buffer is available through `getPortEnergy` and `getPortEnergyCapacity`.
- `radioactive_waste_barrel` exposes `getChemical`, `getStored`, `getCapacity`, `getProcessTicks` and `isEjecting`. The last value indicates whether downward ejection is enabled.
- `isotopic_centrifuge` exposes power, `isActive` and both input and output tank readings.
- `antiprotonic_nucleosynthesizer` exposes power, `isActive`, `getProgress` and input tank readings.

The fission port, logic adapter, SPS port and waste barrel expose `getRadiationLevel` at the connected block. Always check `getRadiationBackend` for the units. `MEKANISM` uses Sv/h and `DISABLED` returns zero. See the [radiation API](RadiationAPI.md).

### DefenseTech

The module’s existing computer connections also report `getRadiationLevel`, `getRadiationBackend`, `getEnergyJoules` and `getMaxEnergyJoules`. These are read-only. Without Nuclear, the radiation level is zero and the backend is `DISABLED`.

## Machine and tank readings

Use `getEnergyJoules` and `getMaxEnergyJoules` for stored energy and capacity. The shorter `getEnergy` and `getMaxEnergy` names are also available. When several drivers share one adapter, a ComputerCraft bridge can supply `getEnergy` in RF. Mixing units gives an incorrect fill percentage. Power consumption uses J/t. Stored chemicals and fluids use mB. Empty tanks return an empty registry name. Progress is a fraction from 0 to 1 except for Factory operations, which report ticks.

| Group | Methods |
| --- | --- |
| Power | `getEnergyJoules`, `getMaxEnergyJoules`, `getEnergyUsage` |
| Input tank | `getInputChemical`, `getInputStored`, `getInputCapacity` |
| Output tank | `getOutputChemical`, `getOutputStored`, `getOutputCapacity` |
| Mixer inputs | `getLeftChemical`, `getLeftStored`, `getLeftCapacity`, `getRightChemical`, `getRightStored`, `getRightCapacity` |
| Fluid tank | `getFluidName`, `getFluidAmount`, `getFluidCapacity` |

| Block or component | Available readings |
| --- | --- |
| `nutritional_liquifier` | Power, fluid tank, `isActive`, `getProgress` |
| `pigment_extractor` | Power, output tank, `isActive`, `getProgress` |
| `pigment_mixer` | Power, mixer inputs, output tank, `isActive` |
| `painting_machine` | Power, input tank, `isActive`, `getProgress` |
| `dimensional_stabilizer` | Power, `isActive`, `getRequiredEnergy` in J/t, `getSelectedChunks` for the configured count and `getChunksLoaded` for the chunks held by the current Forge ticket. Forge limits can reduce that count to fewer than selected. Without a ticket it is zero. |
| `industrial_alarm` | `isActive` |
| `modification_station` | Power, `getOperatingTicks`, `getTicksRequired`, `getProgress` |
| `personal_chest`, `personal_barrel` | `isPublic`, `getSlots`, `getUsedSlots`. Occupancy returns -1 for private or trusted storage. Item identities and contents stay hidden. |
| `fluid_tank` | Fluid tank readings and `getEditMode` |
| Chemical Tanks | `getCapacity`, `getStored`, `getChemical`, `getDumpingMode`, `getTier` |
| Gas Tanks | `getMaxGas`, `getStoredGas`, `getGasName`, `getDumpingMode`. The older `getGas` method still returns a GasStack when filled. Use the registry name for scripts. |
| Factories including Ultimate | `getOperationCount`, `getTicksRequired`, `isActive`, `getEnergyJoules`, `getMaxEnergyJoules`, `getEnergyNeeded`, `facing`, `getProgress(index)`, `canOperate(index)`. The operation index is an integer from zero through `getOperationCount() - 1`. |

Existing component names can include the tier or factory recipe. For example, the basic chemical tank is `basic_chemical_tank` in English.

### Industrial Turbine

Connect to a valve and check `isFormed` first. The `industrial_turbine` component reports `getSteam`, `getSteamCapacity`, `getSteamInput`, `getFlowRate`, `getMaxFlow`, `getCondensateCapacity`, `getDumpingMode`, `getEnergyJoules` and `getMaxEnergyJoules`. Unformed turbines return `"Unformed"` for these readings. Input is the previous tick's accepted steam. Flow measures steam processed that tick. Maximum flow uses the server's disperser count and vent limit.

## Java API

Use the matching CE `-API.jar` as a compile-only dependency. The interfaces ship in Core and work without either computer mod. Call from the logical server thread. Prefer named calls because an ordinal belongs to a specific method list.

```java
import mekanism.api.computer.IComputerPeripheral;

class Display {
    static Long readFuel(Object tile) throws Exception {
        if (!(tile instanceof IComputerPeripheral)) {
            return null;
        }
        IComputerPeripheral device = (IComputerPeripheral) tile;
        String name = device.getComputerName();
        if (!"fission_reactor_port".equals(name) && !"fission_reactor_logic_adapter".equals(name)) {
            return null;
        }
        if (!Boolean.TRUE.equals(device.invoke("isFormed")[0])) {
            return null;
        }
        return ((Number) device.invoke("getFuel")[0]).longValue();
    }
}
```

Call `getComputerName()` for the component's base name. Use `getMethods()` to discover supported names. The named `invoke` overload rejects unknown names with `NoSuchMethodException`. Existing peripherals can also have actions, so only invoke methods you intend to call.

For a new read-only tile, implement `IComputerMonitor` and return a shared table from `getComputerMethods()`. Register one getter for each number, string or boolean. The table stores functions and reads current values on demand. ComputerCraft runs new peripherals on the server thread by default. Only override `requiresServerThread(index)` for a method that is safe to run on a worker thread.

```java
import mekanism.api.computer.ComputerMethods;
import mekanism.api.computer.IComputerMonitor;
import net.minecraft.tileentity.TileEntity;

class Meter extends TileEntity implements IComputerMonitor {
    private static final ComputerMethods<Meter> METHODS =
          ComputerMethods.builder(Meter.class, "example_meter")
                .add("getCount", tile -> tile.count)
                .build();

    private int count;

    @Override
    public ComputerMethods<Meter> getComputerMethods() {
        return METHODS;
    }
}
```
