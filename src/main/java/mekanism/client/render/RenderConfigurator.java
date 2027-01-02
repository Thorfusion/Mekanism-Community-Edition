package mekanism.client.render;

import mekanism.api.transmitters.TransmissionType;
import mekanism.client.render.MekanismRenderer.DisplayInteger;
import mekanism.client.render.MekanismRenderer.GlowInfo;
import mekanism.client.render.MekanismRenderer.Model3D;
import mekanism.common.SideData;
import mekanism.common.base.ISideConfiguration;
import mekanism.common.config.MekanismConfig;
import mekanism.common.item.ItemConfigurator;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.transmitter.TileEntityDiversionTransporter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GLAllocation;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.opengl.GL11;

/** Render only the targeted face, independent of the number of visible machines. */
@SideOnly(Side.CLIENT)
public final class RenderConfigurator {
    private static final String[] DIVERSION_ICONS = {
          "minecraft:items/gunpowder", "minecraft:blocks/redstone_torch_on", "minecraft:blocks/redstone_torch_off"
    };

    @SubscribeEvent
    public void render(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.world == null || mc.player.world != mc.world) {
            return;
        }
        ItemStack held = mc.player.getHeldItemMainhand();
        if (held.isEmpty() || !(held.getItem() instanceof ItemConfigurator)) {
            return;
        }

        // The Configurator shows overlays beyond vanilla interaction reach.
        RayTraceResult hit = mc.player.rayTrace(8.0D, 1.0F);
        if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK || hit.sideHit == null) {
            return;
        }
        BlockPos pos = hit.getBlockPos();
        if (pos == null || !mc.world.isBlockLoaded(pos)) {
            return;
        }
        TileEntity tile = mc.world.getTileEntity(pos);
        if (tile == null || tile.isInvalid()) {
            return;
        }

        EnumFacing side = hit.sideHit;
        DisplayInteger display;
        SideData data = null;
        if (tile instanceof ISideConfiguration) {
            TransmissionType type = ((ItemConfigurator) held.getItem()).getState(held).getTransmission();
            data = getOverlayData((ISideConfiguration) tile, type, side);
            if (data == TileComponentConfig.EMPTY) {
                return;
            }
            DisplayInteger[] face = machines[side.ordinal()];
            if (face[type.ordinal()] == null) {
                face[type.ordinal()] = bake(side, MekanismRenderer.overlays.get(type), 0.001);
            }
            display = face[type.ordinal()];
        } else if (tile instanceof TileEntityDiversionTransporter && !MekanismConfig.current().client.opaqueTransmitters.val()) {
            // Diversion icons are visible in every Configurator mode.
            int mode = ((TileEntityDiversionTransporter) tile).modes[side.ordinal()];
            DisplayInteger[] face = diversions[side.ordinal()];
            if (mode < 0 || mode >= face.length) {
                return;
            }
            if (face[mode] == null) {
                face[mode] = bake(side, mc.getTextureMapBlocks().getAtlasSprite(DIVERSION_ICONS[mode]), 0);
            }
            display = face[mode];
        } else {
            return;
        }

        GlStateManager.pushMatrix();
        mc.entityRenderer.enableLightmap();
        GlowInfo glow = MekanismRenderer.enableGlow();
        try {
            GlStateManager.enableCull();
            GlStateManager.disableLighting();
            GlStateManager.shadeModel(GL11.GL_SMOOTH);
            GlStateManager.disableAlpha();
            GlStateManager.enableBlend();
            GlStateManager.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            mc.getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);
            GlStateManager.translate(pos.getX() - TileEntityRendererDispatcher.staticPlayerX,
                  pos.getY() - TileEntityRendererDispatcher.staticPlayerY, pos.getZ() - TileEntityRendererDispatcher.staticPlayerZ);
            if (data == null) {
                GlStateManager.color(1, 1, 1, 0.8F);
                GlStateManager.scale(0.5F, 0.5F, 0.5F);
                GlStateManager.translate(0.5F, 0.5F, 0.5F);
            } else {
                MekanismRenderer.color(data.color, 0.6F);
            }
            display.render();
        } finally {
            MekanismRenderer.resetColor();
            GlStateManager.disableBlend();
            GlStateManager.enableAlpha();
            GlStateManager.shadeModel(GL11.GL_FLAT);
            MekanismRenderer.disableGlow(glow);
            mc.entityRenderer.disableLightmap();
            GlStateManager.popMatrix();
        }
    }

    static SideData getOverlayData(ISideConfiguration machine, TransmissionType type, EnumFacing side) {
        if (type == null) {
            return TileComponentConfig.EMPTY;
        }
        TileComponentConfig config = machine.getConfig();
        return config != null && config.supports(type) ? config.getOutput(type, side, machine.getOrientation()) : TileComponentConfig.EMPTY;
    }

    // Bound the cache to one list per face and texture. A resource reload replaces atlas UVs.
    private final DisplayInteger[][] machines = new DisplayInteger[6][TransmissionType.values().length];
    private final DisplayInteger[][] diversions = new DisplayInteger[6][3];

    @SubscribeEvent
    public void onStitch(TextureStitchEvent.Pre event) {
        clear(machines);
        clear(diversions);
    }

    private static void clear(DisplayInteger[][] overlays) {
        for (DisplayInteger[] face : overlays) {
            for (int i = 0; i < face.length; i++) {
                if (face[i] != null) {
                    GLAllocation.deleteDisplayLists(face[i].display);
                    face[i] = null;
                }
            }
        }
    }

    private static DisplayInteger bake(EnumFacing side, TextureAtlasSprite icon, double inset) {
        Model3D model = new Model3D();
        model.baseBlock = Blocks.STONE;
        model.setTexture(icon);
        switch (side) {
            case DOWN:
                model.setBlockBounds(0, -0.01, 0, 1, -inset, 1);
                break;
            case UP:
                model.setBlockBounds(0, 1 + inset, 0, 1, 1.01, 1);
                break;
            case NORTH:
                model.setBlockBounds(0, 0, -0.01, 1, 1, -inset);
                break;
            case SOUTH:
                model.setBlockBounds(0, 0, 1 + inset, 1, 1, 1.01);
                break;
            case WEST:
                model.setBlockBounds(-0.01, 0, 0, -inset, 1, 1);
                break;
            case EAST:
                model.setBlockBounds(1 + inset, 0, 0, 1.01, 1, 1);
                break;
        }
        DisplayInteger display = DisplayInteger.createAndStart();
        try {
            MekanismRenderer.renderObject(model);
            // The cuboid renderer ends by enabling lighting. Record the restore in the list too.
            GlStateManager.disableLighting();
        } finally {
            DisplayInteger.endList();
        }
        return display;
    }
}
