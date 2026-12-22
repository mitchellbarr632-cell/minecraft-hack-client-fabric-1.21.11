package com.personal.client.module.client;

import com.personal.client.config.Config;
import com.personal.client.module.Category;
import com.personal.client.module.Module;
import com.personal.client.setting.ModeSetting;
import com.personal.client.util.InvUtil;

/** One-shot: Copy puts your whole config on the clipboard; Paste loads a config you copied. */
public class ConfigShare extends Module {
	private final ModeSetting action = addPinned(new ModeSetting("Action", "Copy", "Copy", "Paste"));

	public ConfigShare() {
		super("Config Share", "Copy or paste your settings. Switch it on to run.", Category.CLIENT);
	}

	@Override
	public void onEnable() {
		setEnabled(false);
		if (action.is("Copy")) {
			mc.keyboardHandler.setClipboard(Config.exportString());
			InvUtil.message("Config copied to the clipboard.");
		} else {
			boolean ok = Config.importString(mc.keyboardHandler.getClipboard());
			InvUtil.message(ok ? "Config loaded from the clipboard." : "Clipboard does not hold a valid config.");
		}
	}
}
