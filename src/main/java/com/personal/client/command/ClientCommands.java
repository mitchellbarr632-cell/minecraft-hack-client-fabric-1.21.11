package com.personal.client.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.personal.client.module.ModuleManager;
import com.personal.client.module.utility.Waypoints;
import com.personal.client.module.world.SusChunkDetector;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Client-side chat commands (they never leave your computer):
 *   /sus [list|clear]
 *   /waypoint add <name> | remove <name> | list
 */
public final class ClientCommands {
	private ClientCommands() {
	}

	public static void register() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
			dispatcher.register(ClientCommandManager.literal("sus")
				.executes(ctx -> listSus(10))
				.then(ClientCommandManager.literal("list").executes(ctx -> listSus(25)))
				.then(ClientCommandManager.literal("alert").executes(ctx -> {
					ModuleManager.INSTANCE.get(com.personal.client.module.world.StaffDetector.class).test();
					return 1;
				}))
				.then(ClientCommandManager.literal("clear").executes(ctx -> {
					ModuleManager.INSTANCE.get(SusChunkDetector.class).clear();
					say("Sus chunk results cleared; rescanning.");
					return 1;
				})));

			dispatcher.register(ClientCommandManager.literal("myname")
				.executes(ctx -> {
					say("Your display name is '" + com.personal.client.module.donut.NameChanger.customName + "'. Use /myname <text> to change it ('&' colour codes work).");
					return 1;
				})
				.then(ClientCommandManager.argument("name", StringArgumentType.greedyString()).executes(ctx -> {
					com.personal.client.module.donut.NameChanger.customName = StringArgumentType.getString(ctx, "name");
					com.personal.client.config.Config.save();
					say("Display name set to '" + com.personal.client.module.donut.NameChanger.customName + "'.");
					return 1;
				})));

			dispatcher.register(ClientCommandManager.literal("find")
				.then(ClientCommandManager.literal("off").executes(ctx -> {
					ModuleManager.INSTANCE.get(com.personal.client.module.render.BlockFinder.class).setEnabled(false);
					say("Block Finder off.");
					return 1;
				}))
				.then(ClientCommandManager.argument("block", StringArgumentType.greedyString()).executes(ctx -> {
					String q = StringArgumentType.getString(ctx, "block");
					int n = ModuleManager.INSTANCE.get(com.personal.client.module.render.BlockFinder.class).setQuery(q);
					say(n == 0 ? "No block matches '" + q + "'." : "Finding '" + q + "' (" + n + " block type" + (n == 1 ? "" : "s") + ").");
					return 1;
				})));

			dispatcher.register(ClientCommandManager.literal("waypoint")
				.then(ClientCommandManager.literal("add")
					.then(ClientCommandManager.argument("name", StringArgumentType.word()).executes(ctx -> {
						Minecraft mc = Minecraft.getInstance();
						if (mc.player == null) {
							return 0;
						}
						String name = StringArgumentType.getString(ctx, "name");
						boolean ok = ModuleManager.INSTANCE.get(Waypoints.class).add(name, mc.player.blockPosition(), 0x6C8CFF);
						say(ok ? "Waypoint '" + name + "' added. Enable the Waypoints module to see it." : "A waypoint named '" + name + "' already exists.");
						return ok ? 1 : 0;
					})))
				.then(ClientCommandManager.literal("remove")
					.then(ClientCommandManager.argument("name", StringArgumentType.word()).executes(ctx -> {
						String name = StringArgumentType.getString(ctx, "name");
						boolean ok = ModuleManager.INSTANCE.get(Waypoints.class).remove(name);
						say(ok ? "Waypoint '" + name + "' removed." : "No waypoint named '" + name + "'.");
						return ok ? 1 : 0;
					})))
				.then(ClientCommandManager.literal("list").executes(ctx -> {
					List<Waypoints.Waypoint> all = ModuleManager.INSTANCE.get(Waypoints.class).all();
					if (all.isEmpty()) {
						say("No waypoints saved.");
					}
					for (Waypoints.Waypoint w : all) {
						say(w.name() + "  " + w.x() + " " + w.y() + " " + w.z() + "  (" + w.dimension() + ")");
					}
					return 1;
				})));
		});
	}

	private static int listSus(int max) {
		SusChunkDetector det = ModuleManager.INSTANCE.get(SusChunkDetector.class);
		if (!det.isEnabled()) {
			say("Enable the Sus Chunk Detector module first.");
			return 0;
		}
		List<SusChunkDetector.Report> list = det.flagged();
		if (list.isEmpty()) {
			say("No chunks above the flag score yet. Walk around to load more chunks.");
			return 1;
		}
		say("Flagged chunks, highest score first:");
		for (int i = 0; i < Math.min(max, list.size()); i++) {
			SusChunkDetector.Report r = list.get(i);
			say(Math.round(r.score) + "  chunk " + r.pos.x + "," + r.pos.z + "  at " + r.pos.getMiddleBlockX() + ", " + r.pos.getMiddleBlockZ()
				+ "  -  " + r.summary(3));
		}
		return list.size();
	}

	private static void say(String text) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			mc.player.displayClientMessage(Component.literal("[Sus Client] " + text), false);
		}
	}
}
