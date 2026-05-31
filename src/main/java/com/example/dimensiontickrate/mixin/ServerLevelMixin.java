package com.example.dimensiontickrate.mixin;

import com.example.dimensiontickrate.TickrateManager;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void dimensiontickrate$skipFullTick(BooleanSupplier hasTimeLeft, CallbackInfo callbackInfo) {
        ServerLevel level = (ServerLevel) (Object) this;
        if (TickrateManager.shouldSkipFullTick(level)) {
            TickrateManager.tickPlayersDuringSkippedLevelTick(level);
            callbackInfo.cancel();
        }
    }
}
