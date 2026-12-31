package net.multyfora.sta.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.multyfora.sta.pipe.SteamNetwork;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

@Mixin(value = LevelChunk.class, remap = false)
public abstract class LevelChunkSteamMixin {

    @Inject(method = "setBlockState", at = @At("RETURN"))
    private void sta$invalidateSteam(BlockPos pos, BlockState state, boolean moving,
            CallbackInfoReturnable<BlockState> result) {
        if (result.getReturnValue() != null) {
            SteamNetwork.changed(((LevelChunk) (Object) this).getLevel(), pos);
        }
    }
}
