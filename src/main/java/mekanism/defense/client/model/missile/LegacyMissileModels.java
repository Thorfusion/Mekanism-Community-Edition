package defense.client.model.missile;

import defense.common.explosion.Explosion;

/** Missile airframes used by resource packs made for the original texture layouts. */
public final class LegacyMissileModels
{
    private LegacyMissileModels() {}

    public static ModelMissileBase create(Explosion missile)
    {
        switch (missile.getUnlocalizedName())
        {
            case "fragmentation": return new ModelFragmentationMissile();
            case "contagious": return new ModelContagiousMissile();
            case "sonic": return new ModelSonicMissile();
            case "breaching": return new ModelBreachingMissile();
            case "rejuvenation": return new ModelRegenMissile();
            case "thermobaric": return new ModelThermobaricMissile();
            case "nuclear": return new ModelNuclearMissile();
            case "emp": return new ModelEMPMissile();
            case "exothermic": return new ModelExothermicMissile();
            case "endothermic": return new ModelEndothermicMissile();
            case "antiGravitational": return new ModelAntiGravitationalMissile();
            case "hypersonic": return new ModelHypersonicMissile();
            case "antiBallistic": return new ModelAntiMissileMissile();
            case "cluster":
            case "nuclearCluster": return new ModelClusterMissile();
            case "antimatter": return new LegacyMatterMissile(false);
            case "redMatter": return new LegacyMatterMissile(true);
            default: return missile.getMissileModel();
        }
    }
}
