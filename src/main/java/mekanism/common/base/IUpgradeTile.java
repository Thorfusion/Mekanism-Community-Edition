package mekanism.common.base;

import mekanism.common.config.MekanismConfig;
import mekanism.common.tile.component.TileComponentUpgrade;

public interface IUpgradeTile {

    TileComponentUpgrade getComponent();

    default int getUpgradeModifier() {
        return MekanismConfig.current().general.maxUpgradeMultiplier.val();
    }
}