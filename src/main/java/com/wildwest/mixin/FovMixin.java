package com.wildwest.mixin;

import com.wildwest.GunItem;
import com.wildwest.WildWest;

import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zooms in while aiming (sneaking with a gun). */
@Mixin(AbstractClientPlayer.class)
public class FovMixin {
	@Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true, require = 0)
	private void wildwest$aim(CallbackInfoReturnable<Float> cir) {
		AbstractClientPlayer player = (AbstractClientPlayer) (Object) this;
		if (player.isShiftKeyDown() && player.getMainHandItem().getItem() instanceof GunItem) {
			float zoom = player.getMainHandItem().is(WildWest.RIFLE) ? 0.45F : 0.75F;
			cir.setReturnValue(cir.getReturnValueF() * zoom);
		}
	}
}
