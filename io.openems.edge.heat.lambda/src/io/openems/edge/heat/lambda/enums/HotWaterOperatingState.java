package io.openems.edge.heat.lambda.enums;

import io.openems.common.types.OptionsEnum;

/**
 * Operating state of the Lambda hot water module.
 */
public enum HotWaterOperatingState implements OptionsEnum {
	UNDEFINED(-1, "Undefined"), //
	STANDBY(0, "Standby"), //
	HEATING(1, "Heating"), //
	LEGIONELLA(2, "Legionella program"), //
	SUMMER(3, "Summer"), //
	FROST_PROTECTION(4, "Frost protection"), //
	HOLIDAY(5, "Holiday"), //
	PRIORITY_STOP(6, "Paused by priority"), //
	ERROR(7, "Error"), //
	OFF(8, "Off"), //
	FORCED_HEATING(9, "Forced hot water heating"), //
	TRAILING_STOP(10, "Trailing stop"), //
	TEMPERATURE_LOCK(11, "Temperature lock"), //
	STANDBY_FROST_PROTECTION(12, "Standby frost protection"); //

	private final int value;
	private final String name;

	private HotWaterOperatingState(int value, String name) {
		this.value = value;
		this.name = name;
	}

	@Override
	public int getValue() {
		return this.value;
	}

	@Override
	public String getName() {
		return this.name;
	}

	@Override
	public OptionsEnum getUndefined() {
		return UNDEFINED;
	}
}
