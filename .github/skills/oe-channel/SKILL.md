---
name: oe-channel
description: Use when adding or changing a ChannelId in an OpenEMS Edge or Backend interface or component, including its Doc, Javadoc, getters and derived channels.
---

# OpenEMS Channel Skill

Use this skill when adding a channel to a `ChannelId` enum or changing an existing one.

## ChannelId

- Declare the channel in the `ChannelId` enum of the interface it belongs to, next to related channels.
- Give the enum value a Javadoc block with these bullets in this order. Leave out a bullet that does not apply.
  - `Interface:` the interface the channel belongs to
  - `Type:` Integer, Long, Float, Double, Boolean, String or the enum type
  - `Unit:` the physical unit
  - `Range:` the value range, when it is limited
  - `Implementation Note:` only when the channel has a side effect, for example when it updates another channel
- Set the unit through `Unit.*` in the `Doc`, never through the name. The name carries no unit suffix such as `Wh`, `Deci` or `Millis`.
- Set the access mode and the persistence priority explicitly when they differ from the defaults.

```java
/**
 * Actual Power.
 *
 * <ul>
 * <li>Interface: Ess DC Charger
 * <li>Type: Integer
 * <li>Unit: W
 * <li>Range: positive
 * </ul>
 */
ACTUAL_POWER(new IntegerDoc() //
        .unit(Unit.WATT) //
        .persistencePriority(PersistencePriority.HIGH)), //
```

## Reading and Writing

- Write values with `ChannelUtils.setValue(component, ChannelId, value)` or the matching `ChannelUtils` variant. Do not add new generated `_setFoo(...)` methods. Existing ones stay as they are.
- Add the default getters only when code outside the bundle reads the channel, and then always as a pair:
  - `getFooChannel()` returning the typed channel, for example `IntegerReadChannel`
  - `getFoo()` returning `Value<T>`, with Javadoc that names the unit and links the `ChannelId`

```java
/**
 * Gets the Channel for {@link ChannelId#ACTUAL_POWER}.
 *
 * @return the Channel
 */
public default IntegerReadChannel getActualPowerChannel() {
    return this.channel(ChannelId.ACTUAL_POWER);
}

/**
 * Gets the Actual Power in [W]. See {@link ChannelId#ACTUAL_POWER}.
 *
 * @return the Channel {@link Value}
 */
public default Value<Integer> getActualPower() {
    return this.getActualPowerChannel().value();
}
```

## Derived Channels

When a channel follows from another one, update it in `onChannelSetNextValue` of the source channel and document that in the `Implementation Note:` of the derived channel. `EssDcCharger.ChannelId.ACTUAL_POWER`, which fills `MAX_ACTUAL_POWER`, is the reference example.

## Checks

- `.\gradlew.bat :bundle.name:checkstyleMain` passes without warnings.
- A test reads the new channel through `ComponentTest` or `ControllerTest` (see `.github/skills/oe-junit/SKILL.md`).
