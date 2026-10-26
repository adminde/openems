package io.openems.edge.heat.lambda.enums;

import io.openems.common.types.OptionsEnum;

/**
 * Operating state of the Lambda heat pump module, i.e. which demand it currently serves.
 */
public enum OperatingState implements OptionsEnum {
	UNDEFINED(-1, "Undefined"), //
	STANDBY(0, "Standby"), //
	HEATING(1, "Heating"), //
	HOT_WATER(2, "Hot water"), //
	COOLING(3, "Cooling"), //
	CIRCULATE(4, "Circulate"), //
	DEFROST(5, "Defrost"), //
	OFF(6, "Off"), //
	FROST_PROTECTION(7, "Frost protection"), //
	STANDBY_FROST_PROTECTION(8, "Standby frost protection"), //
	SUMMER(10, "Summer"), //
	HOLIDAY(11, "Holiday"), //
	ERROR(12, "Error"), //
	WARNING(13, "Warning"), //
	INFO_MESSAGE(14, "Info message"), //
	TIME_BLOCK(15, "Time block"), //
	RELEASE_BLOCK(16, "Release block by the grid operator"), //
	MIN_TEMPERATURE_BLOCK(17, "Minimum temperature block"), //
	FIRMWARE_DOWNLOAD(18, "Firmware download"); //

	private final int value;
	private final String name;

	private OperatingState(int value, String name) {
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
