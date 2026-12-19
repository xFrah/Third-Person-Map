package com.fdimo.thirdpersonmaps;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(Constants.MOD_ID)
public class ThirdPersonMapsMod {

    public ThirdPersonMapsMod(IEventBus eventBus) {
        CommonClass.init();
    }
}
