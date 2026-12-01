# Light Finder

Open Findings → Light Finder, enable it, and wait for checked chunks to increase. The same module appears in World Tools → Finder and supports a custom keybind.

**Light signals** combines known source blocks with a grid of illuminated cave-air samples from the server’s received block-light data. **Sources only** displays selected luminous blocks. Gold model fills mark known sources; source-unverified samples have their own labels and tracers.

Controls: horizontal range 16–256 blocks, maximum Y −64–320, minimum block light 1–15, marker limit 16–128, underground filter, natural-light reduction, crosshair tracers, gold chunk outlines and 12 source groups. Defaults favor underground player-associated sources; glowstone and shroomlights start off.

The scanner checks already loaded chunks and never requests terrain. It scans from the world floor to Maximum Y, with a timed per-tick budget, bounded chunk caches and sparse light samples. Markers are checked against current block/light data; disabling the module clears its displayed marks. The natural-light reduction checks nearby lava and common natural luminous blocks, so it is a heuristic rather than proof of a base. Server-hidden and unloaded data is unknown.

Original implementation in Tung Tung. No third-party executable or client code was downloaded or copied. Module discovery reference: https://github.com/beirdkhitaek-dot/chukl-Addon-official
