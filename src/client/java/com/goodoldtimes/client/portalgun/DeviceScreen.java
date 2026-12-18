package com.goodoldtimes.client.portalgun;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;

import com.goodoldtimes.client.portalgun.DeviceScreenGeometry.Rect;
import com.goodoldtimes.portalgun.FixturePayloads;
import com.goodoldtimes.portalgun.PortalGun;
import com.goodoldtimes.portalgun.PortalSpawnerPayloads;
import com.goodoldtimes.portalgun.rule.CheckpointRule;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Option;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Options;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Restore;
import com.goodoldtimes.portalgun.rule.CheckpointRule.Trigger;
import com.goodoldtimes.portalgun.rule.PlateRule;
import com.goodoldtimes.portalgun.rule.SpawnerRule;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The options of a placed device: the portal spawner, the launch plate or the checkpoint. The server
 * opens it with the values to show, and each click is sent at once; Escape sends nothing. The game
 * goes on behind. Places and sizes are in {@link DeviceScreenGeometry}.
 */
public final class DeviceScreen extends Screen {
	private static final String SPAWNER = "gui.good-old-times.portal_spawner.";
	private static final String PLATE = "gui.good-old-times.launch_plate.";
	private static final String CHECKPOINT = "gui.good-old-times.test_checkpoint.";

	/** A text in the middle of the screen; {@code y} gives its height from the screen's. */
	private record Line(Component text, IntUnaryOperator y, int colour) {
	}

	/** Where a button is on a screen of a size. */
	@FunctionalInterface
	private interface Place {
		Rect on(int width, int height);
	}

	/** A button; label and state are asked again after each click. {@code face} is drawn on it, unless empty. */
	private record Choice(Place place, Supplier<Component> label, BooleanSupplier active, ItemStack face, Runnable click) {
	}

	/** What the plate's screen shows now. */
	private static final class PlateValues {
		private int horizontal;
		private int vertical;
		private boolean needsPower;
	}

	private final List<Line> lines = new ArrayList<>();
	private final List<Choice> choices = new ArrayList<>();
	/** One for each of {@link #choices}, in its order. */
	private final List<Button> buttons = new ArrayList<>();

	private DeviceScreen(Component title) {
		super(title);
	}

	/** The screen of a portal spawner: one option, and eight portals to pick from, which closes it. */
	static DeviceScreen spawner(PortalSpawnerPayloads.Open payload) {
		Component question = Component.translatable(SPAWNER + "close_question");
		DeviceScreen screen = new DeviceScreen(question);
		boolean[] closeWhenCut = {payload.closeWhenCut()};
		screen.line(question, DeviceScreenGeometry::spawnerQuestionY, DeviceScreenGeometry.TEXT_COLOUR);
		screen.line(Component.translatable(SPAWNER + "pick"), DeviceScreenGeometry::spawnerPickY, DeviceScreenGeometry.TEXT_COLOUR);
		screen.button(DeviceScreenGeometry::spawnerOption, () -> yesOrNo(closeWhenCut[0]), () -> true, () -> {
			closeWhenCut[0] = !closeWhenCut[0];
			ClientPlayNetworking.send(new PortalSpawnerPayloads.Set(payload.pos(), closeWhenCut[0], PortalSpawnerPayloads.OPTION_ONLY));
		});
		for (int i = 0; i < SpawnerRule.CHOICES; i++) {
			int index = i;
			screen.choices.add(new Choice((width, height) -> DeviceScreenGeometry.spawnerButton(index, width, height), Component::empty,
					() -> true, gun(SpawnerRule.choice(index)), () -> {
						ClientPlayNetworking.send(new PortalSpawnerPayloads.Set(payload.pos(), closeWhenCut[0], index));
						screen.onClose();
					}));
		}
		return screen;
	}

	/** The gun whose last shot was the portal of {@code choice}. */
	private static ItemStack gun(SpawnerRule.Choice choice) {
		ItemStack gun = new ItemStack(PortalGun.PORTAL_GUN);
		gun.set(PortalGun.CHANNEL, choice.channel());
		gun.set(PortalGun.LAST, choice.colour());
		return gun;
	}

	/** The screen of a launch plate: a strength for each axis and the redstone option. */
	static DeviceScreen plate(FixturePayloads.PlateOpen payload) {
		Component title = Component.translatable(PLATE + "title");
		DeviceScreen screen = new DeviceScreen(title);
		PlateValues values = new PlateValues();
		values.horizontal = payload.horizontal();
		values.vertical = payload.vertical();
		values.needsPower = payload.needsPower();
		Runnable send = () -> ClientPlayNetworking.send(
				new FixturePayloads.PlateSet(payload.pos(), values.horizontal, values.vertical, values.needsPower));
		screen.line(title, DeviceScreenGeometry::plateTitleY, DeviceScreenGeometry.TITLE_COLOUR);
		for (boolean horizontal : new boolean[] {true, false}) {
			screen.line(Component.translatable(PLATE + (horizontal ? "horizontal" : "vertical")),
					height -> DeviceScreenGeometry.plateAxisY(horizontal, height), DeviceScreenGeometry.TEXT_COLOUR);
			for (int i = 0; i <= PlateRule.MAX; i++) {
				int strength = i;
				screen.button((width, height) -> DeviceScreenGeometry.plateButton(horizontal, strength, width, height),
						() -> Component.literal(DeviceScreenGeometry.plateLabel(payload.set(), horizontal, strength)),
						() -> DeviceScreenGeometry.plateActive(payload.set(), horizontal, strength, horizontal ? values.horizontal : values.vertical),
						() -> {
							if (horizontal) {
								values.horizontal = strength;
							} else {
								values.vertical = strength;
							}
							send.run();
						});
			}
		}
		screen.button(DeviceScreenGeometry::plateRedstone, () -> Component.translatable(PLATE + "needs_redstone", yesOrNo(values.needsPower)),
				() -> true, () -> {
					values.needsPower = !values.needsPower;
					send.run();
				});
		screen.done();
		return screen;
	}

	/** The screen of a checkpoint: a button for each option, which steps to its next value. */
	static DeviceScreen checkpoint(FixturePayloads.CheckpointOpen payload) {
		Component title = Component.translatable(CHECKPOINT + "title");
		DeviceScreen screen = new DeviceScreen(title);
		Options[] options = {new Options(payload.enabled(), Restore.values()[payload.restore()], payload.portals(), payload.devices(),
				payload.message(), Trigger.values()[payload.trigger()])};
		screen.line(title, DeviceScreenGeometry::checkpointTitleY, DeviceScreenGeometry.TITLE_COLOUR);
		for (Option option : Option.values()) {
			screen.button((width, height) -> DeviceScreenGeometry.checkpointButton(option, width, height), () -> label(option, options[0]),
					() -> DeviceScreenGeometry.checkpointActive(option, options[0].enabled()), () -> {
						Options next = CheckpointRule.next(options[0], option);
						options[0] = next;
						ClientPlayNetworking.send(new FixturePayloads.CheckpointSet(payload.pos(), next.enabled(), next.restore().ordinal(),
								next.portals(), next.devices(), next.message(), next.trigger().ordinal()));
					});
		}
		screen.done();
		return screen;
	}

	private static Component label(Option option, Options options) {
		return switch (option) {
			case ENABLED -> Component.translatable(CHECKPOINT + "enabled", yesOrNo(options.enabled()));
			case RESTORE -> Component.translatable(CHECKPOINT + "reset_player", switch (options.restore()) {
				case NONE -> CommonComponents.GUI_NO;
				case INVENTORY -> Component.translatable(CHECKPOINT + "reset_player.inventory");
				case ALL -> CommonComponents.GUI_YES;
			});
			case PORTALS -> Component.translatable(CHECKPOINT + "reset_portals", yesOrNo(options.portals()));
			case DEVICES -> Component.translatable(CHECKPOINT + "reset_entities", yesOrNo(options.devices()));
			case MESSAGE -> Component.translatable(CHECKPOINT + "message", yesOrNo(options.message()));
			case TRIGGER -> Component.translatable(CHECKPOINT + "trigger", Component.translatable(CHECKPOINT + switch (options.trigger()) {
				case OFF -> "trigger.off";
				case PLAYERS -> "trigger.players";
				case LIVING -> "trigger.living";
				case ANY -> "trigger.any";
			}));
		};
	}

	private static Component yesOrNo(boolean value) {
		return value ? CommonComponents.GUI_YES : CommonComponents.GUI_NO;
	}

	private void line(Component text, IntUnaryOperator y, int colour) {
		lines.add(new Line(text, y, colour));
	}

	private void button(Place place, Supplier<Component> label, BooleanSupplier active, Runnable click) {
		choices.add(new Choice(place, label, active, ItemStack.EMPTY, click));
	}

	private void done() {
		button(DeviceScreenGeometry::done, () -> CommonComponents.GUI_DONE, () -> true, this::onClose);
	}

	@Override
	protected void init() {
		buttons.clear();
		for (Choice choice : choices) {
			Rect rect = choice.place().on(width, height);
			Button.Builder<?> builder = Button.builder(choice.label().get(), button -> {
				choice.click().run();
				refresh();
			}).bounds(rect.x(), rect.y(), rect.width(), rect.height());
			if (!choice.face().isEmpty()) {
				// The button has no text for the narrator to read.
				builder.createNarration(text -> choice.face().getHoverName().copy());
			}
			buttons.add(addRenderableWidget(builder.build()));
		}
		refresh();
	}

	/** Labels and states of the moment. */
	private void refresh() {
		for (int i = 0; i < buttons.size(); i++) {
			buttons.get(i).setMessage(choices.get(i).label().get());
			buttons.get(i).active = choices.get(i).active().getAsBoolean();
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		super.extractRenderState(graphics);
		for (Line line : lines) {
			graphics.centeredText(font, line.text(), DeviceScreenGeometry.centre(width), line.y().applyAsInt(height), line.colour());
		}
		for (int i = 0; i < buttons.size(); i++) {
			ItemStack face = choices.get(i).face();
			if (!face.isEmpty()) {
				graphics.fakeItem(face, buttons.get(i).getX() + DeviceScreenGeometry.ITEM_INSET, buttons.get(i).getY() + DeviceScreenGeometry.ITEM_INSET);
			}
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** The world shows behind, only darker. */
	@Override
	public boolean isInGameUi() {
		return true;
	}
}
