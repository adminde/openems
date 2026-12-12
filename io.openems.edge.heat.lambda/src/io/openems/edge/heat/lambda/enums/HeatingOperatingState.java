package io.openems.edge.heat.lambda.enums;

import io.openems.common.types.OptionsEnum;

/**
 * Operating state of the Lambda buffer module of the heating storage.
 */
public enum HeatingOperatingState implements OptionsEnum {
	UNDEFINED(-1, "Undefined"), //
	STANDBY(0, "Standby"), //
	HEATING(1, "Heating"), //
	COOLING(2, "Cooling"), //
	SUMMER(3, "Summer"), //
	FROST_PROTECTION(4, "Frost protection"), //
	HOLIDAY(5, "Holiday"), //
	PRIORITY_STOP(6, "Paused by priority"), //
	ERROR(7, "Error"), //
	OFF(8, "Off"), //
	STANDBY_FROST_PROTECTION(9, "Standby frost protection"); //

	private final int value;
	private final String name;

	private HeatingOperatingState(int value, String name) {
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
