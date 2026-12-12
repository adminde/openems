package io.openems.edge.heat.lambda.enums;

import io.openems.common.types.OptionsEnum;

/**
 * Operating mode of a Lambda module without its own operating states, e.g. the E-Manager.
 */
public enum OperatingMode implements OptionsEnum {
	UNDEFINED(-1, "Undefined"), //
	OFF(0, "Off"), //
	AUTOMATIC(1, "Automatic"), //
	MANUAL(2, "Manual"), //
	ERROR(3, "Error"), //
	OFFLINE(4, "Offline"); //

	private final int value;
	private final String name;

	private OperatingMode(int value, String name) {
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
