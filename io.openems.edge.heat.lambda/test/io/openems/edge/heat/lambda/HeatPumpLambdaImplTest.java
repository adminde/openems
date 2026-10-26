package io.openems.edge.heat.lambda;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import io.openems.edge.bridge.modbus.test.DummyModbusBridge;
import io.openems.edge.common.startstop.StartStop;
import io.openems.edge.common.startstop.StartStoppable;
import io.openems.edge.common.test.AbstractComponentTest.TestCase;
import io.openems.edge.common.test.ComponentTest;
import io.openems.edge.heat.api.ManagedSymmetricHeating;
import io.openems.edge.heat.api.SymmetricHeating;
import io.openems.edge.heat.lambda.enums.HeatPumpState;
import io.openems.edge.heat.lambda.enums.OperatingMode;
import io.openems.edge.heat.lambda.enums.OperatingState;
import io.openems.edge.heat.pump.api.HeatPump;
import io.openems.edge.heat.test.DummyThermalEss;

class HeatPumpLambdaImplTest {

	/*
	 * Low priority read tasks are executed one per cycle, so all registers are
	 * read after a few cycles.
	 */
	private static final int CYCLES_TO_READ_ALL = 6;

	private static DummyModbusBridge createBridge() {
		return new DummyModbusBridge("modbus0") //
				// Ambient temperatures in [0.1 °C]
				.withRegisters(2, 85, 80, 82) //
				// E-Manager: error number, operating mode, surplus, actual and target power
				.withRegisters(100, 0, 1, 0, 1500, 1800) //
				// Heat pump module: states, temperatures in [0.01 °C], flow in [0.01 l/min],
				// compressor rating in [0.01 %], thermal power in [0.1 kW], electrical power
				// in [W] and COP in [0.01]
				.withRegisters(1000, 0, 0, 7, 1, 3512, 3012, 2000, 512, 212, 3000, 4550, 52, 1300, 400) //
				// Backup heater relay and the energy statistics in [Wh] as INT32
				.withRegisters(1019, 0, 0x0001, 0xE240, 0x0007, 0xA120) //
				// Hot water module: error number, operating state, temperatures in [0.1 °C]
				.withRegisters(2000, 0, 1, 512, 438) //
				.withRegisters(2050, 500) //
				// Buffer module of the heating storage
				.withRegisters(3000, 0, 1, 452, 300) //
				.withRegisters(3050, 550);
	}

	@Test
	void testRead() throws Exception {
		var test = new ComponentTest(new HeatPumpLambdaImpl()) //
				.addReference("setModbus", createBridge()) //
				.activate(MyConfig.create() //
						.setId("heatPump0") //
						.setModbusId("modbus0") //
						.build());
		for (var i = 0; i < CYCLES_TO_READ_ALL; i++) {
			test.next(new TestCase());
		}
		test.next(new TestCase() //
				.output(HeatPumpLambda.ChannelId.AMBIENT_TEMPERATURE, 85) //
				.output(HeatPumpLambda.ChannelId.ENERGY_MANAGER_OPERATING_MODE, OperatingMode.AUTOMATIC) //
				.output(HeatPumpLambda.ChannelId.ENERGY_MANAGER_ACTIVE_POWER, 1500) //
				.output(HeatPumpLambda.ChannelId.ENERGY_MANAGER_TARGET_ACTIVE_POWER, 1800) //
				.output(HeatPumpLambda.ChannelId.HEAT_PUMP_STATE, HeatPumpState.REGULATION) //
				.output(HeatPumpLambda.ChannelId.OPERATING_STATE, OperatingState.HEATING) //
				.output(HeatPump.ChannelId.SUPPLY_TEMPERATURE, 351) //
				.output(SymmetricHeating.ChannelId.TEMPERATURE, 351) //
				.output(HeatPump.ChannelId.RETURN_TEMPERATURE, 301) //
				.output(HeatPumpLambda.ChannelId.FLOW_RATE, 20000) //
				.output(HeatPumpLambda.ChannelId.SOURCE_INLET_TEMPERATURE, 51) //
				.output(HeatPumpLambda.ChannelId.SOURCE_OUTLET_TEMPERATURE, 21) //
				.output(HeatPumpLambda.ChannelId.COMPRESSOR_RATING, 45) //
				.output(SymmetricHeating.ChannelId.THERMAL_POWER, 5200) //
				.output(SymmetricHeating.ChannelId.ACTIVE_POWER, 1300) //
				.output(HeatPump.ChannelId.COP, 4F) //
				.output(SymmetricHeating.ChannelId.THERMAL_EFFICIENCY, 400) //
				.output(StartStoppable.ChannelId.START_STOP, StartStop.START) //
				.output(HeatPumpLambda.ChannelId.BACKUP_HEATER_ACTIVE, false) //
				.output(SymmetricHeating.ChannelId.ACTIVE_CONSUMPTION_ENERGY, 123456L) //
				.output(SymmetricHeating.ChannelId.THERMAL_ENERGY, 500000L) //
				.output(HeatPumpLambda.ChannelId.HOT_WATER_TOP_TEMPERATURE, 512) //
				.output(HeatPumpLambda.ChannelId.HOT_WATER_BOTTOM_TEMPERATURE, 438) //
				.output(HeatPumpLambda.ChannelId.HOT_WATER_TARGET_TEMPERATURE, 500) //
				.output(HeatPumpLambda.ChannelId.HEATING_TOP_TEMPERATURE, 452) //
				.output(HeatPumpLambda.ChannelId.HEATING_BOTTOM_TEMPERATURE, 300) //
				.output(HeatPumpLambda.ChannelId.HEATING_MAX_TEMPERATURE, 550) //
				.output(HeatPump.ChannelId.MAX_TEMPERATURE, 700) //
				.output(HeatPump.ChannelId.MAX_THERMAL_POWER, 13000) //
				.output(HeatPump.ChannelId.MIN_THERMAL_POWER, 3000) //
				.output(ManagedSymmetricHeating.ChannelId.MAX_TARGET_ACTIVE_POWER, 3250) //
				.output(ManagedSymmetricHeating.ChannelId.MIN_TARGET_ACTIVE_POWER, 750) //
				.output(ManagedSymmetricHeating.ChannelId.CONTROL_NOT_ALLOWED, true)) //
				.deactivate();
	}

	@Test
	void testReadOnlyModeWritesNothing() throws Exception {
		var sut = new HeatPumpLambdaImpl();
		var test = new ComponentTest(sut) //
				.addReference("setModbus", createBridge()) //
				.activate(MyConfig.create() //
						.setId("heatPump0") //
						.setModbusId("modbus0") //
						.build());
		sut.applyPower(null, 3000);
		test.next(new TestCase());
		assertTrue(sut.getEnergyManagerSurplusPowerChannel().getNextWriteValue().isEmpty());
		assertTrue(sut.getTargetActivePowerChannel().getNextWriteValue().isEmpty());
		test.deactivate();
	}

	@Test
	void testSurplusPower() throws Exception {
		var sut = new HeatPumpLambdaImpl();
		var test = new ComponentTest(sut) //
				.addReference("setModbus", createBridge()) //
				.activate(MyConfig.create() //
						.setId("heatPump0") //
						.setModbusId("modbus0") //
						.setReadOnlyMode(false) //
						.build());

		sut.applyPower(null, 3000);
		test.next(new TestCase("Target above the current consumption of 1500 W") //
				.output(ManagedSymmetricHeating.ChannelId.CONTROL_NOT_ALLOWED, false));
		assertEquals(1500, sut.getEnergyManagerSurplusPowerChannel().getNextWriteValue().get());

		test.next(new TestCase("Without a target the heat pump follows its own heat demand"));
		assertEquals(-1500, sut.getEnergyManagerSurplusPowerChannel().getNextWriteValue().get());

		sut.applyPower(null, 40000);
		test.next(new TestCase("Surplus is limited to the INT16 register range"));
		assertEquals(32767, sut.getEnergyManagerSurplusPowerChannel().getNextWriteValue().get());

		test.deactivate();
	}

	@Test
	void testCopIsHeldWhileStopped() throws Exception {
		var bridge = createBridge();
		var test = new ComponentTest(new HeatPumpLambdaImpl()) //
				.addReference("setModbus", bridge) //
				.activate(MyConfig.create() //
						.setId("heatPump0") //
						.setModbusId("modbus0") //
						.build()) //
				.next(new TestCase() //
						.output(HeatPump.ChannelId.COP, 4F));
		bridge.withRegister(1002, 3) //
				.withRegister(1013, 0);
		test.next(new TestCase("Stopped compressor reports no COP") //
				.output(StartStoppable.ChannelId.START_STOP, StartStop.STOP) //
				.output(HeatPump.ChannelId.COP, 4F) //
				.output(ManagedSymmetricHeating.ChannelId.MAX_TARGET_ACTIVE_POWER, 3250)) //
				.deactivate();
	}

	@Test
	void testSecondHeatPumpModule() throws Exception {
		new ComponentTest(new HeatPumpLambdaImpl()) //
				.addReference("setModbus", new DummyModbusBridge("modbus0") //
						.withRegisters(1100, 0, 0, 4, 2, 4210, 3815, 0, 0, 0, 0, 0, 0, 0, 0)) //
				.activate(MyConfig.create() //
						.setId("heatPump0") //
						.setModbusId("modbus0") //
						.setHeatPumpModule(2) //
						.setHotWaterModule(0) //
						.setHeatingModule(0) //
						.build()) //
				.next(new TestCase() //
						.output(HeatPumpLambda.ChannelId.HEAT_PUMP_STATE, HeatPumpState.START_PUMPS) //
						.output(HeatPumpLambda.ChannelId.OPERATING_STATE, OperatingState.HOT_WATER) //
						.output(HeatPump.ChannelId.SUPPLY_TEMPERATURE, 421) //
						.output(HeatPump.ChannelId.RETURN_TEMPERATURE, 381) //
						.output(StartStoppable.ChannelId.START_STOP, StartStop.STOP)) //
				.deactivate();
	}

	@Test
	void testServedThermalStorage() throws Exception {
		var bridge = createBridge();
		var sut = new HeatPumpLambdaImpl();
		var hotWater = new DummyThermalEss("tess0");
		var heating = new DummyThermalEss("tess1");
		var test = new ComponentTest(sut) //
				.addReference("setModbus", bridge) //
				.activate(MyConfig.create() //
						.setId("heatPump0") //
						.setModbusId("modbus0") //
						.setHotWaterStorageId("tess0") //
						.setHeatingStorageId("tess1") //
						.build());
		sut.bindThermalStorage(hotWater);
		sut.bindThermalStorage(heating);

		test.next(new TestCase("Heating"));
		assertEquals(heating, sut.getThermalStorage());

		bridge.withRegister(1003, 5);
		test.next(new TestCase("Defrost keeps the storage served before"));
		assertEquals(heating, sut.getThermalStorage());

		bridge.withRegister(1003, 2);
		test.next(new TestCase("Hot water"));
		assertEquals(hotWater, sut.getThermalStorage());

		bridge.withRegister(1003, 0);
		test.next(new TestCase("Standby"));
		assertNull(sut.getThermalStorage());

		bridge.withRegister(1003, 2);
		sut.unbindThermalStorage(hotWater);
		test.next(new TestCase("Hot water storage not bound"));
		assertNull(sut.getThermalStorage());

		test.deactivate();
	}

}
