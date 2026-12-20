package com.fdimo.thirdpersonmap;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(Constants.MOD_ID)
public class ThirdPersonMapMod {

    public ThirdPersonMapMod(IEventBus eventBus) {
        CommonClass.init();
    }
}
