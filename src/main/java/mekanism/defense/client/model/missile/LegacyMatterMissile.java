package defense.client.model.missile;

import net.minecraft.client.model.ModelRenderer;

/** The two original T4 texture layouts share an airframe and use different nose assemblies. */
final class LegacyMatterMissile extends ModelMissileBase
{
    LegacyMatterMissile(boolean redMatter)
    {
        textureWidth = 128;
        textureHeight = 128;
        part(27, 0, 8, 10, 14, -8, 14, -2, 0, 0.7853982F, 0);
        part(27, 0, 8, 10, 14, 2, 14, -8, 0, -0.7853982F, 0);
        part(36, 47, 21, 11, 2, -8, 13, 7, 0, 0.7853982F, 0);
        part(36, 47, 21, 11, 2, -7, 13, -8, 0, -0.7853982F, 0);
        part(0, 0, 6, 40, 6, -3, -26, -3, 0, 0, 0);
        part(27, 25, 10, 10, 10, -5, 4, -5, 0, 0, 0);
        part(72, 31, 8, 4, 8, -4, -30, -4, 0, 0, 0);
        part(72, 17, 2, 6, 6, -1, -23, -8, 0.7853982F, 0, 0);
        part(72, 8, 6, 6, 2, -8, -23, -1, 0, 0, -0.7853982F);
        part(72, 8, 6, 6, 2, -1, -23, 8, 0, 1.570796F, -0.7853982F);
        part(72, 0, 16, 5, 2, -8, -23, -1, 0, 0, 0);
        part(72, 0, 16, 5, 2, -1, -23, 8, 0, 1.570796F, 0);
        part(0, 103, 16, 10, 4, -8, 14, -2, 0, 0, 0);
        part(0, 76, 4, 10, 16, -2, 14, -8, 0, 0, 0);
        part(0, 47, 3, 14, 14, 6, 13, -8, 0.7853982F, -0.7853982F, 0);
        part(0, 47, 3, 14, 14, 8, 13, 6, 0.7853982F, -2.356194F, 0);

        if (redMatter)
        {
            part(89, 17, 2, 6, 2, -1, -35, 4, 0, 0, 0);
            part(89, 17, 2, 6, 2, 4, -35, -1, 0, 0, 0);
            part(89, 17, 2, 6, 2, -6, -35, -1, 0, 0, 0);
            part(89, 17, 2, 6, 2, -1, -35, -6, 0, 0, 0);
            part(103, 8, 1, 6, 2, -2, -39, -1, 0, 0, 0.6108652F);
            part(103, 8, 1, 6, 2, 1, -39, -1, 0, 0, -0.6108652F);
            part(96, 8, 2, 6, 1, -1, -39, -2, -0.6108652F, 0, 0);
            part(96, 8, 2, 6, 1, -1, -39, 1, 0.6108652F, 0, 0);
            part(110, 0, 4, 2, 4, -2, -40, -2, 0, 0, 0);
            part(84, 46, 10, 5, 10, -5, -34, -5, 0, 0, 0);
            part(110, 8, 2, 8, 2, -1, -42, -1, 0, 0, 0);
            part(72, 8, 6, 6, 2, 8, -23, 1, 0, -3.141593F, -0.7853982F);
        }
        else
        {
            part(89, 8, 2, 5, 1, -1, -35, 3, 0, 0, 0);
            part(89, 8, 1, 5, 2, 3, -35, -1, 0, 0, 0);
            part(89, 8, 1, 5, 2, -4, -35, -1, 0, 0, 0);
            part(89, 8, 2, 5, 1, -1, -35, -4, 0, 0, 0);
            part(103, 8, 1, 5, 2, -2, -39, -1, 0, 0, 0.4014257F);
            part(103, 8, 1, 5, 2, 1, -39, -1, 0, 0, -0.4014257F);
            part(96, 8, 2, 5, 1, -1, -39, -2, -0.4014257F, 0, 0);
            part(96, 8, 2, 5, 1, -1, -39, 1, 0.4014257F, 0, 0);
            part(110, 0, 4, 1, 4, -2, -40, -2, 0, 0, 0);
            part(110, 19, 4, 5, 4, -2, -35, -2, 0, 0, 0);
            part(110, 8, 2, 8, 2, -1, -43, -1, 0, 0, 0);
            part(72, 8, 6, 6, 2, 8, -23, 1, 0, -3.141593F, 0.7853982F);
        }
    }

    private void part(int textureX, int textureY, int width, int height, int depth,
                      float x, float y, float z, float angleX, float angleY, float angleZ)
    {
        ModelRenderer part = new ModelRenderer(this, textureX, textureY);
        part.addBox(0, 0, 0, width, height, depth);
        part.setRotationPoint(x, y, z);
        part.rotateAngleX = angleX;
        part.rotateAngleY = angleY;
        part.rotateAngleZ = angleZ;
    }

    @Override
    public void render(float scale)
    {
        for (Object part : boxList)
        {
            ((ModelRenderer) part).render(scale);
        }
    }
}
