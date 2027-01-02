package mekanism.client.render;

import codechicken.multipart.PartMap;
import codechicken.multipart.TMultiPart;
import codechicken.multipart.TileMultipart;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import mekanism.api.MekanismConfig.mekce_client;
import mekanism.api.transmitters.TransmissionType;
import mekanism.client.render.MekanismRenderer.DisplayInteger;
import mekanism.client.render.MekanismRenderer.Model3D;
import mekanism.common.SideData;
import mekanism.common.base.ISideConfiguration;
import mekanism.common.item.ItemConfigurator;
import mekanism.common.multipart.PartDiversionTransporter;
import mekanism.common.tile.component.TileComponentConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.util.ForgeDirection;
import org.lwjgl.opengl.GL11;

/** Render only the targeted face, independent of the number of visible machines. */
@SideOnly(Side.CLIENT)
public final class RenderConfigurator {
    @SubscribeEvent
    public void render(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null || mc.thePlayer.worldObj != mc.theWorld) {
            return;
        }
        ItemStack held = mc.thePlayer.getCurrentEquippedItem();
        if (held == null || !(held.getItem() instanceof ItemConfigurator)) {
            return;
        }

        // The Configurator shows overlays beyond vanilla interaction reach.
        MovingObjectPosition hit = mc.thePlayer.rayTrace(8.0D, 1.0F);
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK
              || hit.sideHit < 0 || hit.sideHit >= 6 || !mc.theWorld.blockExists(hit.blockX, hit.blockY, hit.blockZ)) {
            return;
        }
        TileEntity tile = mc.theWorld.getTileEntity(hit.blockX, hit.blockY, hit.blockZ);
        if (tile == null || tile.isInvalid()) {
            return;
        }

        ForgeDirection side = ForgeDirection.getOrientation(hit.sideHit);
        DisplayInteger display;
        SideData data = null;
        boolean itemTexture = false;
        if (tile instanceof ISideConfiguration) {
            TransmissionType type = ((ItemConfigurator) held.getItem()).getState(held).getTransmission();
            data = getOverlayData((ISideConfiguration) tile, type, hit.sideHit);
            if (data == TileComponentConfig.EMPTY) {
                return;
            }
            DisplayInteger[] face = machines[hit.sideHit];
            if (face[type.ordinal()] == null) {
                face[type.ordinal()] = bake(side, MekanismRenderer.overlays.get(type));
            }
            display = face[type.ordinal()];
        } else if (tile instanceof TileMultipart && !mekce_client.opaqueTransmitters) {
            // Diversion icons are visible in every Configurator mode.
            TMultiPart part = ((TileMultipart) tile).partMap(PartMap.CENTER.i);
            if (!(part instanceof PartDiversionTransporter)) {
                return;
            }
            PartDiversionTransporter transporter = (PartDiversionTransporter) part;
            if (!RenderPartTransmitter.getInstance().shouldRenderDynamicContents(transporter)) {
                return;
            }
            int mode = transporter.modes[hit.sideHit];
            DisplayInteger[] face = diversions[hit.sideHit];
            if (mode < 0 || mode >= face.length) {
                return;
            }
            itemTexture = mode == 0;
            if (face[mode] == null) {
                IIcon icon = itemTexture ? Items.gunpowder.getIcon(new ItemStack(Items.gunpowder), 0)
                      : (mode == 1 ? Blocks.redstone_torch : Blocks.unlit_redstone_torch).getIcon(0, 0);
                face[mode] = bake(side, icon);
            }
            display = face[mode];
        } else {
            return;
        }

        GL11.glPushMatrix();
        MekanismRenderer.blendOn();
        mc.entityRenderer.enableLightmap(event.partialTicks);
        MekanismRenderer.glowOn();
        try {
            GL11.glEnable(GL11.GL_CULL_FACE);
            GL11.glDisable(GL11.GL_LIGHTING);
            mc.getTextureManager().bindTexture(itemTexture ? MekanismRenderer.getItemsTexture() : MekanismRenderer.getBlocksTexture());
            GL11.glTranslated(hit.blockX - TileEntityRendererDispatcher.staticPlayerX,
                  hit.blockY - TileEntityRendererDispatcher.staticPlayerY, hit.blockZ - TileEntityRendererDispatcher.staticPlayerZ);
            if (data == null) {
                GL11.glColor4f(1, 1, 1, 0.8F);
                GL11.glScalef(0.5F, 0.5F, 0.5F);
                GL11.glTranslatef(0.5F, 0.5F, 0.5F);
            } else {
                MekanismRenderer.color(data.color, 0.6F);
            }
            display.render();
        } finally {
            MekanismRenderer.glowOff();
            mc.entityRenderer.disableLightmap(event.partialTicks);
            MekanismRenderer.blendOff();
            GL11.glPopMatrix();
        }
    }

    static SideData getOverlayData(ISideConfiguration machine, TransmissionType type, int side) {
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
                    face[i].delete();
                    face[i] = null;
                }
            }
        }
    }

    private static DisplayInteger bake(ForgeDirection side, IIcon icon) {
        Model3D model = new Model3D();
        model.baseBlock = Blocks.stone;
        model.setTexture(icon);
        switch (side) {
            case DOWN:
                model.setBlockBounds(0, -0.01, 0, 1, 0, 1);
                break;
            case UP:
                model.setBlockBounds(0, 1, 0, 1, 1.01, 1);
                break;
            case NORTH:
                model.setBlockBounds(0, 0, -0.01, 1, 1, 0);
                break;
            case SOUTH:
                model.setBlockBounds(0, 0, 1, 1, 1, 1.01);
                break;
            case WEST:
                model.setBlockBounds(-0.01, 0, 0, 0, 1, 1);
                break;
            case EAST:
                model.setBlockBounds(1, 0, 0, 1.01, 1, 1);
                break;
        }
        DisplayInteger display = DisplayInteger.createAndStart();
        try {
            MekanismRenderer.renderObject(model);
        } finally {
            DisplayInteger.endList();
        }
        return display;
    }
}
