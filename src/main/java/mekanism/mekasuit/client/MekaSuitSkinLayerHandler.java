package mekanism.mekasuit.client;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.Map;
import mekanism.mekasuit.common.item.ItemMekaSuitArmor;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Hides the player's head beneath the helmet and outer skin layers beneath the suit. */
@SideOnly(Side.CLIENT)
public final class MekaSuitSkinLayerHandler {

    public static final MekaSuitSkinLayerHandler INSTANCE = new MekaSuitSkinLayerHandler();

    private final Map<RenderPlayer, Deque<VisibilityState>> states = new IdentityHashMap<>();

    private MekaSuitSkinLayerHandler() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onRenderLivingPre(RenderLivingEvent.Pre event) {
        if (!(event.getEntity() instanceof EntityPlayer) || !(event.getRenderer() instanceof RenderPlayer)) {
            return;
        }
        EntityPlayer player = (EntityPlayer) event.getEntity();
        boolean hideHead = isMekaSuit(player.getItemStackFromSlot(EntityEquipmentSlot.HEAD));
        boolean hideUpperOuter = isMekaSuit(player.getItemStackFromSlot(EntityEquipmentSlot.CHEST));
        boolean hideLegOuter = isMekaSuit(player.getItemStackFromSlot(EntityEquipmentSlot.LEGS))
              || isMekaSuit(player.getItemStackFromSlot(EntityEquipmentSlot.FEET));
        RenderPlayer renderer = (RenderPlayer) event.getRenderer();
        if (!hideHead && !hideUpperOuter && !hideLegOuter && !states.containsKey(renderer)) {
            return;
        }

        // RenderPlayer fires its player pre-event before setModelVisibilities, so
        // hiding these parts there is immediately undone. RenderLivingEvent.Pre
        // runs from the subsequent super call, after vanilla has reset them.
        VisibilityState state = new VisibilityState(event, renderer.getMainModel(), hideHead, hideUpperOuter, hideLegOuter);
        states.computeIfAbsent(renderer, ignored -> new ArrayDeque<>()).push(state);
        state.hideCoveredParts();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRenderLivingPost(RenderLivingEvent.Post event) {
        if (event.getRenderer() instanceof RenderPlayer) {
            RenderPlayer renderer = (RenderPlayer) event.getRenderer();
            Deque<VisibilityState> stack = states.get(renderer);
            if (stack != null && stack.peek().event.getEntity() == event.getEntity()) {
                finishRender(renderer, stack);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRenderPlayerPost(RenderPlayerEvent.Post event) {
        RenderPlayer renderer = event.getRenderer();
        Deque<VisibilityState> stack = states.get(renderer);
        if (stack != null) {
            // A later listener may cancel Living.Pre after we hid the head. Forge
            // skips Living.Post in that case but still fires the outer Player.Post.
            VisibilityState state = stack.peek();
            if (state.event.getEntity() == event.getEntityPlayer() && state.event.isCanceled()) {
                finishRender(renderer, stack);
            } else {
                // A nested player render may have reset this shared model's flags.
                state.hideCoveredParts();
            }
        }
    }

    private void finishRender(RenderPlayer renderer, Deque<VisibilityState> stack) {
        stack.pop().restore();
        if (stack.isEmpty()) {
            states.remove(renderer);
        } else {
            stack.peek().hideCoveredParts();
        }
    }

    private static boolean isMekaSuit(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof ItemMekaSuitArmor;
    }

    private static final class VisibilityState {

        private final RenderLivingEvent.Pre event;
        private final ModelPlayer model;
        private final boolean hideHead;
        private final boolean hideUpperOuter;
        private final boolean hideLegOuter;
        private final boolean head;
        private final boolean headwear;
        private final boolean bodyWear;
        private final boolean leftArmWear;
        private final boolean rightArmWear;
        private final boolean leftLegWear;
        private final boolean rightLegWear;

        private VisibilityState(RenderLivingEvent.Pre event, ModelPlayer model, boolean hideHead, boolean hideUpperOuter, boolean hideLegOuter) {
            this.event = event;
            this.model = model;
            this.hideHead = hideHead;
            this.hideUpperOuter = hideUpperOuter;
            this.hideLegOuter = hideLegOuter;
            head = model.bipedHead.showModel;
            headwear = model.bipedHeadwear.showModel;
            bodyWear = model.bipedBodyWear.showModel;
            leftArmWear = model.bipedLeftArmwear.showModel;
            rightArmWear = model.bipedRightArmwear.showModel;
            leftLegWear = model.bipedLeftLegwear.showModel;
            rightLegWear = model.bipedRightLegwear.showModel;
        }

        private void hideCoveredParts() {
            if (hideHead) {
                model.bipedHead.showModel = false;
                model.bipedHeadwear.showModel = false;
            }
            if (hideUpperOuter) {
                model.bipedBodyWear.showModel = false;
                model.bipedLeftArmwear.showModel = false;
                model.bipedRightArmwear.showModel = false;
            }
            if (hideLegOuter) {
                model.bipedLeftLegwear.showModel = false;
                model.bipedRightLegwear.showModel = false;
            }
        }

        private void restore() {
            model.bipedHead.showModel = head;
            model.bipedHeadwear.showModel = headwear;
            model.bipedBodyWear.showModel = bodyWear;
            model.bipedLeftArmwear.showModel = leftArmWear;
            model.bipedRightArmwear.showModel = rightArmWear;
            model.bipedLeftLegwear.showModel = leftLegWear;
            model.bipedRightLegwear.showModel = rightLegWear;
        }
    }
}
