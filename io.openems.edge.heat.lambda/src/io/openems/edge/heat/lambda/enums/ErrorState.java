package io.openems.edge.heat.lambda.enums;

import io.openems.common.types.OptionsEnum;

/**
 * Error state of the Lambda heat pump module.
 */
public enum ErrorState implements OptionsEnum {
	UNDEFINED(-1, "Undefined"), //
	NONE(0, "No error"), //
	MESSAGE(1, "Message"), //
	WARNING(2, "Warning"), //
	ALARM(3, "Alarm"), //
	FAULT(4, "Fault"); //

	private final int value;
	private final String name;

	private ErrorState(int value, String name) {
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
