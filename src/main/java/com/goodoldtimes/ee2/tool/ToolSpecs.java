package com.goodoldtimes.ee2.tool;

import com.goodoldtimes.ee2.tool.ToolSpec.Matter;

/** The numbers of the sixteen matter tools ({@code docs/modpack/equivalent-exchange-2-ferramentas.md}, Números). Pure: no game class. */
public final class ToolSpecs {
	private static final double PICKAXE = -2.8;
	private static final double SHOVEL = -3.0;
	private static final double AXE = -3.0;
	private static final double SWORD = -2.4;
	/** The game's best hoes and its shears are as fast as the hand. */
	private static final double HAND = 0.0;

	public static final ToolSpec DARK_PICKAXE = new ToolSpec(Matter.DARK, 9, PICKAXE, 2, 12.0F, 12.0F, 1.0F);
	public static final ToolSpec RED_PICKAXE = new ToolSpec(Matter.RED, 11, PICKAXE, 3, 16.0F, 16.0F, 2.0F);
	public static final ToolSpec DARK_SHOVEL = new ToolSpec(Matter.DARK, 7, SHOVEL, 2, 14.0F, 0.0F, 1.0F);
	public static final ToolSpec RED_SHOVEL = new ToolSpec(Matter.RED, 10, SHOVEL, 3, 18.0F, 0.0F, 2.0F);
	/** Both hammers dig stone alike, and any charge gives {@link MatterHammerItem#CHARGED_SPEED}. */
	public static final ToolSpec DARK_HAMMER = new ToolSpec(Matter.DARK, 15, PICKAXE, 2, 14.0F, 0.0F, 1.0F);
	public static final ToolSpec RED_HAMMER = new ToolSpec(Matter.RED, 19, PICKAXE, 3, 14.0F, 0.0F, 2.0F);
	/** It hits like an empty hand: the only one that is not of the original's class of tools. */
	public static final ToolSpec DARK_AXE = new ToolSpec(Matter.DARK, 1, AXE, 2, 14.0F, 2.0F, 1.0F);
	public static final ToolSpec RED_AXE = new ToolSpec(Matter.RED, 17, AXE, 3, 18.0F, 2.0F, 2.0F);
	public static final ToolSpec DARK_HOE = new ToolSpec(Matter.DARK, 9, HAND, 2, 14.0F, 4.0F, 1.0F);
	public static final ToolSpec RED_HOE = new ToolSpec(Matter.RED, 13, HAND, 3, 18.0F, 4.0F, 2.0F);
	/** The blocks of a sword's kind are cobweb alone. */
	public static final ToolSpec DARK_SWORD = new ToolSpec(Matter.DARK, 12, SWORD, 2, 15.0F, 0.0F, 1.5F);
	public static final ToolSpec RED_SWORD = new ToolSpec(Matter.RED, 14, SWORD, 3, 15.0F, 0.0F, 1.5F);
	public static final ToolSpec DARK_SHEARS = new ToolSpec(Matter.DARK, 12, HAND, 2, 15.0F, 0.0F, 1.0F);
	public static final ToolSpec RED_SHEARS = new ToolSpec(Matter.RED, 17, HAND, 3, 15.0F, 0.0F, 2.0F);
	/** Its own speed is the one on leaves; earth and wood have the red hoe's and the red axe's. */
	public static final ToolSpec KATAR = new ToolSpec(Matter.RED, 23, SWORD, 4, 15.0F, 0.0F, 2.0F);
	/** Its own speed is the one on stone; earth starts from the red shovel's. */
	public static final ToolSpec MORNING_STAR = new ToolSpec(Matter.RED, 21, PICKAXE, 4, 16.0F, 16.0F, 2.0F);

	private ToolSpecs() {
	}
}
