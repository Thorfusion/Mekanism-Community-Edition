package mekanism.nuclear.client.radiation;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.awt.Rectangle;
import java.lang.reflect.Method;
import java.util.Map;

/** Reads Xaero's scaled HUD coordinates without requiring the minimap at runtime. */
@SideOnly(Side.CLIENT)
final class XaeroMinimapCompat
{
    private interface BoundsReader
    {
        Rectangle read(int scale) throws ReflectiveOperationException;
    }

    private static BoundsReader reader = findReader();

    private XaeroMinimapCompat()
    {
    }

    static Rectangle getBounds(int scale)
    {
        if (reader == null)
        {
            return null;
        }
        try
        {
            return reader.read(scale);
        }
        catch (ReflectiveOperationException | RuntimeException | LinkageError ignored)
        {
            // An incompatible minimap version must not break the radiation HUD.
            reader = null;
            return null;
        }
    }

    private static BoundsReader findReader()
    {
        if (!Loader.isModLoaded("XaeroMinimap"))
        {
            return null;
        }
        try
        {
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
                if (active == null || !Boolean.TRUE.equals(enabled.invoke(settings.invoke(instance))))
                {
                    return null;
                }
                // The interface's stored width is a default. The session knows the live size and zoom.
                Object view = ((Map<?, ?>)instances.invoke(active)).get(map);
                if (view == null)
                {
                    return null;
                }
                int size = (int)width.invoke(view, (double)scale);
                return new Rectangle((int)x.invoke(map), (int)y.invoke(map), size, size);
            };
        }
        catch (ReflectiveOperationException | RuntimeException | LinkageError ignored)
        {
            return null;
        }
    }
}
