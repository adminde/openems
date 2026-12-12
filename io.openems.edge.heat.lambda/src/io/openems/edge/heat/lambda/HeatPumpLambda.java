package io.openems.edge.heat.lambda;

import org.osgi.annotation.versioning.ProviderType;

import io.openems.common.channel.AccessMode;
import io.openems.common.channel.PersistencePriority;
import io.openems.common.channel.Unit;
import io.openems.common.exceptions.OpenemsError.OpenemsNamedException;
import io.openems.common.types.OpenemsType;
import io.openems.edge.common.channel.BooleanReadChannel;
import io.openems.edge.common.channel.Doc;
import io.openems.edge.common.channel.EnumReadChannel;
import io.openems.edge.common.channel.IntegerReadChannel;
import io.openems.edge.common.channel.IntegerWriteChannel;
import io.openems.edge.common.channel.value.Value;
import io.openems.edge.common.component.OpenemsComponent;
import io.openems.edge.heat.lambda.enums.ErrorState;
import io.openems.edge.heat.lambda.enums.HeatPumpState;
import io.openems.edge.heat.lambda.enums.HeatingOperatingState;
import io.openems.edge.heat.lambda.enums.HotWaterOperatingState;
import io.openems.edge.heat.lambda.enums.OperatingMode;
import io.openems.edge.heat.lambda.enums.OperatingState;
import io.openems.edge.heat.pump.api.ManagedHeatPump;

/**
 * A Lambda heat pump connected via Modbus.
 *
 * <p>
 * Besides the heat pump module, the Lambda controller provides the ambient
 * temperature, its E-Manager and the hot water and buffer modules of the
 * storages the heat pump charges. Their temperatures serve as sensors of the
 * corresponding Thermal ESS.
 */
@ProviderType
public interface HeatPumpLambda extends ManagedHeatPump, OpenemsComponent {

	public enum ChannelId implements io.openems.edge.common.channel.ChannelId {

		/**
		 * Ambient Temperature measured by the Lambda outdoor sensor.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * <li>Unit: deci-°C
		 * </ul>
		 */
		AMBIENT_TEMPERATURE(Doc.of(OpenemsType.INTEGER) //
				.unit(Unit.DEZIDEGREE_CELSIUS) //
				.persistencePriority(PersistencePriority.HIGH)), //

		/**
		 * Arithmetic mean of the Ambient Temperature over the last 60 minutes.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * <li>Unit: deci-°C
		 * </ul>
		 */
		AMBIENT_AVERAGE_TEMPERATURE(Doc.of(OpenemsType.INTEGER) //
				.unit(Unit.DEZIDEGREE_CELSIUS)), //

		/**
		 * Averaged Ambient Temperature the Lambda uses to calculate the supply temperature.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * <li>Unit: deci-°C
		 * </ul>
		 */
		CALCULATED_AMBIENT_TEMPERATURE(Doc.of(OpenemsType.INTEGER) //
				.unit(Unit.DEZIDEGREE_CELSIUS)), //

		/**
		 * Error number of the Lambda E-Manager, or 0 if there is no error.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * </ul>
		 */
		ENERGY_MANAGER_ERROR_NUMBER(Doc.of(OpenemsType.INTEGER)), //

		/**
		 * Operating mode of the Lambda E-Manager.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Enum {@link OperatingMode}
		 * </ul>
		 */
		ENERGY_MANAGER_OPERATING_MODE(Doc.of(OperatingMode.values()) //
				.persistencePriority(PersistencePriority.HIGH)), //

		/**
		 * Surplus power at the grid connection point as received by the Lambda
		 * E-Manager. Positive values for feed-in, negative values for grid purchase.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * <li>Unit: W
		 * <li>Range: -32768 to 32767
		 * <li>Implementation Note: written every cycle unless in read-only mode, as the
		 * Lambda falls back to its default after five minutes without a write.
		 * </ul>
		 */
		ENERGY_MANAGER_SURPLUS_POWER(Doc.of(OpenemsType.INTEGER) //
				.unit(Unit.WATT) //
				.accessMode(AccessMode.READ_WRITE) //
				.persistencePriority(PersistencePriority.HIGH)), //

		/**
		 * Electrical consumption of all heat pumps as known to the Lambda E-Manager.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * <li>Unit: W
		 * </ul>
		 */
		ENERGY_MANAGER_ACTIVE_POWER(Doc.of(OpenemsType.INTEGER) //
				.unit(Unit.WATT) //
				.persistencePriority(PersistencePriority.HIGH)), //

		/**
		 * Electrical consumption target of all heat pumps as derived by the Lambda E-Manager.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * <li>Unit: W
		 * </ul>
		 */
		ENERGY_MANAGER_TARGET_ACTIVE_POWER(Doc.of(OpenemsType.INTEGER) //
				.unit(Unit.WATT) //
				.persistencePriority(PersistencePriority.HIGH)), //

		/**
		 * Error state of the heat pump module.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Enum {@link ErrorState}
		 * </ul>
		 */
		ERROR_STATE(Doc.of(ErrorState.values()) //
				.persistencePriority(PersistencePriority.HIGH)), //

		/**
		 * Error number of the heat pump module. Several active errors alternate.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * </ul>
		 */
		ERROR_NUMBER(Doc.of(OpenemsType.INTEGER) //
				.persistencePriority(PersistencePriority.HIGH)), //

		/**
		 * State of the heat pump unit, from initialization to compressor operation.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Enum {@link HeatPumpState}
		 * </ul>
		 */
		HEAT_PUMP_STATE(Doc.of(HeatPumpState.values()) //
				.persistencePriority(PersistencePriority.HIGH)), //

		/**
		 * Operating state of the heat pump module, i.e. which demand it currently serves.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Enum {@link OperatingState}
		 * </ul>
		 */
		OPERATING_STATE(Doc.of(OperatingState.values()) //
				.persistencePriority(PersistencePriority.HIGH)), //

		/**
		 * Volume flow on the heating water side.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * <li>Unit: ml/min
		 * </ul>
		 */
		FLOW_RATE(Doc.of(OpenemsType.INTEGER) //
				.unit(Unit.MILLILITER_PER_MINUTE)), //

		/**
		 * Inlet temperature of the energy source.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * <li>Unit: deci-°C
		 * </ul>
		 */
		SOURCE_INLET_TEMPERATURE(Doc.of(OpenemsType.INTEGER) //
				.unit(Unit.DEZIDEGREE_CELSIUS)), //

		/**
		 * Outlet temperature of the energy source.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * <li>Unit: deci-°C
		 * </ul>
		 */
		SOURCE_OUTLET_TEMPERATURE(Doc.of(OpenemsType.INTEGER) //
				.unit(Unit.DEZIDEGREE_CELSIUS)), //

		/**
		 * Volume flow of the energy source.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * <li>Unit: ml/min
		 * </ul>
		 */
		SOURCE_FLOW_RATE(Doc.of(OpenemsType.INTEGER) //
				.unit(Unit.MILLILITER_PER_MINUTE)), //

		/**
		 * Compressor power relative to its maximum.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * <li>Unit: %
		 * </ul>
		 */
		COMPRESSOR_RATING(Doc.of(OpenemsType.INTEGER) //
				.unit(Unit.PERCENT) //
				.persistencePriority(PersistencePriority.HIGH)), //

		/**
		 * Whether the relay of the electric backup heater is switched on.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Boolean
		 * </ul>
		 */
		BACKUP_HEATER_ACTIVE(Doc.of(OpenemsType.BOOLEAN) //
				.persistencePriority(PersistencePriority.HIGH)), //

		/**
		 * Error number of the hot water module, or 0 if there is no error.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * </ul>
		 */
		HOT_WATER_ERROR_NUMBER(Doc.of(OpenemsType.INTEGER)), //

		/**
		 * Operating state of the hot water module.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Enum {@link HotWaterOperatingState}
		 * </ul>
		 */
		HOT_WATER_OPERATING_STATE(Doc.of(HotWaterOperatingState.values()) //
				.persistencePriority(PersistencePriority.HIGH)), //

		/**
		 * Temperature at the upper sensor of the hot water storage.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * <li>Unit: deci-°C
		 * </ul>
		 */
		HOT_WATER_TOP_TEMPERATURE(Doc.of(OpenemsType.INTEGER) //
				.unit(Unit.DEZIDEGREE_CELSIUS) //
				.persistencePriority(PersistencePriority.HIGH)), //

		/**
		 * Temperature at the lower sensor of the hot water storage.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * <li>Unit: deci-°C
		 * </ul>
		 */
		HOT_WATER_BOTTOM_TEMPERATURE(Doc.of(OpenemsType.INTEGER) //
				.unit(Unit.DEZIDEGREE_CELSIUS) //
				.persistencePriority(PersistencePriority.HIGH)), //

		/**
		 * Target temperature of the hot water storage.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * <li>Unit: deci-°C
		 * </ul>
		 */
		HOT_WATER_TARGET_TEMPERATURE(Doc.of(OpenemsType.INTEGER) //
				.unit(Unit.DEZIDEGREE_CELSIUS) //
				.persistencePriority(PersistencePriority.HIGH)), //

		/**
		 * Error number of the buffer module of the heating storage, or 0 if there is no error.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * </ul>
		 */
		HEATING_ERROR_NUMBER(Doc.of(OpenemsType.INTEGER)), //

		/**
		 * Operating state of the buffer module of the heating storage.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Enum {@link HeatingOperatingState}
		 * </ul>
		 */
		HEATING_OPERATING_STATE(Doc.of(HeatingOperatingState.values()) //
				.persistencePriority(PersistencePriority.HIGH)), //

		/**
		 * Temperature at the upper sensor of the heating storage.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * <li>Unit: deci-°C
		 * </ul>
		 */
		HEATING_TOP_TEMPERATURE(Doc.of(OpenemsType.INTEGER) //
				.unit(Unit.DEZIDEGREE_CELSIUS) //
				.persistencePriority(PersistencePriority.HIGH)), //

		/**
		 * Temperature at the lower sensor of the heating storage.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * <li>Unit: deci-°C
		 * </ul>
		 */
		HEATING_BOTTOM_TEMPERATURE(Doc.of(OpenemsType.INTEGER) //
				.unit(Unit.DEZIDEGREE_CELSIUS) //
				.persistencePriority(PersistencePriority.HIGH)), //

		/**
		 * Maximum temperature of the heating storage.
		 *
		 * <ul>
		 * <li>Interface: HeatPumpLambda
		 * <li>Type: Integer
		 * <li>Unit: deci-°C
		 * </ul>
		 */
		HEATING_MAX_TEMPERATURE(Doc.of(OpenemsType.INTEGER) //
				.unit(Unit.DEZIDEGREE_CELSIUS) //
				.persistencePriority(PersistencePriority.HIGH)), //

		;

		private final Doc doc;

		private ChannelId(Doc doc) {
			this.doc = doc;
		}

		@Override
		public Doc doc() {
			return this.doc;
		}
	}

	/**
	 * Gets the Channel for {@link ChannelId#AMBIENT_TEMPERATURE}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getAmbientTemperatureChannel() {
		return this.channel(ChannelId.AMBIENT_TEMPERATURE);
	}

	/**
	 * Gets the value of {@link ChannelId#AMBIENT_TEMPERATURE} in [deci-°C].
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getAmbientTemperature() {
		return this.getAmbientTemperatureChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#AMBIENT_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setAmbientTemperature(Integer value) {
		this.getAmbientTemperatureChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#AMBIENT_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setAmbientTemperature(int value) {
		this.getAmbientTemperatureChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#AMBIENT_AVERAGE_TEMPERATURE}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getAmbientAverageTemperatureChannel() {
		return this.channel(ChannelId.AMBIENT_AVERAGE_TEMPERATURE);
	}

	/**
	 * Gets the value of {@link ChannelId#AMBIENT_AVERAGE_TEMPERATURE} in [deci-°C].
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getAmbientAverageTemperature() {
		return this.getAmbientAverageTemperatureChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#AMBIENT_AVERAGE_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setAmbientAverageTemperature(Integer value) {
		this.getAmbientAverageTemperatureChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#AMBIENT_AVERAGE_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setAmbientAverageTemperature(int value) {
		this.getAmbientAverageTemperatureChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#CALCULATED_AMBIENT_TEMPERATURE}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getCalculatedAmbientTemperatureChannel() {
		return this.channel(ChannelId.CALCULATED_AMBIENT_TEMPERATURE);
	}

	/**
	 * Gets the value of {@link ChannelId#CALCULATED_AMBIENT_TEMPERATURE} in [deci-°C].
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getCalculatedAmbientTemperature() {
		return this.getCalculatedAmbientTemperatureChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#CALCULATED_AMBIENT_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setCalculatedAmbientTemperature(Integer value) {
		this.getCalculatedAmbientTemperatureChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#CALCULATED_AMBIENT_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setCalculatedAmbientTemperature(int value) {
		this.getCalculatedAmbientTemperatureChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#ENERGY_MANAGER_ERROR_NUMBER}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getEnergyManagerErrorNumberChannel() {
		return this.channel(ChannelId.ENERGY_MANAGER_ERROR_NUMBER);
	}

	/**
	 * Gets the value of {@link ChannelId#ENERGY_MANAGER_ERROR_NUMBER}.
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getEnergyManagerErrorNumber() {
		return this.getEnergyManagerErrorNumberChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#ENERGY_MANAGER_ERROR_NUMBER} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setEnergyManagerErrorNumber(Integer value) {
		this.getEnergyManagerErrorNumberChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#ENERGY_MANAGER_ERROR_NUMBER} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setEnergyManagerErrorNumber(int value) {
		this.getEnergyManagerErrorNumberChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#ENERGY_MANAGER_OPERATING_MODE}.
	 *
	 * @return the Channel
	 */
	public default EnumReadChannel getEnergyManagerOperatingModeChannel() {
		return this.channel(ChannelId.ENERGY_MANAGER_OPERATING_MODE);
	}

	/**
	 * Gets the value of {@link ChannelId#ENERGY_MANAGER_OPERATING_MODE}.
	 *
	 * @return the Channel value as {@link OperatingMode}
	 */
	public default OperatingMode getEnergyManagerOperatingMode() {
		return this.getEnergyManagerOperatingModeChannel().value().asEnum();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#ENERGY_MANAGER_OPERATING_MODE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setEnergyManagerOperatingMode(OperatingMode value) {
		this.getEnergyManagerOperatingModeChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#ENERGY_MANAGER_SURPLUS_POWER}.
	 *
	 * @return the Channel
	 */
	public default IntegerWriteChannel getEnergyManagerSurplusPowerChannel() {
		return this.channel(ChannelId.ENERGY_MANAGER_SURPLUS_POWER);
	}

	/**
	 * Gets the value of {@link ChannelId#ENERGY_MANAGER_SURPLUS_POWER} in [W].
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getEnergyManagerSurplusPower() {
		return this.getEnergyManagerSurplusPowerChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on
	 * {@link ChannelId#ENERGY_MANAGER_SURPLUS_POWER} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setEnergyManagerSurplusPower(Integer value) {
		this.getEnergyManagerSurplusPowerChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on
	 * {@link ChannelId#ENERGY_MANAGER_SURPLUS_POWER} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setEnergyManagerSurplusPower(int value) {
		this.getEnergyManagerSurplusPowerChannel().setNextValue(value);
	}

	/**
	 * Sets the surplus power reported to the Lambda E-Manager in [W]. See
	 * {@link ChannelId#ENERGY_MANAGER_SURPLUS_POWER}.
	 *
	 * @param value the next write value
	 * @throws OpenemsNamedException on error
	 */
	public default void setEnergyManagerSurplusPower(Integer value) throws OpenemsNamedException {
		this.getEnergyManagerSurplusPowerChannel().setNextWriteValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#ENERGY_MANAGER_ACTIVE_POWER}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getEnergyManagerActivePowerChannel() {
		return this.channel(ChannelId.ENERGY_MANAGER_ACTIVE_POWER);
	}

	/**
	 * Gets the value of {@link ChannelId#ENERGY_MANAGER_ACTIVE_POWER} in [W].
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getEnergyManagerActivePower() {
		return this.getEnergyManagerActivePowerChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#ENERGY_MANAGER_ACTIVE_POWER} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setEnergyManagerActivePower(Integer value) {
		this.getEnergyManagerActivePowerChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#ENERGY_MANAGER_ACTIVE_POWER} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setEnergyManagerActivePower(int value) {
		this.getEnergyManagerActivePowerChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#ENERGY_MANAGER_TARGET_ACTIVE_POWER}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getEnergyManagerTargetActivePowerChannel() {
		return this.channel(ChannelId.ENERGY_MANAGER_TARGET_ACTIVE_POWER);
	}

	/**
	 * Gets the value of {@link ChannelId#ENERGY_MANAGER_TARGET_ACTIVE_POWER} in [W].
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getEnergyManagerTargetActivePower() {
		return this.getEnergyManagerTargetActivePowerChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#ENERGY_MANAGER_TARGET_ACTIVE_POWER} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setEnergyManagerTargetActivePower(Integer value) {
		this.getEnergyManagerTargetActivePowerChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#ENERGY_MANAGER_TARGET_ACTIVE_POWER} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setEnergyManagerTargetActivePower(int value) {
		this.getEnergyManagerTargetActivePowerChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#ERROR_STATE}.
	 *
	 * @return the Channel
	 */
	public default EnumReadChannel getErrorStateChannel() {
		return this.channel(ChannelId.ERROR_STATE);
	}

	/**
	 * Gets the value of {@link ChannelId#ERROR_STATE}.
	 *
	 * @return the Channel value as {@link ErrorState}
	 */
	public default ErrorState getErrorState() {
		return this.getErrorStateChannel().value().asEnum();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#ERROR_STATE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setErrorState(ErrorState value) {
		this.getErrorStateChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#ERROR_NUMBER}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getErrorNumberChannel() {
		return this.channel(ChannelId.ERROR_NUMBER);
	}

	/**
	 * Gets the value of {@link ChannelId#ERROR_NUMBER}.
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getErrorNumber() {
		return this.getErrorNumberChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#ERROR_NUMBER} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setErrorNumber(Integer value) {
		this.getErrorNumberChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#ERROR_NUMBER} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setErrorNumber(int value) {
		this.getErrorNumberChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#HEAT_PUMP_STATE}.
	 *
	 * @return the Channel
	 */
	public default EnumReadChannel getHeatPumpStateChannel() {
		return this.channel(ChannelId.HEAT_PUMP_STATE);
	}

	/**
	 * Gets the value of {@link ChannelId#HEAT_PUMP_STATE}.
	 *
	 * @return the Channel value as {@link HeatPumpState}
	 */
	public default HeatPumpState getHeatPumpState() {
		return this.getHeatPumpStateChannel().value().asEnum();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#HEAT_PUMP_STATE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setHeatPumpState(HeatPumpState value) {
		this.getHeatPumpStateChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#OPERATING_STATE}.
	 *
	 * @return the Channel
	 */
	public default EnumReadChannel getOperatingStateChannel() {
		return this.channel(ChannelId.OPERATING_STATE);
	}

	/**
	 * Gets the value of {@link ChannelId#OPERATING_STATE}.
	 *
	 * @return the Channel value as {@link OperatingState}
	 */
	public default OperatingState getOperatingState() {
		return this.getOperatingStateChannel().value().asEnum();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#OPERATING_STATE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setOperatingState(OperatingState value) {
		this.getOperatingStateChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#FLOW_RATE}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getFlowRateChannel() {
		return this.channel(ChannelId.FLOW_RATE);
	}

	/**
	 * Gets the value of {@link ChannelId#FLOW_RATE} in [ml/min].
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getFlowRate() {
		return this.getFlowRateChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#FLOW_RATE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setFlowRate(Integer value) {
		this.getFlowRateChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#FLOW_RATE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setFlowRate(int value) {
		this.getFlowRateChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#SOURCE_INLET_TEMPERATURE}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getSourceInletTemperatureChannel() {
		return this.channel(ChannelId.SOURCE_INLET_TEMPERATURE);
	}

	/**
	 * Gets the value of {@link ChannelId#SOURCE_INLET_TEMPERATURE} in [deci-°C].
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getSourceInletTemperature() {
		return this.getSourceInletTemperatureChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#SOURCE_INLET_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setSourceInletTemperature(Integer value) {
		this.getSourceInletTemperatureChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#SOURCE_INLET_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setSourceInletTemperature(int value) {
		this.getSourceInletTemperatureChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#SOURCE_OUTLET_TEMPERATURE}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getSourceOutletTemperatureChannel() {
		return this.channel(ChannelId.SOURCE_OUTLET_TEMPERATURE);
	}

	/**
	 * Gets the value of {@link ChannelId#SOURCE_OUTLET_TEMPERATURE} in [deci-°C].
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getSourceOutletTemperature() {
		return this.getSourceOutletTemperatureChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#SOURCE_OUTLET_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setSourceOutletTemperature(Integer value) {
		this.getSourceOutletTemperatureChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#SOURCE_OUTLET_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setSourceOutletTemperature(int value) {
		this.getSourceOutletTemperatureChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#SOURCE_FLOW_RATE}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getSourceFlowRateChannel() {
		return this.channel(ChannelId.SOURCE_FLOW_RATE);
	}

	/**
	 * Gets the value of {@link ChannelId#SOURCE_FLOW_RATE} in [ml/min].
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getSourceFlowRate() {
		return this.getSourceFlowRateChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#SOURCE_FLOW_RATE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setSourceFlowRate(Integer value) {
		this.getSourceFlowRateChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#SOURCE_FLOW_RATE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setSourceFlowRate(int value) {
		this.getSourceFlowRateChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#COMPRESSOR_RATING}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getCompressorRatingChannel() {
		return this.channel(ChannelId.COMPRESSOR_RATING);
	}

	/**
	 * Gets the value of {@link ChannelId#COMPRESSOR_RATING} in [%].
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getCompressorRating() {
		return this.getCompressorRatingChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#COMPRESSOR_RATING} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setCompressorRating(Integer value) {
		this.getCompressorRatingChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#COMPRESSOR_RATING} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setCompressorRating(int value) {
		this.getCompressorRatingChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#BACKUP_HEATER_ACTIVE}.
	 *
	 * @return the Channel
	 */
	public default BooleanReadChannel getBackupHeaterActiveChannel() {
		return this.channel(ChannelId.BACKUP_HEATER_ACTIVE);
	}

	/**
	 * Gets the value of {@link ChannelId#BACKUP_HEATER_ACTIVE}.
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Boolean> getBackupHeaterActive() {
		return this.getBackupHeaterActiveChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#BACKUP_HEATER_ACTIVE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setBackupHeaterActive(Boolean value) {
		this.getBackupHeaterActiveChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#BACKUP_HEATER_ACTIVE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setBackupHeaterActive(boolean value) {
		this.getBackupHeaterActiveChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#HOT_WATER_ERROR_NUMBER}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getHotWaterErrorNumberChannel() {
		return this.channel(ChannelId.HOT_WATER_ERROR_NUMBER);
	}

	/**
	 * Gets the value of {@link ChannelId#HOT_WATER_ERROR_NUMBER}.
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getHotWaterErrorNumber() {
		return this.getHotWaterErrorNumberChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#HOT_WATER_ERROR_NUMBER} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setHotWaterErrorNumber(Integer value) {
		this.getHotWaterErrorNumberChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#HOT_WATER_ERROR_NUMBER} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setHotWaterErrorNumber(int value) {
		this.getHotWaterErrorNumberChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#HOT_WATER_OPERATING_STATE}.
	 *
	 * @return the Channel
	 */
	public default EnumReadChannel getHotWaterOperatingStateChannel() {
		return this.channel(ChannelId.HOT_WATER_OPERATING_STATE);
	}

	/**
	 * Gets the value of {@link ChannelId#HOT_WATER_OPERATING_STATE}.
	 *
	 * @return the Channel value as {@link HotWaterOperatingState}
	 */
	public default HotWaterOperatingState getHotWaterOperatingState() {
		return this.getHotWaterOperatingStateChannel().value().asEnum();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#HOT_WATER_OPERATING_STATE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setHotWaterOperatingState(HotWaterOperatingState value) {
		this.getHotWaterOperatingStateChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#HOT_WATER_TOP_TEMPERATURE}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getHotWaterTopTemperatureChannel() {
		return this.channel(ChannelId.HOT_WATER_TOP_TEMPERATURE);
	}

	/**
	 * Gets the value of {@link ChannelId#HOT_WATER_TOP_TEMPERATURE} in [deci-°C].
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getHotWaterTopTemperature() {
		return this.getHotWaterTopTemperatureChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#HOT_WATER_TOP_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setHotWaterTopTemperature(Integer value) {
		this.getHotWaterTopTemperatureChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#HOT_WATER_TOP_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setHotWaterTopTemperature(int value) {
		this.getHotWaterTopTemperatureChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#HOT_WATER_BOTTOM_TEMPERATURE}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getHotWaterBottomTemperatureChannel() {
		return this.channel(ChannelId.HOT_WATER_BOTTOM_TEMPERATURE);
	}

	/**
	 * Gets the value of {@link ChannelId#HOT_WATER_BOTTOM_TEMPERATURE} in [deci-°C].
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getHotWaterBottomTemperature() {
		return this.getHotWaterBottomTemperatureChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#HOT_WATER_BOTTOM_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setHotWaterBottomTemperature(Integer value) {
		this.getHotWaterBottomTemperatureChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#HOT_WATER_BOTTOM_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setHotWaterBottomTemperature(int value) {
		this.getHotWaterBottomTemperatureChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#HOT_WATER_TARGET_TEMPERATURE}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getHotWaterTargetTemperatureChannel() {
		return this.channel(ChannelId.HOT_WATER_TARGET_TEMPERATURE);
	}

	/**
	 * Gets the value of {@link ChannelId#HOT_WATER_TARGET_TEMPERATURE} in [deci-°C].
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getHotWaterTargetTemperature() {
		return this.getHotWaterTargetTemperatureChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#HOT_WATER_TARGET_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setHotWaterTargetTemperature(Integer value) {
		this.getHotWaterTargetTemperatureChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#HOT_WATER_TARGET_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setHotWaterTargetTemperature(int value) {
		this.getHotWaterTargetTemperatureChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#HEATING_ERROR_NUMBER}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getHeatingErrorNumberChannel() {
		return this.channel(ChannelId.HEATING_ERROR_NUMBER);
	}

	/**
	 * Gets the value of {@link ChannelId#HEATING_ERROR_NUMBER}.
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getHeatingErrorNumber() {
		return this.getHeatingErrorNumberChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#HEATING_ERROR_NUMBER} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setHeatingErrorNumber(Integer value) {
		this.getHeatingErrorNumberChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#HEATING_ERROR_NUMBER} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setHeatingErrorNumber(int value) {
		this.getHeatingErrorNumberChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#HEATING_OPERATING_STATE}.
	 *
	 * @return the Channel
	 */
	public default EnumReadChannel getHeatingOperatingStateChannel() {
		return this.channel(ChannelId.HEATING_OPERATING_STATE);
	}

	/**
	 * Gets the value of {@link ChannelId#HEATING_OPERATING_STATE}.
	 *
	 * @return the Channel value as {@link HeatingOperatingState}
	 */
	public default HeatingOperatingState getHeatingOperatingState() {
		return this.getHeatingOperatingStateChannel().value().asEnum();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#HEATING_OPERATING_STATE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setHeatingOperatingState(HeatingOperatingState value) {
		this.getHeatingOperatingStateChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#HEATING_TOP_TEMPERATURE}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getHeatingTopTemperatureChannel() {
		return this.channel(ChannelId.HEATING_TOP_TEMPERATURE);
	}

	/**
	 * Gets the value of {@link ChannelId#HEATING_TOP_TEMPERATURE} in [deci-°C].
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getHeatingTopTemperature() {
		return this.getHeatingTopTemperatureChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#HEATING_TOP_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setHeatingTopTemperature(Integer value) {
		this.getHeatingTopTemperatureChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#HEATING_TOP_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setHeatingTopTemperature(int value) {
		this.getHeatingTopTemperatureChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#HEATING_BOTTOM_TEMPERATURE}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getHeatingBottomTemperatureChannel() {
		return this.channel(ChannelId.HEATING_BOTTOM_TEMPERATURE);
	}

	/**
	 * Gets the value of {@link ChannelId#HEATING_BOTTOM_TEMPERATURE} in [deci-°C].
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getHeatingBottomTemperature() {
		return this.getHeatingBottomTemperatureChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#HEATING_BOTTOM_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setHeatingBottomTemperature(Integer value) {
		this.getHeatingBottomTemperatureChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#HEATING_BOTTOM_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setHeatingBottomTemperature(int value) {
		this.getHeatingBottomTemperatureChannel().setNextValue(value);
	}

	/**
	 * Gets the Channel for {@link ChannelId#HEATING_MAX_TEMPERATURE}.
	 *
	 * @return the Channel
	 */
	public default IntegerReadChannel getHeatingMaxTemperatureChannel() {
		return this.channel(ChannelId.HEATING_MAX_TEMPERATURE);
	}

	/**
	 * Gets the value of {@link ChannelId#HEATING_MAX_TEMPERATURE} in [deci-°C].
	 *
	 * @return the Channel {@link Value}
	 */
	public default Value<Integer> getHeatingMaxTemperature() {
		return this.getHeatingMaxTemperatureChannel().value();
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#HEATING_MAX_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setHeatingMaxTemperature(Integer value) {
		this.getHeatingMaxTemperatureChannel().setNextValue(value);
	}

	/**
	 * Internal method to set the 'nextValue' on {@link ChannelId#HEATING_MAX_TEMPERATURE} Channel.
	 *
	 * @param value the next value
	 */
	public default void _setHeatingMaxTemperature(int value) {
		this.getHeatingMaxTemperatureChannel().setNextValue(value);
	}

}
