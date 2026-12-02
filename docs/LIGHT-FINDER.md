# Cave Highlighter (formerly Light Finder)

Open **World Tools → CAVES**, or the first **Cave Highlighter** card. Turn it on and wait for the checked-chunk counter to advance.

This feature highlights actual underground cave/tunnel spaces through terrain, including completely dark caves. It no longer searches for lanterns, torches or other light sources and has no brightness threshold.

- **Range**: horizontal distance, 16–256 blocks. Only loaded chunks are scanned.
- **Minimum / Maximum Y**: vertical scan bounds. The default covers the underground world height, not only below sea level.
- **Opacity**: 3–40%, default 12%.
- **Include water and lava caves**: includes received flooded cavity spaces.
- **Outline cave volumes**: optional wire outlines, off by default for a cleaner view.
- **Tracers**: optional lines to the nearest eight cave shapes, off by default.
- **Keybind**: set a key using the gear or KEYBIND button.

Cavity runs are merged without filling solid blocks, so highlights follow cave geometry instead of full-height chunk columns. One connected cavern can use several highlight shapes. Up to 2,048 nearby merged shapes are drawn to bound rendering work; the page reports when this limit is reached.

The scan checks actual received air/water/lava below the received surface. It cannot reveal cave data hidden or replaced by a server, or scan chunks outside the client's loaded area. This differs from **Auto Cave Detector**, which marks chunks with no detected caves.

Existing Light Finder switches/keybinds retain their module ID. Upgrading replaces old light-source mode and migrates its settings to cave highlighting.
