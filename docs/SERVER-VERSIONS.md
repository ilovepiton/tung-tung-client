# Server versions and updates

Tung Tung 1.36.7 includes verified ViaFabricPlus 5.1.3 for Minecraft 26.3.

1. Launch Tung Tung Client 26.3 and stay at the title or Multiplayer menu.
2. Open Tung Tung Client → Minecraft Home → Server Version.
3. Choose Auto Detect, 1.21.11, 26.2 or 26.3. Wait for Applied and the actual adapter version.
4. Return to Minecraft and join. Disconnect before changing the version again.

Auto is applied through the ViaFabricPlus public API when Minecraft starts, without relying on its translated saved display name. The chosen Tung Tung setting survives restarts. Saved servers can still have an explicit ViaFabricPlus override under Edit → Set version; Reset uses the global choice.

This selects the server protocol; the installed game and Tung Tung core remain 26.3. It does not port the core to Minecraft 1.21.11. Server rules, authentication and gameplay checks still apply; successful connection to every server is not guaranteed.

The red dot on Update means a newer stable GitHub release is available. The app checks at startup and every 15 minutes without downloading or installing anything. Network failures are silent and preserve the last successful status for that app session. Click Update to install; close Minecraft first.

Official guide: https://github.com/ViaVersion/ViaFabricPlus/blob/ver/26.3/docs/USAGE.md
