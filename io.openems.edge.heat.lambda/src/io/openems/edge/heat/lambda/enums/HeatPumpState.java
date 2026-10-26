package io.openems.edge.heat.lambda.enums;

import io.openems.common.types.OptionsEnum;

/**
 * State of the Lambda heat pump unit, from initialization to compressor operation.
 */
public enum HeatPumpState implements OptionsEnum {
	UNDEFINED(-1, "Undefined"), //
	INIT(0, "Initialization"), //
	REFERENCE(1, "Referencing"), //
	RESTART_BLOCK(2, "Restart block"), //
	READY(3, "Ready"), //
	START_PUMPS(4, "Starting pumps"), //
	START_COMPRESSOR(5, "Starting compressor"), //
	PRE_REGULATION(6, "Pre-regulation"), //
	REGULATION(7, "Regulation"), //
	COOLING(9, "Cooling"), //
	DEFROSTING(10, "Defrosting"), //
	STOPPING(20, "Stopping"), //
	FAULT_LOCK(30, "Fault lock"), //
	ALARM_BLOCK(31, "Alarm block"), //
	ERROR_RESET(40, "Error reset"); //

	private final int value;
	private final String name;

	private HeatPumpState(int value, String name) {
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
