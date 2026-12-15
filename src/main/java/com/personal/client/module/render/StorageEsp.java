package com.personal.client.module.render;

import com.personal.client.setting.BoolSetting;
import com.personal.client.setting.ModeSetting;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** One module for every kind of storage / container block. Outline only, with a toggle per type. */
public class StorageEsp extends BlockEntityEsp {
	private final BoolSetting chests = add(new BoolSetting("Chests", true));
	private final BoolSetting trapped = add(new BoolSetting("Trapped Chests", true));
	private final BoolSetting ender = add(new BoolSetting("Ender Chests", true));
	private final BoolSetting barrels = add(new BoolSetting("Barrels", true));
	private final BoolSetting hoppers = add(new BoolSetting("Hoppers", true));
	private final BoolSetting dispensers = add(new BoolSetting("Dispensers", true));
	private final BoolSetting droppers = add(new BoolSetting("Droppers", true));
	private final BoolSetting crafters = add(new BoolSetting("Crafters", false));
	private final BoolSetting shulkers = add(new BoolSetting("Shulker Boxes", true));
	private final BoolSetting furnaces = add(new BoolSetting("Furnaces", true));
	private final BoolSetting brewing = add(new BoolSetting("Brewing Stands", false));
	private final BoolSetting spawners = add(new BoolSetting("Spawners", true));
	private final BoolSetting vaults = add(new BoolSetting("Vaults", true));
	private final BoolSetting pots = add(new BoolSetting("Decorated Pots", false));
	private final BoolSetting shelves = add(new BoolSetting("Chiseled Bookshelves", false));
	private final BoolSetting beacons = add(new BoolSetting("Beacons", false));
	private final ModeSetting colorMode = add(new ModeSetting("Color Mode", "By Type", "By Type", "Custom"));

	public StorageEsp() {
		super("Storage ESP+", "Outlines chests, barrels, hoppers, dispensers, droppers, shulkers and more.", 0xFFD34D);
		// Outline only: no filled-in box and no outline toggle.
		settings.remove(fill);
		settings.remove(outline);
		fill.set(0.0);
	}

	private enum Kind {
		NONE, CHEST, TRAPPED, ENDER, BARREL, HOPPER, DISPENSER, DROPPER, CRAFTER, SHULKER,
		FURNACE, BREWING, SPAWNER, VAULT, POT, SHELF, BEACON
	}

	private static Kind kindOf(BlockEntity be) {
		BlockState s = be.getBlockState();
		if (s.is(Blocks.CHEST)) return Kind.CHEST;
		if (s.is(Blocks.TRAPPED_CHEST)) return Kind.TRAPPED;
		if (s.is(Blocks.ENDER_CHEST)) return Kind.ENDER;
		if (s.is(Blocks.BARREL)) return Kind.BARREL;
		if (s.is(Blocks.HOPPER)) return Kind.HOPPER;
		if (s.is(Blocks.DISPENSER)) return Kind.DISPENSER;
		if (s.is(Blocks.DROPPER)) return Kind.DROPPER;
		if (s.is(Blocks.CRAFTER)) return Kind.CRAFTER;
		if (s.is(BlockTags.SHULKER_BOXES)) return Kind.SHULKER;
		if (s.is(Blocks.FURNACE) || s.is(Blocks.BLAST_FURNACE) || s.is(Blocks.SMOKER)) return Kind.FURNACE;
		if (s.is(Blocks.BREWING_STAND)) return Kind.BREWING;
		if (s.is(Blocks.SPAWNER) || s.is(Blocks.TRIAL_SPAWNER)) return Kind.SPAWNER;
		if (s.is(Blocks.VAULT)) return Kind.VAULT;
		if (s.is(Blocks.DECORATED_POT)) return Kind.POT;
		if (s.is(Blocks.CHISELED_BOOKSHELF)) return Kind.SHELF;
		if (s.is(Blocks.BEACON)) return Kind.BEACON;
		return Kind.NONE;
	}

	@Override
	protected boolean matches(BlockEntity be) {
		return switch (kindOf(be)) {
			case CHEST -> chests.get();
			case TRAPPED -> trapped.get();
			case ENDER -> ender.get();
			case BARREL -> barrels.get();
			case HOPPER -> hoppers.get();
			case DISPENSER -> dispensers.get();
			case DROPPER -> droppers.get();
			case CRAFTER -> crafters.get();
			case SHULKER -> shulkers.get();
			case FURNACE -> furnaces.get();
			case BREWING -> brewing.get();
			case SPAWNER -> spawners.get();
			case VAULT -> vaults.get();
			case POT -> pots.get();
			case SHELF -> shelves.get();
			case BEACON -> beacons.get();
			default -> false;
		};
	}

	@Override
	protected int colorFor(BlockEntity be) {
		if (colorMode.is("Custom")) {
			return color.get();
		}
		return switch (kindOf(be)) {
			case CHEST -> 0xFFB02E;
			case TRAPPED -> 0xFF4D4D;
			case ENDER -> 0xA64DFF;
			case BARREL -> 0xC98A4B;
			case HOPPER -> 0x9AA0A6;
			case DISPENSER -> 0x4DD2FF;
			case DROPPER -> 0x4D8DFF;
			case CRAFTER -> 0xFFFFFF;
			case SHULKER -> 0xFF55FF;
			case FURNACE -> 0xFF6B3D;
			case BREWING -> 0x7CFF7C;
			case SPAWNER -> 0x7B2CFF;
			case VAULT -> 0xFFE14D;
			case POT -> 0xD99A6C;
			case SHELF -> 0xE6D3A3;
			case BEACON -> 0x4DFFEA;
			default -> color.get();
		};
	}
}
