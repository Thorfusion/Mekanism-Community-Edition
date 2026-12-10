package mekanism.mekasuit.client;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.IdentityHashMap;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import mekanism.mekasuit.common.item.ItemMekaSuitArmor;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;

/** Hides the vanilla head and hat while a MekaSuit helmet is worn. */
@SideOnly(Side.CLIENT)
public final class MekaSuitSkinLayerHandler
{
    public static final MekaSuitSkinLayerHandler INSTANCE =
          new MekaSuitSkinLayerHandler();

    private final Map<RenderPlayer, Deque<VisibilityState>> previousVisibility =
          new IdentityHashMap<RenderPlayer, Deque<VisibilityState>>();

    private MekaSuitSkinLayerHandler()
    {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderLivingPre(RenderLivingEvent.Pre event)
    {
        if (!(event.entity instanceof EntityPlayer)
              || !(event.renderer instanceof RenderPlayer))
        {
            return;
        }
        EntityPlayer player = (EntityPlayer)event.entity;
        ItemStack helmet = player.getCurrentArmor(3);
        boolean hideHead = helmet != null && helmet.getItem() instanceof ItemMekaSuitArmor;
        RenderPlayer renderer = (RenderPlayer)event.renderer;
        Deque<VisibilityState> states = previousVisibility.get(renderer);
        if (!hideHead && states == null)
        {
            return;
        }

        ModelRenderer head = renderer.modelBipedMain.bipedHead;
        ModelRenderer headwear = renderer.modelBipedMain.bipedHeadwear;
        if (states == null)
        {
            states = new ArrayDeque<VisibilityState>();
            previousVisibility.put(renderer, states);
        }
        states.push(new VisibilityState(event, head, headwear));
        if (hideHead)
        {
            head.showModel = false;
            headwear.showModel = false;
        }
        else
        {
            // A nested bare player uses the same renderer. Draw its original skin.
            states.getLast().restore();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRenderLivingPost(RenderLivingEvent.Post event)
    {
        if (event.renderer instanceof RenderPlayer)
        {
            RenderPlayer renderer = (RenderPlayer)event.renderer;
            Deque<VisibilityState> states = previousVisibility.get(renderer);
            if (states != null && states.peek().event.entity == event.entity)
            {
                restore(renderer, states);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRenderPlayerPost(RenderPlayerEvent.Post event)
    {
        // Forge skips Living.Post if another mod cancels Living.Pre, but still fires Player.Post.
        Deque<VisibilityState> states = previousVisibility.get(event.renderer);
        if (states != null && states.peek().event.entity == event.entityPlayer && states.peek().event.isCanceled())
        {
            restore(event.renderer, states);
        }
    }

    private void restore(RenderPlayer renderer, Deque<VisibilityState> states)
    {
        states.pop().restore();
        if (states.isEmpty())
        {
            previousVisibility.remove(renderer);
        }
    }

    private static final class VisibilityState
    {
        private final RenderLivingEvent.Pre event;
        private final ModelRenderer head;
        private final ModelRenderer headwear;
        private final boolean headVisible;
        private final boolean headwearVisible;

        private VisibilityState(RenderLivingEvent.Pre event, ModelRenderer head, ModelRenderer headwear)
        {
            this.event = event;
            this.head = head;
            this.headwear = headwear;
            headVisible = head.showModel;
            headwearVisible = headwear.showModel;
        }

        private void restore()
        {
            head.showModel = headVisible;
            headwear.showModel = headwearVisible;
        }
    }
}
