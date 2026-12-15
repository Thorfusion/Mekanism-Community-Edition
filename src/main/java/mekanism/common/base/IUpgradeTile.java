package mekanism.common.base;

import mekanism.api.MekanismConfig.general;
import mekanism.common.tile.component.TileComponentUpgrade;

public interface IUpgradeTile
{
	public TileComponentUpgrade getComponent();

	default int getUpgradeModifier()
	{
		return general.maxUpgradeMultiplier;
	}
}
