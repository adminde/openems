package io.openems.edge.heat.lambda;

import static io.openems.edge.bridge.modbus.api.ElementToChannelConverter.SCALE_FACTOR_1;
import static io.openems.edge.bridge.modbus.api.ElementToChannelConverter.SCALE_FACTOR_2;
import static io.openems.edge.bridge.modbus.api.ElementToChannelConverter.SCALE_FACTOR_MINUS_1;
import static io.openems.edge.bridge.modbus.api.ElementToChannelConverter.SCALE_FACTOR_MINUS_2;
import static io.openems.edge.common.channel.ChannelUtils.setValue;
import static io.openems.edge.common.event.EdgeEventConstants.TOPIC_CYCLE_AFTER_PROCESS_IMAGE;
import static org.osgi.service.component.annotations.ReferenceCardinality.MANDATORY;
import static org.osgi.service.component.annotations.ReferencePolicy.STATIC;
import static org.osgi.service.component.annotations.ReferencePolicyOption.GREEDY;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.osgi.service.component.ComponentContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.event.Event;
import org.osgi.service.event.EventHandler;
import org.osgi.service.event.propertytypes.EventTopics;
import org.osgi.service.metatype.annotations.Designate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.openems.common.exceptions.OpenemsError.OpenemsNamedException;
import io.openems.common.referencetarget.GenerateTargetsFromReferences;
import io.openems.edge.bridge.modbus.api.AbstractOpenemsModbusComponent;
import io.openems.edge.bridge.modbus.api.BridgeModbus;
import io.openems.edge.bridge.modbus.api.ElementToChannelConverter;
import io.openems.edge.bridge.modbus.api.ModbusComponent;
import io.openems.edge.bridge.modbus.api.ModbusProtocol;
import io.openems.edge.bridge.modbus.api.element.SignedDoublewordElement;
import io.openems.edge.bridge.modbus.api.element.SignedWordElement;
import io.openems.edge.bridge.modbus.api.element.UnsignedWordElement;
import io.openems.edge.bridge.modbus.api.task.FC16WriteRegistersTask;
import io.openems.edge.bridge.modbus.api.task.FC3ReadRegistersTask;
import io.openems.edge.common.component.OpenemsComponent;
import io.openems.edge.common.startstop.StartStop;
import io.openems.edge.common.startstop.StartStoppable;
import io.openems.edge.common.taskmanager.Priority;
import io.openems.edge.heat.api.ManagedSymmetricHeating;
import io.openems.edge.heat.api.SymmetricHeating;
import io.openems.edge.heat.lambda.enums.HeatPumpState;
import io.openems.edge.heat.pump.api.HeatPump;
import io.openems.edge.heat.pump.api.ManagedHeatPump;
import io.openems.edge.heat.tess.api.ThermalEss;

@Designate(ocd = Config.class, factory = true)
@Component(//
		name = HeatPumpLambdaImpl.FACTORY_ID, //
		immediate = true, //
		configurationPolicy = ConfigurationPolicy.REQUIRE)
@EventTopics({ //
		TOPIC_CYCLE_AFTER_PROCESS_IMAGE })
@GenerateTargetsFromReferences("Modbus")
public class HeatPumpLambdaImpl extends AbstractOpenemsModbusComponent implements HeatPumpLambda, ManagedHeatPump,
		HeatPump, ManagedSymmetricHeating, SymmetricHeating, StartStoppable, ModbusComponent, OpenemsComponent,
		EventHandler {

	public static final String FACTORY_ID = "HeatPump.Lambda";

	/*
	 * Lambda register addresses are composed of the module type as index, the
	 * module number as subindex and the data point: index * 1000 + subindex * 100
	 * + data point.
	 */
	private static final int HEAT_PUMP_INDEX = 1;
	private static final int HOT_WATER_INDEX = 2;
	private static final int HEATING_INDEX = 3;

	private final Logger log = LoggerFactory.getLogger(HeatPumpLambdaImpl.class);

	/**
	 * Converts the COP register in [0.01] to its dimensionless value. The scale
	 * factor converters would truncate it to an integer. A stopped compressor
	 * reports no COP, so the last measured COP is held as the best estimate for
	 * the next start.
	 */
	private final ElementToChannelConverter copConverter = new ElementToChannelConverter(//
			value -> {
				if (value == null) {
					return null;
				}
				if (((Number) value).intValue() > 0) {
					this.lastCop = ((Number) value).floatValue() / 100F;
				}
				return this.lastCop;
			}, //
			value -> value == null ? null : Math.round(((Number) value).floatValue() * 100F));

	private volatile Float lastCop = null;

	private final List<ThermalEss> thermalStorages = new CopyOnWriteArrayList<>();
	private volatile ThermalEss servedThermalStorage = null;

	private Config config;

	@Reference(//
			policy = STATIC, policyOption = GREEDY, cardinality = MANDATORY, //
			target = "(&(id=${config.modbus_id})(enabled=true))")
	protected void setModbus(BridgeModbus modbus) {
		super.setModbus(modbus);
	}

	public HeatPumpLambdaImpl() {
		super(//
				OpenemsComponent.ChannelId.values(), //
				ModbusComponent.ChannelId.values(), //
				SymmetricHeating.ChannelId.values(), //
				ManagedSymmetricHeating.ChannelId.values(), //
				HeatPump.ChannelId.values(), //
				ManagedHeatPump.ChannelId.values(), //
				StartStoppable.ChannelId.values(), //
				HeatPumpLambda.ChannelId.values() //
		);
	}

	@Activate
	private void activate(ComponentContext context, Config config) {
		this.config = config;
		super.activate(context, config.id(), config.alias(), config.enabled(), config.modbusUnitId());

		this._setMaxTemperature(Math.round(config.maxTemperature() * 10));
		this._setMaxThermalPower(config.maxThermalPower());
		this._setMinThermalPower(Math.min(config.minThermalPower(), config.maxThermalPower()));
	}

	@Override
	@Deactivate
	protected void deactivate() {
		super.deactivate();
	}

	@Override
	protected ModbusProtocol defineModbusProtocol() {
		final var heatPump = address(HEAT_PUMP_INDEX, this.config.heatPumpModule());
		var protocol = new ModbusProtocol(this, //
				new FC3ReadRegistersTask(2, Priority.LOW, //
						m(HeatPumpLambda.ChannelId.AMBIENT_TEMPERATURE, new SignedWordElement(2)), //
						m(HeatPumpLambda.ChannelId.AMBIENT_AVERAGE_TEMPERATURE, new SignedWordElement(3)), //
						m(HeatPumpLambda.ChannelId.CALCULATED_AMBIENT_TEMPERATURE, new SignedWordElement(4))), //

				new FC3ReadRegistersTask(100, Priority.HIGH, //
						m(HeatPumpLambda.ChannelId.ENERGY_MANAGER_ERROR_NUMBER, new SignedWordElement(100)), //
						m(HeatPumpLambda.ChannelId.ENERGY_MANAGER_OPERATING_MODE, new UnsignedWordElement(101)), //
						m(HeatPumpLambda.ChannelId.ENERGY_MANAGER_SURPLUS_POWER, new SignedWordElement(102)), //
						m(HeatPumpLambda.ChannelId.ENERGY_MANAGER_ACTIVE_POWER, new SignedWordElement(103)), //
						m(HeatPumpLambda.ChannelId.ENERGY_MANAGER_TARGET_ACTIVE_POWER, new SignedWordElement(104))), //

				new FC3ReadRegistersTask(heatPump, Priority.HIGH, //
						m(HeatPumpLambda.ChannelId.ERROR_STATE, new UnsignedWordElement(heatPump)), //
						m(HeatPumpLambda.ChannelId.ERROR_NUMBER, new SignedWordElement(heatPump + 1)), //
						m(HeatPumpLambda.ChannelId.HEAT_PUMP_STATE, new UnsignedWordElement(heatPump + 2)), //
						m(HeatPumpLambda.ChannelId.OPERATING_STATE, new UnsignedWordElement(heatPump + 3)), //
						m(new SignedWordElement(heatPump + 4)) //
								.m(HeatPump.ChannelId.SUPPLY_TEMPERATURE, SCALE_FACTOR_MINUS_1) //
								.m(SymmetricHeating.ChannelId.TEMPERATURE, SCALE_FACTOR_MINUS_1) //
								.build(), //
						m(HeatPump.ChannelId.RETURN_TEMPERATURE, new SignedWordElement(heatPump + 5),
								SCALE_FACTOR_MINUS_1), //
						m(HeatPumpLambda.ChannelId.FLOW_RATE, new SignedWordElement(heatPump + 6), SCALE_FACTOR_1), //
						m(HeatPumpLambda.ChannelId.SOURCE_INLET_TEMPERATURE, new SignedWordElement(heatPump + 7),
								SCALE_FACTOR_MINUS_1), //
						m(HeatPumpLambda.ChannelId.SOURCE_OUTLET_TEMPERATURE, new SignedWordElement(heatPump + 8),
								SCALE_FACTOR_MINUS_1), //
						m(HeatPumpLambda.ChannelId.SOURCE_FLOW_RATE, new SignedWordElement(heatPump + 9), SCALE_FACTOR_1), //
						m(HeatPumpLambda.ChannelId.COMPRESSOR_RATING, new UnsignedWordElement(heatPump + 10),
								SCALE_FACTOR_MINUS_2), //
						m(SymmetricHeating.ChannelId.THERMAL_POWER, new SignedWordElement(heatPump + 11),
								SCALE_FACTOR_2), //
						m(SymmetricHeating.ChannelId.ACTIVE_POWER, new SignedWordElement(heatPump + 12)), //
						m(HeatPump.ChannelId.COP, new SignedWordElement(heatPump + 13), this.copConverter)), //

				// The data points 14 to 18 are not defined by every firmware version.
				new FC3ReadRegistersTask(heatPump + 19, Priority.LOW, //
						m(HeatPumpLambda.ChannelId.BACKUP_HEATER_ACTIVE, new SignedWordElement(heatPump + 19)), //
						m(SymmetricHeating.ChannelId.ACTIVE_CONSUMPTION_ENERGY,
								new SignedDoublewordElement(heatPump + 20)), //
						m(SymmetricHeating.ChannelId.THERMAL_ENERGY, new SignedDoublewordElement(heatPump + 22))));

		if (!this.config.readOnlyMode()) {
			protocol.addTask(new FC16WriteRegistersTask(102, //
					m(HeatPumpLambda.ChannelId.ENERGY_MANAGER_SURPLUS_POWER, new SignedWordElement(102))));
		}

		if (this.config.hotWaterModule() > 0) {
			final var hotWater = address(HOT_WATER_INDEX, this.config.hotWaterModule());
			protocol.addTasks(//
					new FC3ReadRegistersTask(hotWater, Priority.HIGH, //
							m(HeatPumpLambda.ChannelId.HOT_WATER_ERROR_NUMBER, new SignedWordElement(hotWater)), //
							m(HeatPumpLambda.ChannelId.HOT_WATER_OPERATING_STATE, new UnsignedWordElement(hotWater + 1)), //
							m(HeatPumpLambda.ChannelId.HOT_WATER_TOP_TEMPERATURE, new SignedWordElement(hotWater + 2)), //
							m(HeatPumpLambda.ChannelId.HOT_WATER_BOTTOM_TEMPERATURE,
									new SignedWordElement(hotWater + 3))), //
					new FC3ReadRegistersTask(hotWater + 50, Priority.LOW, //
							m(HeatPumpLambda.ChannelId.HOT_WATER_TARGET_TEMPERATURE,
									new SignedWordElement(hotWater + 50))));
		}

		if (this.config.heatingModule() > 0) {
			final var heating = address(HEATING_INDEX, this.config.heatingModule());
			protocol.addTasks(//
					new FC3ReadRegistersTask(heating, Priority.HIGH, //
							m(HeatPumpLambda.ChannelId.HEATING_ERROR_NUMBER, new SignedWordElement(heating)), //
							m(HeatPumpLambda.ChannelId.HEATING_OPERATING_STATE, new UnsignedWordElement(heating + 1)), //
							m(HeatPumpLambda.ChannelId.HEATING_TOP_TEMPERATURE, new SignedWordElement(heating + 2)), //
							m(HeatPumpLambda.ChannelId.HEATING_BOTTOM_TEMPERATURE, new SignedWordElement(heating + 3))), //
					new FC3ReadRegistersTask(heating + 50, Priority.LOW, //
							m(HeatPumpLambda.ChannelId.HEATING_MAX_TEMPERATURE, new SignedWordElement(heating + 50))));
		}

		return protocol;
	}

	/**
	 * Gets the first register address of a Lambda module.
	 *
	 * @param index  the module type
	 * @param module the number of the module, starting at 1
	 * @return the register address
	 */
	private static int address(int index, int module) {
		return index * 1000 + (module - 1) * 100;
	}

	@Override
	public void bindThermalStorage(ThermalEss storage) {
		if (storage != null && !this.thermalStorages.contains(storage)) {
			this.thermalStorages.add(storage);
		}
	}

	@Override
	public void unbindThermalStorage(ThermalEss storage) {
		this.thermalStorages.remove(storage);
		if (storage != null && storage.equals(this.servedThermalStorage)) {
			this.servedThermalStorage = null;
		}
	}

	@Override
	public ThermalEss getThermalStorage() {
		return this.servedThermalStorage;
	}

	@Override
	public void setStartStop(StartStop value) {
		// The heat pump starts and stops autonomously with its heat demand. The
		// StartStop Channel reflects the actual compressor runtime.
	}

	@Override
	public void handleEvent(Event event) {
		if (!this.isEnabled()) {
			return;
		}
		switch (event.getTopic()) {
		case TOPIC_CYCLE_AFTER_PROCESS_IMAGE //
			-> {
			this.updateStartStop();
			this.updateServedThermalStorage();
			this.updateTargetActivePowerLimits();
			this.handleTargetActivePower();
		}
		}
	}

	/**
	 * Publishes whether the compressor runs. Starting the pumps precedes the
	 * compressor start and does not count as running yet.
	 */
	private void updateStartStop() {
		HeatPumpState state = this.getHeatPumpState();
		this._setStartStop(switch (state) {
		case UNDEFINED -> StartStop.UNDEFINED;
		case START_COMPRESSOR, PRE_REGULATION, REGULATION, COOLING, DEFROSTING -> StartStop.START;
		case INIT, REFERENCE, RESTART_BLOCK, READY, START_PUMPS, STOPPING, FAULT_LOCK, ALARM_BLOCK, ERROR_RESET //
			-> StartStop.STOP;
		});
	}

	/**
	 * Publishes the electrical range of the heat pump, derived from its thermal
	 * range and the current COP.
	 */
	private void updateTargetActivePowerLimits() {
		var cop = this.getCop().get();
		if (cop == null || cop <= 0) {
			this._setMaxTargetActivePower(null);
			this._setMinTargetActivePower(null);
			return;
		}
		this._setMaxTargetActivePower(Math.round(this.config.maxThermalPower() / cop));
		this._setMinTargetActivePower(
				Math.round(Math.min(this.config.minThermalPower(), this.config.maxThermalPower()) / cop));
	}

	/**
	 * Reports the Active Power target to the Lambda E-Manager as surplus at the
	 * grid connection point. The E-Manager expects a measurement that includes the
	 * consumption of its heat pumps, so the surplus is the target reduced by their
	 * current consumption. Without a target the reported surplus corresponds to a
	 * target of zero and the heat pump follows its own heat demand. The target of
	 * the previous cycle is applied, as storages request power after this
	 * Component has processed its cycle.
	 */
	private void handleTargetActivePower() {
		var target = this.getTargetActivePowerChannel().getNextWriteValueAndReset();
		if (this.config.readOnlyMode()) {
			setValue(this, ManagedSymmetricHeating.ChannelId.CONTROL_NOT_ALLOWED, true);
			return;
		}
		setValue(this, ManagedSymmetricHeating.ChannelId.CONTROL_NOT_ALLOWED, false);
		var consumption = this.getEnergyManagerActivePower().orElse(0);
		var surplus = Math.clamp((long) target.orElse(0) - consumption, Short.MIN_VALUE, Short.MAX_VALUE);
		try {
			this.setEnergyManagerSurplusPower(surplus);
		} catch (OpenemsNamedException e) {
			this.logWarn(this.log, "Unable to report surplus power: " + e.getMessage());
		}
	}

	/**
	 * Derives the storage the heat pump currently charges from its operating
	 * state. A defrost cycle draws its heat from the storage served before.
	 */
	private void updateServedThermalStorage() {
		this.servedThermalStorage = switch (this.getOperatingState()) {
		case HEATING -> this.boundThermalStorage(this.config.heatingStorage_id());
		case HOT_WATER -> this.boundThermalStorage(this.config.hotWaterStorage_id());
		case DEFROST -> this.servedThermalStorage;
		default -> null;
		};
	}

	/**
	 * Gets the bound storage with the given Component-ID.
	 *
	 * @param id the Component-ID
	 * @return the {@link ThermalEss}, or null if no such storage is bound
	 */
	private ThermalEss boundThermalStorage(String id) {
		for (var storage : this.thermalStorages) {
			if (storage.id().equals(id)) {
				return storage;
			}
		}
		return null;
	}

	@Override
	public String debugLog() {
		return this.getOperatingState().getName() //
				+ "|P:" + this.getActivePower().asString() //
				+ "|Pth:" + this.getThermalPower().asString() //
				+ "|COP:" + this.getCop().asString();
	}
}
