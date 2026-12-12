package io.openems.edge.core.host;

import static io.openems.common.utils.ReflectionUtils.setAttributeViaReflection;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import io.openems.common.OpenemsConstants;
import io.openems.common.oem.OpenemsEdgeOem;
import io.openems.common.oem.OpenemsEdgeOem.SystemUpdateParams;
import io.openems.edge.common.jsonrpc.request.GetSystemUpdateStateRequest;
import io.openems.edge.common.jsonrpc.response.ExecuteSystemCommandResponse;
import io.openems.edge.common.jsonrpc.response.ExecuteSystemCommandResponse.SystemCommandResponse;

public class SystemUpdateHandlerTest {

	private static final String CURRENT = OpenemsConstants.VERSION.toString();
	private static final String NEWER = (OpenemsConstants.VERSION_MAJOR + 1) + ".1.0";

	private static Stream<Arguments> aptCacheOutputs() {
		return Stream.of(//
				Arguments.of(List.of("openems:", "  Installed: " + CURRENT, "  Candidate: " + NEWER),
						"{\"available\":{\"currentVersion\":\"" + CURRENT + "\",\"latestVersion\":\"" + NEWER + "\"}}"),
				Arguments.of(List.of("openems:", "  Installed: " + CURRENT, "  Candidate: " + CURRENT),
						"{\"updated\":{\"version\":\"" + CURRENT + "\"}}"),
				Arguments.of(List.of("openems:", "  Installed: (none)", "  Candidate: (none)"), //
						"{\"unknown\":{}}"),
				Arguments.of(List.of(), //
						"{\"unknown\":{}}"));
	}

	@ParameterizedTest
	@MethodSource("aptCacheOutputs")
	public void testGetSystemUpdateStateFromApt(List<String> stdout, String expectedResult) throws Exception {
		var oem = mock(OpenemsEdgeOem.class);
		when(oem.getSystemUpdateParams()).thenReturn(new SystemUpdateParams("openems"));
		var operatingSystem = mock(OperatingSystem.class);
		when(operatingSystem.handleExecuteSystemCommandRequest(any())).thenReturn(CompletableFuture.completedFuture(
				new ExecuteSystemCommandResponse(UUID.randomUUID(), new SystemCommandResponse(stdout, List.of(), 0))));
		var host = mock(HostImpl.class);
		setAttributeViaReflection(host, "oem", oem);
		setAttributeViaReflection(host, "operatingSystem", operatingSystem);

		var sut = new SystemUpdateHandler(host);
		var response = sut.handleGetSystemUpdateStateRequest(new GetSystemUpdateStateRequest()).get();

		assertEquals(expectedResult, response.getResult().toString());
	}

}
