package io.openems.edge.heat.lambda;

import io.openems.common.test.AbstractComponentConfig;
import io.openems.common.utils.ConfigUtils;

@SuppressWarnings("all")
public class MyConfig extends AbstractComponentConfig implements Config {

	protected static class Builder {
		private String id;
		private boolean readOnlyMode = true;
		private String modbusId;
		private int modbusUnitId = 1;
		private int heatPumpModule = 1;
		private int hotWaterModule = 1;
		private int heatingModule = 1;
		private String hotWaterStorageId = "";
		private String heatingStorageId = "";
		private float maxTemperature = 70;
		private int maxThermalPower = 13000;
		private int minThermalPower = 3000;

		private Builder() {
		}

		public Builder setId(String id) {
			this.id = id;
			return this;
		}

		public Builder setReadOnlyMode(boolean readOnlyMode) {
			this.readOnlyMode = readOnlyMode;
			return this;
		}

		public Builder setModbusId(String modbusId) {
			this.modbusId = modbusId;
			return this;
		}

		public Builder setModbusUnitId(int modbusUnitId) {
			this.modbusUnitId = modbusUnitId;
			return this;
		}

		public Builder setHeatPumpModule(int heatPumpModule) {
			this.heatPumpModule = heatPumpModule;
			return this;
		}

		public Builder setHotWaterModule(int hotWaterModule) {
			this.hotWaterModule = hotWaterModule;
			return this;
		}

		public Builder setHeatingModule(int heatingModule) {
			this.heatingModule = heatingModule;
			return this;
		}

		public Builder setHotWaterStorageId(String hotWaterStorageId) {
			this.hotWaterStorageId = hotWaterStorageId;
			return this;
		}

		public Builder setHeatingStorageId(String heatingStorageId) {
			this.heatingStorageId = heatingStorageId;
			return this;
		}

		public Builder setMaxTemperature(float maxTemperature) {
			this.maxTemperature = maxTemperature;
			return this;
		}

		public Builder setMaxThermalPower(int maxThermalPower) {
			this.maxThermalPower = maxThermalPower;
			return this;
		}

		public Builder setMinThermalPower(int minThermalPower) {
			this.minThermalPower = minThermalPower;
			return this;
		}

		public MyConfig build() {
			return new MyConfig(this);
		}
	}

	/**
	 * Create a Config builder.
	 *
	 * @return a {@link Builder}
	 */
	public static Builder create() {
		return new Builder();
	}

	private final Builder builder;

	private MyConfig(Builder builder) {
		super(Config.class, builder.id);
		this.builder = builder;
	}

	@Override
	public boolean readOnlyMode() {
		return this.builder.readOnlyMode;
	}

	@Override
	public String modbus_id() {
		return this.builder.modbusId;
	}

	@Override
	public int modbusUnitId() {
		return this.builder.modbusUnitId;
	}

	@Override
	public int heatPumpModule() {
		return this.builder.heatPumpModule;
	}

	@Override
	public int hotWaterModule() {
		return this.builder.hotWaterModule;
	}

	@Override
	public int heatingModule() {
		return this.builder.heatingModule;
	}

	@Override
	public String hotWaterStorage_id() {
		return this.builder.hotWaterStorageId;
	}

	@Override
	public String heatingStorage_id() {
		return this.builder.heatingStorageId;
	}

	@Override
	public float maxTemperature() {
		return this.builder.maxTemperature;
	}

	@Override
	public int maxThermalPower() {
		return this.builder.maxThermalPower;
	}

	@Override
	public int minThermalPower() {
		return this.builder.minThermalPower;
	}

	@Override
	public String Modbus_target() {
		return ConfigUtils.generateReferenceTargetFilter(this.id(), this.modbus_id());
	}

}
