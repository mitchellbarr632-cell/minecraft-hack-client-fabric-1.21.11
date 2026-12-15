package com.personal.client.render;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;

/**
 * A client-only copy of your own player, shown while Freecam is on (the game hides the real player
 * whenever the camera is not it). Never sent to the server and cannot be targeted by clicks.
 */
public class GhostPlayer extends RemotePlayer {
	public GhostPlayer(ClientLevel level, GameProfile profile) {
		super(level, profile);
	}

	public boolean isPickable() {
		return false;
	}

	public boolean shouldShowName() {
		return false;
	}
}
