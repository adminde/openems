package io.openems.edge.core.host;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.openems.common.OpenemsConstants;
import io.openems.common.exceptions.OpenemsError.OpenemsNamedException;
import io.openems.common.exceptions.OpenemsException;
import io.openems.common.jsonrpc.base.JsonrpcResponseSuccess;
import io.openems.common.utils.ThreadPoolUtils;
import io.openems.edge.common.jsonrpc.base.GetSystemUpdateState.UpdateState;
import io.openems.edge.common.jsonrpc.request.ExecuteSystemCommandRequest;
import io.openems.edge.common.jsonrpc.request.ExecuteSystemUpdateRequest;
import io.openems.edge.common.jsonrpc.request.GetSystemUpdateStateRequest;
import io.openems.edge.common.jsonrpc.response.ExecuteSystemCommandResponse;
import io.openems.edge.common.jsonrpc.response.GetSystemUpdateStateResponse;
import okhttp3.OkHttpClient;
import okhttp3.Request;

public class SystemUpdateHandler {

	private static final int SHORT_TIMEOUT = 10; // [s]

	private static final String MARKER_BASH_TRACE = "+-+-+-+ ";
	private static final String MARKER = "#-#-#-# ";
	private static final String MARKER_FINISHED = MARKER + "FINISHED ";
	private static final String MARKER_FINISHED_SUCCESSFULLY = MARKER_FINISHED + "SUCCESSFULLY";
	private static final String MARKER_FINISHED_WITH_ERROR = MARKER_FINISHED + "WITH ERROR";

	private static final String APT_CANDIDATE = "Candidate:";
	private static final String APT_NO_CANDIDATE = "(none)";

	private final Logger log = LoggerFactory.getLogger(SystemUpdateHandler.class);
	private final HostImpl parent;
	private final UpdateState updateState = new UpdateState();

	private final ExecutorService executor = Executors.newCachedThreadPool();

	public SystemUpdateHandler(HostImpl parent) {
		this.parent = parent;
	}

	/**
	 * Deactivates the {@link SystemUpdateHandler}.
	 */
	public void deactivate() {
		ThreadPoolUtils.shutdownAndAwaitTermination(this.executor, 1);
	}

	/**
	 * Handles a {@link GetSystemUpdateStateRequest}.
	 *
	 * @param request the {@link GetSystemUpdateStateRequest}
	 * @return the Future JSON-RPC Response
	 * @throws OpenemsNamedException on error
	 */
	protected CompletableFuture<JsonrpcResponseSuccess> handleGetSystemUpdateStateRequest(
			GetSystemUpdateStateRequest request) throws OpenemsNamedException {
		final var params = this.parent.oem.getSystemUpdateParams();
		final var result = new CompletableFuture<JsonrpcResponseSuccess>();

		if (this.updateState.isRunning()) {
			result.complete(GetSystemUpdateStateResponse.isRunning(request.getId(), this.updateState));

		} else if (params.latestVersionUrl() == null) {
			if (params.packageName() == null) {
				result.complete(GetSystemUpdateStateResponse.isUnknown(request.getId()));
				return result;
			}

			// Ask apt for the candidate of the package and compare it with the version of
			// the running code. An Edge without the package or without apt gets no
			// candidate and reports an unknown state.
			this.executeSystemCommand("apt-cache policy " + params.packageName(), SHORT_TIMEOUT)
					.whenComplete((response, ex) -> {
						if (ex != null) {
							result.completeExceptionally(ex);
							return;
						}
						var candidate = parseAptCandidate(response.scr.stdout());
						if (candidate == null) {
							result.complete(GetSystemUpdateStateResponse.isUnknown(request.getId()));
							return;
						}
						result.complete(GetSystemUpdateStateResponse.from(request.getId(),
								OpenemsConstants.VERSION.toString(), candidate));
					});

		} else {
			// Read currently installed version
			this.executeSystemCommand("dpkg-query --showformat='${Version}' --show " + params.packageName(), //
					SHORT_TIMEOUT).whenComplete((response, ex) -> {
						if (ex != null) {
							result.completeExceptionally(ex);
							return;
						}
						var stdout = response.scr.stdout();
						if (stdout.isEmpty()) {
							result.completeExceptionally(new IOException("Could not read dpkg-query result."));
							return;
						}
						var currentVersion = stdout.getFirst();

						// Read latest version
						try {
							var latestVersion = this.download(params.latestVersionUrl()).trim();
							result.complete(
									GetSystemUpdateStateResponse.from(request.getId(), currentVersion, latestVersion));

						} catch (IOException e) {
							result.completeExceptionally(e);
							return;
						}
					});
		}
		return result;
	}

	/**
	 * Parses the candidate version from the output of 'apt-cache policy'.
	 *
	 * @param lines the output lines
	 * @return the candidate version, or null if apt offers none
	 */
	private static String parseAptCandidate(List<String> lines) {
		for (var line : lines) {
			var trimmed = line.trim();
			if (!trimmed.startsWith(APT_CANDIDATE)) {
				continue;
			}
			var candidate = trimmed.substring(APT_CANDIDATE.length()).trim();
			return candidate.isEmpty() || candidate.equals(APT_NO_CANDIDATE) ? null : candidate;
		}
		return null;
	}

	/**
	 * Builds the update script that upgrades the given package with apt-get.
	 *
	 * <p>
	 * The script runs with the privileges of the Edge. It calls apt-get through
	 * sudo unless the Edge runs as root, so that sudoers can allow exactly these
	 * commands.
	 *
	 * @param packageName the name of the Debian package
	 * @return the script
	 */
	private static String buildAptUpgradeScript(String packageName) {
		return """
				SUDO=$([ "$(id -u)" -eq 0 ] || echo "/usr/bin/sudo -n")
				$SUDO /usr/bin/apt-get update
				$SUDO /usr/bin/apt-get install --only-upgrade -y %s
				""".formatted(packageName);
	}

	private String download(String url) throws IOException {
		var client = new OkHttpClient();
		var r = new Request.Builder() //
				.url(url) //
				.build();
		try (var resp = client.newCall(r).execute()) {
			if (!resp.isSuccessful()) {
				throw new IOException(resp.message());
			}

			return resp.body().string().trim();
		}
	}

	/**
	 * Handles a {@link ExecuteSystemUpdateRequest} and makes sure the update is
	 * executed only once.
	 *
	 * @param request the {@link ExecuteSystemUpdateRequest}
	 * @return the {@link JsonrpcResponseSuccess}
	 * @throws OpenemsNamedException on error
	 */
	protected CompletableFuture<JsonrpcResponseSuccess> handleExecuteSystemUpdateRequest(
			ExecuteSystemUpdateRequest request) throws OpenemsNamedException {
		if (this.updateState.isRunning()) {
			throw new OpenemsException("System Update is already running");

		}
		this.updateState.reset();
		this.updateState.setRunning(true);
		this.updateState.setDebugMode(request.isDebug());

		var result = new CompletableFuture<JsonrpcResponseSuccess>();
		this.executor.execute(() -> {
			var response = GetSystemUpdateStateResponse.isRunning(request.getId(), this.updateState);
			try {
				this.executeUpdate();
				this.updateState.setPercentCompleted(100);
				this.updateState.addLog("# Finished successfully");
				result.complete(response);

			} catch (Exception e) {
				this.updateState.addLog("# Finished with error");
				this.parent.logError(this.log, "Error while executing System Update: " + e.getMessage());
				e.printStackTrace();
				result.completeExceptionally(new OpenemsException(e.getMessage() + "\n" + response.toString()));
			}
			this.updateState.setRunning(false);
		});
		return result;
	}

	private void executeUpdate() throws Exception {
		final var params = this.parent.oem.getSystemUpdateParams();
		Path logFile = null;
		Path scriptFile = null;
		try {
			logFile = Files.createTempFile("system-update-log-", null);
			this.updateState.addLog("# Creating Logfile [" + logFile + "]");

			final String updateScript;
			if (params.updateScriptPath() != null) {
				this.updateState.addLog("# Downloading update script " //
						+ "[" + params.updateScriptPath() + "]");
				updateScript = this.download(params.updateScriptPath());

			} else if (params.packageName() != null) {
				this.updateState.addLog("# Upgrading package [" + params.packageName() + "] with apt-get");
				updateScript = buildAptUpgradeScript(params.packageName());

			} else {
				throw new OpenemsException("System Update is not configured");
			}

			scriptFile = Files.createTempFile("system-update-script-", null);
			var script = "export PS4='" + MARKER_BASH_TRACE + "${LINENO} '; \n" + updateScript;
			Files.write(scriptFile, script.getBytes(StandardCharsets.US_ASCII));
			final float totalNumberOfLines = script.split("\r\n|\r|\n").length;

			// Make sure 'at' command is available
			if (this.executeSystemCommand("which at", SHORT_TIMEOUT).get().scr.stdout().isEmpty()) {
				this.updateState.addLog("# Command 'at' is missing");

				{
					this.updateState.addLog("# Executing 'apt-get update'");
					var response = this.executeAdminCommand("apt-get update", 3600).get();
					this.updateState.addLog("'apt-get update'", response);
					if (response.scr.exitcode() != 0) {
						throw new Exception("'apt-get update' failed");
					}
				}
				{
					this.updateState.addLog("# Executing 'apt-get install at'");
					var response = this.executeAdminCommand("apt-get -y install at", 3600).get();
					this.updateState.addLog("'apt-get install at'", response);
					if (response.scr.exitcode() != 0) {
						throw new Exception("'apt-get install at' failed");
					}
				}
			}

			// Execute Update Script
			{
				this.updateState.addLog("# Executing update script [" + scriptFile + "]");
				var scriptParams = Objects.requireNonNullElse(params.updateScriptParams(), "");
				var response = this.executeSystemCommand("echo '" //
						+ "  {" //
						+ "    bash -ex " + scriptFile.toString() + " " + scriptParams + "; " //
						+ "    if [ $? -eq 0 ]; then " //
						+ "      echo \"" + MARKER_FINISHED_SUCCESSFULLY + "\"; " //
						+ "    else " //
						+ "      echo \"" + MARKER_FINISHED_WITH_ERROR + "\"; " //
						+ "    fi; " //
						+ "  } >" + logFile.toAbsolutePath() + " 2>&1' " //
						+ "| at now", SHORT_TIMEOUT).get();
				if (response.scr.exitcode() != 0) {
					throw new Exception("Executing update script [" + scriptFile + "] failed");
				}
			}

			// Read log output
			var keepReading = true;

			try (final var reader = new BufferedReader(
					new InputStreamReader(new FileInputStream(logFile.toFile()), StandardCharsets.ISO_8859_1))) {
				while (keepReading) {
					final var line = reader.readLine();
					if (line == null) {
						// wait until there is more of the file for us to read
						Thread.sleep(500);
						continue;
					}

					final String log;
					if (line.startsWith(MARKER_BASH_TRACE)) {
						/*
						 * Update percent completed + reformat commands
						 */
						var lineWithNumber = line.substring(MARKER_BASH_TRACE.length());
						var lengthOfNumber = lineWithNumber.indexOf(" ");
						// Parse number of line and calculate percent completed
						var numberOfLine = Integer.parseInt(lineWithNumber.substring(0, lengthOfNumber));
						this.updateState.setPercentCompleted(Math.round(numberOfLine * 100 / totalNumberOfLines));
						// Strip number of line and prefix with '#'
						log = "# " + lineWithNumber.substring(lengthOfNumber);

					} else if (line.contains(MARKER_FINISHED)) {
						/*
						 * Finished update script
						 */
						if (line.contains(MARKER_FINISHED_WITH_ERROR)) {
							// Finished with error
							throw new Exception("Error while executing update script");
						}
						// Else: finished successfully
						break;

					} else {
						log = line;
					}

					if (log != null) {
						this.updateState.addLog(log);
					}
				}
			}

		} finally {
			// Cleanup
			if (logFile != null) {
				try {
					Files.delete(logFile);
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
			if (scriptFile != null) {
				try {
					Files.delete(scriptFile);
				} catch (IOException e) {
					e.printStackTrace();
				}
			}
		}
	}

	private CompletableFuture<ExecuteSystemCommandResponse> executeSystemCommand(String command, int timeoutSeconds)
			throws OpenemsNamedException {
		final var runInBackground = false;
		return this.parent.operatingSystem.handleExecuteSystemCommandRequest(
				ExecuteSystemCommandRequest.withoutAuthentication(command, runInBackground, timeoutSeconds));
	}

	private CompletableFuture<ExecuteSystemCommandResponse> executeAdminCommand(String command, int timeoutSeconds)
			throws OpenemsNamedException {
		final var runInBackground = false;
		return this.parent.operatingSystem.handleExecuteSystemCommandRequest(
				ExecuteSystemCommandRequest.withRootPrivileges(command, runInBackground, timeoutSeconds));
	}

}
