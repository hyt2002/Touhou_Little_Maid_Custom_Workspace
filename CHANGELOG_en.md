# Changelog

## 2.2.0

### What's Changed

- Add a time-of-day condition to the rotation table using the 24-hour in-game clock. The rotation checks this condition while the maid is working and her interface is closed.
- Add an event table. A daily time or a wireless redstone transition to powered or unpowered can send a maid to a work area.
- Keep the rotation and event tables together on the Smart Compass and choose which one is active. Both tables carry over when applying the compass or reading a maid's configuration.
- Migrate compass and maid configurations to V4. Existing work schedules stay active as rotation tables.

## 2.1.1

### What's Changed

- Support Touhou Little Maid 1.5.4 and continue to support 1.5.3.

## 2.1.0

### What's Changed

- Add Group Work Areas. Areas with the same group name share target searches and count as one entry in the default rotation.
- Let maids follow the route graph to other areas in the group and to task targets outside it. Suspend forced return while they are on the move.
- Use the same navigation for each leg of the route while preserving the original walk target.
- Add optional Create wireless redstone departure conditions that check powered or unpowered signals across dimensions.
- Pick wireless redstone frequencies from the inventory without consuming items.
- Automatically migrate saved compass and maid data, preserving areas, routes, and schedules.

## 2.0.0 beta

### What's Changed

- Add “Read from Maid” to copy a maid's configuration to the Smart Compass.
- Support nodes, connections and route planning across dimensions.
- Preserve the link starting node when switching items, tools or dimensions, or reloading.
- Wait in place for an external transfer when the next node is in another dimension.
- Allow maids to travel between dimensions through portals and other mods.
- Reduce maid portal cooldown from 300 game ticks to the player's 10 game ticks.
- Add a master switch for maid dimension compatibility, enabled by default.
- Support configurable distance multipliers between dimensions.
- Upgrade compass and maid data with stable IDs for areas, waypoints and schedule entries.
- Automatically migrate older data while preserving configuration and progress.
- Fix graph entry selection ignoring areas when the maid is outside the route graph.
- Fix maids bypassing the route graph after schedule changes while their chunks are unloaded.
- Fix area navigation not resuming after relocation with a Smart Slab and re-enabling Home.
- Fix maids still waiting for a node in the previous dimension after a transfer.
