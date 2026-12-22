package com.personal.client;

import com.personal.client.config.Config;
import com.personal.client.module.ModuleManager;
import com.personal.client.render.RenderUtil;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PersonalClient implements ClientModInitializer {
	public static final String MOD_ID = "personalclient";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeClient() {
		RenderUtil.init();

		ModuleManager mm = ModuleManager.INSTANCE;
		mm.init();
		Config.load();

		com.personal.client.command.ClientCommands.register();

		ClientTickEvents.END_CLIENT_TICK.register(client -> mm.tick());

		// 3D: all ESP boxes are collected into one buffer and drawn once per frame.
		WorldRenderEvents.BEFORE_TRANSLUCENT.register(context -> {
			Minecraft mc = Minecraft.getInstance();
			if (mc.level == null || mc.player == null) {
				return;
			}
			var cam = context.worldState().cameraRenderState.pos;
			RenderUtil.begin(context.matrices().last().pose(), cam);
			try {
				mm.renderWorld(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
			} finally {
				RenderUtil.end();
			}
		});

		// 2D: text overlays (nametags, waypoints, coordinates, module list).
		HudElementRegistry.attachElementBefore(
			VanillaHudElements.CHAT,
			Identifier.fromNamespaceAndPath(MOD_ID, "hud"),
			(graphics, tickCounter) -> {
				Minecraft mc = Minecraft.getInstance();
				if (mc.level == null || mc.player == null || mc.options.hideGui) {
					return;
				}
				mm.renderHud(graphics, tickCounter.getGameTimeDeltaPartialTick(false));
			}
		);

		// Custom Crosshair draws over the vanilla crosshair (and can hide it).
		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (graphics, tickCounter) -> {
			boolean hideVanilla = com.personal.client.module.misc.CustomCrosshair.draw(graphics);
			if (!hideVanilla) {
				original.render(graphics, tickCounter);
			}
		});

		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> Config.save());
		LOGGER.info("Sus Client loaded. Press B in game to open the menu.");
	}
}
