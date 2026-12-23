package com.fdimo.shulkerpiston;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(Constants.MOD_ID)
public class ShulkerPistonMod {

    public ShulkerPistonMod(IEventBus eventBus) {
        CommonClass.init();
    }
}
