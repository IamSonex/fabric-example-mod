package com.example.menusneak.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends ClientInput {
    @Unique private boolean menusneak$wasSneaking;
    @Unique private boolean menusneak$inMenu;
    @Unique private boolean menusneak$sneak;
    @Unique private boolean menusneak$keyWasDown;

    @Inject(method = "tick", at = @At("TAIL"))
    private void menusneak$keepSneaking(CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return;
        boolean toggle = client.options.toggleCrouch().get();

        if (client.screen == null) {
            if (menusneak$inMenu) {
                menusneak$inMenu = false;
                // Carry a change made in the menu over to the game's toggle state.
                // In toggle mode, setDown(true) flips the state.
                if (toggle && client.options.keyShift.isDown() != menusneak$sneak) {
                    client.options.keyShift.setDown(true);
                    menusneak$setShift(menusneak$sneak);
                }
            }
            menusneak$wasSneaking = keyPresses.shift();
            return;
        }

        // Only applies if you were sneaking, and not flying, when the menu opened.
        if (!menusneak$wasSneaking || client.player.getAbilities().flying) return;

        InputConstants.Key key = InputConstants.getKey(client.options.keyShift.saveString());
        boolean keyboard = key.getType() == InputConstants.Type.KEYSYM && key.getValue() >= 0;
        boolean down = keyboard && InputConstants.isKeyDown(client.getWindow(), key.getValue());

        if (!menusneak$inMenu) {
            menusneak$inMenu = true;
            menusneak$sneak = true;
            menusneak$keyWasDown = down;
        }

        if (keyboard) {
            if (!toggle) {
                menusneak$sneak = down; // hold: let go to stand up
            } else if (down && !menusneak$keyWasDown) {
                menusneak$sneak = !menusneak$sneak; // toggle: press to switch
            }
        }
        menusneak$keyWasDown = down;
        menusneak$setShift(menusneak$sneak);
    }

    @Unique
    private void menusneak$setShift(boolean shift) {
        Input old = keyPresses;
        keyPresses = new Input(old.forward(), old.backward(), old.left(), old.right(),
                old.jump(), shift, old.sprint());
    }
}
