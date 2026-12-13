# AGENTS.md

## Project Overview

OpenEMS (FEMS) is a modular energy management system:

- **Edge** (`io.openems.edge.*`) runs on site, controls devices, executes energy logic and runs mostly on low-power computers (1gb ram, 2 cores, 4gb disk).
- **Backend** (`io.openems.backend.*`) aggregates, monitors, and supports remote control.
- **UI** (`ui/`) is the Angular/Ionic frontend for real-time monitoring.

Main stacks: Java 21, Gradle, OSGi/bnd workspace, JUnit, Angular/Ionic.

## Working Style

- Prefer small, focused diffs. Formatting changes to files you touch are not considered unrelated churn: run the project's formatter on every file you change (see `ui/AGENTS.md` for the UI), even if it reformats pre-existing lines in those files.
- Java files must be equivalent to the output of Eclipse "Source > Format" (JDT default profile) plus "Organize Imports"; no custom formatter profile is used. See `.github/skills/oe-java-format/SKILL.md` for how to apply and verify this, including headless verification.
- Prefer self-explanatory code with clear names and simple structure. Add comments only when they explain non-obvious intent, constraints, or tradeoffs. Comments should be only in English.
- Preserve existing behavior unless a change is explicitly requested.
- Follow nearby code and existing FEMS/OpenEMS utilities, modules, helper APIs, and configuration patterns before adding abstractions.
- Use the existing Utils classes where possible (e.g. `io.openems.common.utils.*` like `JsonUtils`, `TextProvider`, `ReflectionUtils`, or `io.openems.edge.common.channel.ChannelUtils`) instead of hand-rolled helpers; this applies to production code and tests.
- Run the narrowest relevant validation for the changed area.
- Do not bump dependencies, wrappers, plugins, or introduce new frameworks unless explicitly requested.
- `cnf/pom.xml` must explicitly declare every Maven dependency of the OSGi runtime, including transitive ones, so it acts as a complete and reliable SBOM. When adding a dependency, also add its compile- and runtime-scope transitive dependencies at the same version (skip `optional`, `provided`, and `test` scopes) and verify with the app resolve tasks (e.g. `.\gradlew.bat :io.openems.backend.application:resolve.BackendApp`).
- Never create a Git commit without asking the user first. Leave changes uncommitted for review; commit only after the user explicitly confirms (or asks you to commit).
- For a change that spans several files, present a short plan first and wait for the OK. Ask when a source contradicts the task instead of deviating silently.
- Build only what the current task needs. No speculative abstractions, unused parameters or config properties nobody sets. Every config property shows up in the Apache Felix Web Console and the UI. Delete dead code.
- Never invent measurements, register addresses, scale factors or other device data. Take them from the datasheet, the device or existing code, or say that they are unknown.
- When reporting results, name every check that ran and every check that did not run.
- Stage only the files you changed and never pick up uncommitted work of others. Use a worktree of your own when other sessions share the checkout.
- Never commit real credentials, API keys or addresses of real installations. Use placeholders in configs, tests and docs.
- Never commit working documents such as drafts, plans, step lists or session notes.
- Clean up when the work is done: remove your worktree, delete merged branches, and remove the containers, volumes, images, temporary configs and build output that the work created. Keep the Gradle and npm caches.

## Comments

A comment is written for every reader of the code, never for a specific person or for the session that produced it. Write one only when it adds lasting value by explaining something non-obvious, such as an invariant, a domain rule or a protocol quirk.

- Never narrate your own work or the reason for a change ("changed this because", "as requested", "now uses X instead of Y"). That belongs in the commit message or the pull request.
- Keep comments factual and timeless. Describe what the code does or why a constraint exists, not how it got there.
- Write comments as complete, simple sentences that start with a capital letter. When a comment holds two thoughts, write two sentences or join them with a word such as "because", "so" or "while" instead of a dash or a semicolon.
- Prefer finishing the work over leaving a TODO. When a TODO stays, say what is missing and why it cannot be done now.

This applies to `//`, `/* */`, Javadoc and HTML `<!-- -->` comments alike.

```java
// Bad: narrates the change and joins two thoughts with a dash.
// Changed to cache the limit as requested – reading it was slow.
this.limit = this.readLimit();

// Good: explains why the code looks the way it does.
// The limit is cached because reading it from the device takes several cycles.
this.limit = this.readLimit();
```

## Java / Edge / Backend

- Bundles are top-level directories. Components use OSGi annotations such as `@Component`, `@Activate`, `@Reference`, `@Designate`, and config via `@ObjectClassDefinition`.
- Bundle names tell their role: `io.openems.edge.*` for Edge bundles (devices, controllers, schedulers, bridges), `io.openems.backend.*` for Backend bundles, `io.openems.common.*` for code shared by Edge and Backend, `io.openems.shared.*` for shared utilities, `io.openems.wrapper` for OSGi wrappers of non-OSGi libraries and `io.openems.oem.*` for OEM customizations.
- Device capabilities are expressed through natures like `ManagedSymmetricEss`, `ElectricityMeter`, and `EssDcCharger`.
- Implementation classes must explicitly list all parent interfaces of child natures; otherwise OpenEMS nature detection does not work.
- Channels are the main runtime data exchange mechanism; prefer existing typed `ChannelId` patterns and static imports for channel IDs/constants.
- Prefer `ChannelUtils.setValue(component, ChannelId, value)` (and the matching `ChannelUtils` variants) over generated `_set...()` methods or direct `channel.setNextValue()` calls.
- When adding a `ChannelId`, follow `.github/skills/oe-channel/SKILL.md`.
- Edge logic is cycle/event driven via `EdgeEventConstants` topics. For controller changes, consider scheduler order, channel interactions, ESS/grid/PV/load energy flow, and production debugging.
- In each Edge cycle the `nextValue` of every channel becomes its `value` first, then the scheduler runs the controllers in order, then the values are persisted. A value set in one cycle is therefore read by other components only in the next cycle.
- Devices talk through bridges: `io.openems.edge.bridge.modbus` (Modbus TCP and RTU), `io.openems.edge.bridge.http`, `io.openems.edge.bridge.mbus` and `io.openems.edge.bridge.mqtt`.
- Modbus devices should use the existing `io.openems.edge.bridge.modbus` protocol/register mapping patterns.
- No unit suffixes such as `Wh`, `Deci`, `Sec` or `Millis` in channel ids, config methods, fields or variables. The unit lives in `Unit.*` of the channel and in the name of the config property.
- Use `Duration` and `Instant` for durations and points in time in code. Config properties stay primitive with the unit in their name, for example `"Timeout [s]"`.
- Config properties hold plain SI values that a person can enter without scaling, for example `35.0` for 35 °C and never `350`. Scaling to the internal channel representation happens in the component. Keep the `description` to one sentence.
- Checkstyle is enforced via `cnf/checkstyle.xml` with zero warnings.
- Add new bundles/components only when explicitly required; follow the closest existing bundle structure.
- A new bundle that belongs to an application goes into `-runrequires` of `io.openems.edge.application/EdgeApp.bndrun` or `io.openems.backend.application/BackendApp.bndrun`. Then run the matching resolve task, which updates `-runbundles`, and commit both.
- Build settings live in `gradle.properties` (Java version, bnd version), `cnf/build.bnd` (shared build and test path) and the `bnd.bnd` of each bundle.
- Useful Java entry point bundles: `io.openems.edge.controller.ess.balancing`, `io.openems.edge.evse.chargepoint.keba`, and `io.openems.edge.evse.chargepoint.mennekes`; inspect matching `Config.java`, `*Impl.java`, and `*Test.java` files before copying patterns.

## UI

- For Angular/Ionic work under `ui/`, also follow `ui/AGENTS.md`.

## Tests

Use dedicated skills for detailed test-writing patterns:

- `.github/skills/oe-junit/SKILL.md` for Java Edge/Backend tests.
- `.github/skills/oe-ui-test/SKILL.md` for Angular/Ionic UI tests.

Preserve intentional trailing `//` markers in fluent `ComponentTest` chains.

## Validation

- Java: use the Gradle wrapper and prefer single-bundle tasks, for example `.\gradlew.bat :bundle.name:test` and `.\gradlew.bat :bundle.name:checkstyleMain` on Windows PowerShell.
- Java pre-PR checks: `.\gradlew.bat checkstyleAll`; use `.\gradlew.bat buildEdge` or `.\gradlew.bat buildBackend` when app assembly/resolve behavior is affected. They write `build/openems-edge.jar` and `build/openems-backend.jar`.
- Full pre-PR check: `tools/verify.sh` runs the same steps as the CI workflow `.github/workflows/build.yml` and prints which steps passed, failed or did not run. `tools/verify.sh --help` lists the steps. It takes a long time, so run it in the background.
- Avoid blocking long-running/watch commands unless explicitly requested.

## Git

- Commit messages follow the form `[Edge] Component.Name: short summary`, with `[Edge]`, `[Backend]`, `[UI]` or `[Common]` as the area, for example `[Edge] Bridge MQTT: allow several subscriptions to the same topic filter`.
