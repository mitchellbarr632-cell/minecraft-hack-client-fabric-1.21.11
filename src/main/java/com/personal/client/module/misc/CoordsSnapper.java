package com.personal.client.module.misc;

import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.util.InvUtil;

/** One-shot (bind a key): copies your coordinates to the clipboard. */
public class CoordsSnapper extends Module {
	public CoordsSnapper() {
		super("Coords Snapper", "Copies your X Y Z to the clipboard. Bind a key.", Category.MISC);
	}

	@Override
	public void onEnable() {
		setEnabled(false);
		if (mc.player == null) {
			return;
		}
		String s = mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ();
		mc.keyboardHandler.setClipboard(s);
		InvUtil.message("Copied " + s);
	}
}
