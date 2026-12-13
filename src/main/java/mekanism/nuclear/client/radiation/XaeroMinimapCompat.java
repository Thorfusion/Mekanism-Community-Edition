package mekanism.nuclear.client.radiation;

import java.awt.Rectangle;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Reads Xaero's scaled HUD coordinates without requiring the minimap at runtime. */
@SideOnly(Side.CLIENT)
final class XaeroMinimapCompat {
    private interface BoundsReader {
        Rectangle read(int scale) throws ReflectiveOperationException;
    }

    private static BoundsReader reader = findReader();

    private XaeroMinimapCompat() {
    }

    static Rectangle getBounds(int scale) {
        if (reader == null) {
            return null;
        }
        try {
            return reader.read(scale);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            // An incompatible minimap version must not break the radiation HUD.
            reader = null;
            return null;
        }
    }

    private static BoundsReader findReader() {
        if (!Loader.isModLoaded("xaerominimap")) {
            return null;
        }
        try {
            try {
                return moduleReader(Class.forName("xaero.hud.minimap.BuiltInHudModules"));
            } catch (ClassNotFoundException legacy) {
                return interfaceReader();
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            return null;
        }
    }

    private static BoundsReader moduleReader(Class<?> modules) throws ReflectiveOperationException {
        Object module = modules.getField("MINIMAP").get(null);
        Method current = module.getClass().getMethod("getCurrentSession");
        Method enabled = current.getReturnType().getMethod("isActive");
        // The push state includes the final adjustments for screen edges and other HUD elements.
        Method bounds = module.getClass().getMethod("getPushState");
        Class<?> state = bounds.getReturnType();
        Field x = state.getField("x");
        Field y = state.getField("y");
        Field w = state.getField("w");
        Field h = state.getField("h");
        return scale -> {
            Object session = current.invoke(module);
            if (session == null || !Boolean.TRUE.equals(enabled.invoke(session))) {
                return null;
            }
            Object box = bounds.invoke(module);
            return box == null ? null : new Rectangle(x.getInt(box), y.getInt(box), w.getInt(box), h.getInt(box));
        };
    }

    private static BoundsReader interfaceReader() throws ReflectiveOperationException {
        Class<?> mod = Class.forName("xaero.minimap.XaeroMinimap");
        Object instance = mod.getField("instance").get(null);
        Object interfaces = mod.getMethod("getInterfaces").invoke(instance);
        Object map = interfaces.getClass().getMethod("getMinimapInterface").invoke(interfaces);
        Method settings = mod.getMethod("getSettings");
        Method enabled = settings.getReturnType().getMethod("getMinimap");
        Method x = map.getClass().getMethod("getX");
        Method y = map.getClass().getMethod("getY");
        Class<?> session = Class.forName("xaero.common.XaeroMinimapSession");
        Method current = session.getMethod("getCurrentSession");
        Method instances = session.getMethod("getInterfaceInstances");
        Method width = Class.forName("xaero.common.interfaces.InterfaceInstance").getMethod("getW", double.class);

        return scale -> {
            Object active = current.invoke(null);
            if (active == null || !Boolean.TRUE.equals(enabled.invoke(settings.invoke(instance)))) {
                return null;
            }
            Object view = ((Map<?, ?>)instances.invoke(active)).get(map);
            if (view == null) {
                return null;
            }
            int size = (int)width.invoke(view, (double)scale);
            return new Rectangle((int)x.invoke(map), (int)y.invoke(map), size, size);
        };
    }
}
