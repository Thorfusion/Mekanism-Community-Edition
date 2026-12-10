package mekanism.nuclear.common;

import mekanism.nuclear.common.block.BlockIsotopicCentrifuge;
import mekanism.nuclear.common.block.BlockAntiprotonicNucleosynthesizer;
import mekanism.nuclear.common.block.BlockFissionReactorComponent;
import mekanism.nuclear.common.block.BlockFissionReactorLogicAdapter;
import mekanism.nuclear.common.block.BlockFissionReactorPort;
import mekanism.nuclear.common.block.BlockNuclearOre;
import mekanism.nuclear.common.block.BlockNuclearStorage;
import mekanism.nuclear.common.block.BlockRadioactiveWasteBarrel;
import mekanism.nuclear.common.block.BlockSPSCasing;
import mekanism.nuclear.common.block.BlockSPSPort;
import mekanism.nuclear.common.block.BlockSuperchargedCoil;
import mekanism.nuclear.common.content.fission.FissionReactorComponent;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.GameRegistry.ObjectHolder;
import net.minecraftforge.registries.IForgeRegistry;

@ObjectHolder(MekanismNuclear.MODID)
public final class NuclearBlocks {

    public static final Block IsotopicCentrifuge = new BlockIsotopicCentrifuge();
    public static final Block AntiprotonicNucleosynthesizer = new BlockAntiprotonicNucleosynthesizer();
    public static final Block RadioactiveWasteBarrel = new BlockRadioactiveWasteBarrel();
    public static final BlockNuclearOre UraniumOre = new BlockNuclearOre(NuclearOreType.URANIUM);
    public static final BlockNuclearOre FluoriteOre = new BlockNuclearOre(NuclearOreType.FLUORITE);
    public static final Block FluoriteBlock = new BlockNuclearStorage();
    public static final BlockNuclearOre LeadOre = new BlockNuclearOre(NuclearOreType.LEAD);
    public static final Block LeadBlock = new BlockNuclearStorage();
    public static final Block FissionReactorCasing = new BlockFissionReactorComponent(FissionReactorComponent.CASING);
    public static final Block FissionReactorPort = new BlockFissionReactorPort();
    public static final Block FissionReactorLogicAdapter = new BlockFissionReactorLogicAdapter();
    public static final Block FissionFuelAssembly = new BlockFissionReactorComponent(FissionReactorComponent.FUEL_ASSEMBLY);
    public static final Block ControlRodAssembly = new BlockFissionReactorComponent(FissionReactorComponent.CONTROL_ROD);
    public static final Block SPSCasing = new BlockSPSCasing();
    public static final Block SPSPort = new BlockSPSPort();
    public static final Block SuperchargedCoil = new BlockSuperchargedCoil();

    private NuclearBlocks() {
    }

    public static void registerBlocks(IForgeRegistry<Block> registry) {
        registry.register(IsotopicCentrifuge.setTranslationKey("IsotopicCentrifuge")
              .setRegistryName(new ResourceLocation(MekanismNuclear.MODID, "isotopic_centrifuge")));
        registry.register(AntiprotonicNucleosynthesizer.setTranslationKey("AntiprotonicNucleosynthesizer")
              .setRegistryName(new ResourceLocation(MekanismNuclear.MODID, "antiprotonic_nucleosynthesizer")));
        registry.register(RadioactiveWasteBarrel.setTranslationKey("RadioactiveWasteBarrel")
              .setRegistryName(new ResourceLocation(MekanismNuclear.MODID, "radioactive_waste_barrel")));
        registry.register(UraniumOre.setTranslationKey("UraniumOre")
              .setRegistryName(new ResourceLocation(MekanismNuclear.MODID, "uranium_ore")));
        registry.register(FluoriteOre.setTranslationKey("FluoriteOre")
              .setRegistryName(new ResourceLocation(MekanismNuclear.MODID, "fluorite_ore")));
        registry.register(FluoriteBlock.setTranslationKey("FluoriteBlock")
              .setRegistryName(new ResourceLocation(MekanismNuclear.MODID, "block_fluorite")));
        registry.register(LeadOre.setTranslationKey("LeadOre")
              .setRegistryName(new ResourceLocation(MekanismNuclear.MODID, "lead_ore")));
        registry.register(LeadBlock.setTranslationKey("LeadBlock")
              .setRegistryName(new ResourceLocation(MekanismNuclear.MODID, "block_lead")));
        registry.register(FissionReactorCasing.setTranslationKey("FissionReactorCasing")
              .setRegistryName(new ResourceLocation(MekanismNuclear.MODID, "fission_reactor_casing")));
        registry.register(FissionReactorPort.setTranslationKey("FissionReactorPort")
              .setRegistryName(new ResourceLocation(MekanismNuclear.MODID, "fission_reactor_port")));
        registry.register(FissionReactorLogicAdapter.setTranslationKey("FissionReactorLogicAdapter")
              .setRegistryName(new ResourceLocation(MekanismNuclear.MODID, "fission_reactor_logic_adapter")));
        registry.register(FissionFuelAssembly.setTranslationKey("FissionFuelAssembly")
              .setRegistryName(new ResourceLocation(MekanismNuclear.MODID, "fission_fuel_assembly")));
        registry.register(ControlRodAssembly.setTranslationKey("ControlRodAssembly")
              .setRegistryName(new ResourceLocation(MekanismNuclear.MODID, "control_rod_assembly")));
        registry.register(SPSCasing.setTranslationKey("SPSCasing")
              .setRegistryName(new ResourceLocation(MekanismNuclear.MODID, "sps_casing")));
        registry.register(SPSPort.setTranslationKey("SPSPort")
              .setRegistryName(new ResourceLocation(MekanismNuclear.MODID, "sps_port")));
        registry.register(SuperchargedCoil.setTranslationKey("SuperchargedCoil")
              .setRegistryName(new ResourceLocation(MekanismNuclear.MODID, "supercharged_coil")));
    }

    public static void registerItemBlocks(IForgeRegistry<Item> registry) {
        registry.register(new ItemBlock(IsotopicCentrifuge).setRegistryName(IsotopicCentrifuge.getRegistryName()));
        registry.register(new ItemBlock(AntiprotonicNucleosynthesizer)
              .setRegistryName(AntiprotonicNucleosynthesizer.getRegistryName()));
        registry.register(new ItemBlock(RadioactiveWasteBarrel).setRegistryName(RadioactiveWasteBarrel.getRegistryName()));
        ItemBlock uraniumOre = new ItemBlock(UraniumOre);
        uraniumOre.setRegistryName(UraniumOre.getRegistryName());
        ItemBlock fluoriteOre = new ItemBlock(FluoriteOre);
        fluoriteOre.setRegistryName(FluoriteOre.getRegistryName());
        registry.register(uraniumOre);
        registry.register(fluoriteOre);
        ItemBlock fluoriteBlock = new ItemBlock(FluoriteBlock);
        fluoriteBlock.setRegistryName(FluoriteBlock.getRegistryName());
        registry.register(fluoriteBlock);
        registerItemBlock(registry, FissionReactorCasing);
        registerItemBlock(registry, FissionReactorPort);
        registerItemBlock(registry, FissionReactorLogicAdapter);
        registerItemBlock(registry, FissionFuelAssembly);
        registerItemBlock(registry, ControlRodAssembly);
        registerItemBlock(registry, SPSCasing);
        registerItemBlock(registry, SPSPort);
        registerItemBlock(registry, SuperchargedCoil);
        Item leadOre = registerItemBlock(registry, LeadOre);
        Item leadBlock = registerItemBlock(registry, LeadBlock);
        NuclearOreDictionary.registerLeadBlocks(leadOre, leadBlock);
        NuclearOreDictionary.registerOreBlocks(uraniumOre, fluoriteOre, fluoriteBlock);
    }

    private static Item registerItemBlock(IForgeRegistry<Item> registry, Block block) {
        Item item = new ItemBlock(block).setRegistryName(block.getRegistryName());
        registry.register(item);
        return item;
    }
}
