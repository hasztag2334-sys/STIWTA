# STIWTA

A flyable MiG-21bis for **Minecraft 1.21.1 (NeoForge)**, with a droppable RN-24 bomb that sets off a 15 kt nuclear
explosion where it lands.

## Build the jar on GitHub

1. Create a new repository.
2. Upload **everything inside this folder**, including the `.github` folder and
   `gradle/wrapper/gradle-wrapper.jar`. With git:

   ```sh
   git init -b main
   git add .
   git commit -m "STIWTA"
   git remote add origin https://github.com/YOUR_NAME/stiwta.git
   git push -u origin main
   ```

3. Open the **Actions** tab, wait for **Build** to finish, and download the `stiwta` artifact. The jar is
   inside.

To build on your own machine instead (Java 21): `./gradlew build`, then look in `build/libs/`.

## Install

Put these in `mods/`:

- the STIWTA jar (needs NeoForge 21.1.150 or newer)
- [GeckoLib](https://modrinth.com/mod/geckolib) 4.9 or newer, for NeoForge 1.21.1

Do **not** also install the separate atombomb mod: its code is inside STIWTA, and two copies crash the game at startup.

On a server, players need STIWTA and GeckoLib too.

## Fly

1. Take the plane and bomb from the **STIWTA** creative tab (`/give @s stiwta:mig21`, `/give @s stiwta:rn24`).
2. Right-click the top of a block with the MiG-21 to place it. The nose points where you look. The plane is
   about 15 m long, so pick a flat strip, roughly 60 blocks or more.
3. To arm it, right-click the parked plane while holding the bomb. One bomb per load.
4. Right-click to board. Shift gets out (in mid-air you get Slow Falling).

| Action | Default key |
|---|---|
| Throttle up / down (down at zero = brakes) | W / S |
| Nose up / nose down | Up arrow / Down arrow |
| Roll left / right | Left / Right arrow |
| Rudder and nose-wheel steering | A / D |
| Afterburner (toggle) | R |
| Landing gear | G |
| Air brakes | V |
| Drop bomb | B |

All keys can be changed under Options, Controls, "STIWTA flight".

**Turning:** pitch, roll and rudder work around the plane's own axes. Roll into a bank, then pull with the Up
arrow to turn. Banked 90 degrees the pull is all turn, at 45 degrees you turn and climb, upside down you go down.

**Handling:** the plane has momentum. Hard turns and climbs cost speed, dives give it back. The controls are
weak when slow, and at high speed a G limit makes turns wide, so slow down to turn tighter.

**Stall:** white trails from the wingtips and STALL on the HUD mean you are near it (below about 90 km/h, or
pulling far too hard). In a stall the nose drops: let go, add power, let it dive, then pull out gently.

**Take off:** full throttle, and above about 85 km/h hold the Up arrow. Then retract the gear (G).

**Land:** gear down, throttle at 0 to 15% (V for air brakes if still fast), then tap the Down arrow once or twice
for a shallow descent and leave the stick alone, wings level. Once down, hold S to stop. Start early: from 40
blocks up, the approach is 400 to 900 blocks long.

**You will crash** if you land with the gear up, come down too steeply or too banked, or hit something fast.

**Bombing:** the bomb keeps your speed, so it stays nearly under you as it falls. To get away from the
explosion, drop from at least 400 blocks above the ground at full afterburner and keep flying straight. You will
still be set on fire for a few seconds. Lower drops will probably kill you.

## Settings

`config/stiwta-server.toml` (a copy in a world's `serverconfig/` folder overrides it for that world):

| Setting | Default | Meaning |
|---|---|---|
| `dropPermissionLevel` | 2 | Who may drop: 0 everyone, 2 operators |
| `allowedPlayers` | empty | Names that may drop without that level |
| `bombDrag` | 0.01 | Higher leaves the bomb further behind the plane |
| `topSpeed`, `afterburnerTopSpeed`, `stallingSpeed` | 5.0, 8.0, 1.0 | Blocks per tick (1.0 = 72 km/h) |
| `crashes`, `crashExplosionPower`, `crashBreaksBlocks` | true, 3, false | Crash behaviour |
| `ejectionSlowFalling` | true | Slow Falling when leaving in mid-air |

These three speed settings have new names, so an old config file gets the new defaults by itself. The old
`maxSpeed`, `afterburnerSpeed` and `stallSpeed` entries are no longer used. The pitch keys have new internal
names too, so both reset to the new defaults; rebind them if you had changed them.

The owner of a single-player or LAN world can always drop bombs. In single-player, cheats do **not** need to
be on: the command is run with server permissions.

`config/stiwta-client.toml` has the camera distance, the automatic third-person view, camera roll and HUD.

## The explosion

When the bomb hits a block or water, the 15 kt explosion starts there (code in `pl/atombomb`, taken from your
atombomb mod). Scale is 1 block = 1 m: crater 47, everything vaporised to 261, buildings to 540, glass to 1113,
fire to 1500, blast wave to 2000. Blocks further away are destroyed as players get near them.
`/atombomb status` shows progress. Settings are in `config/atombomb-common.toml` (block damage, entity damage,
fires, felled trees, time per tick) and `config/atombomb-client.toml` (effect quality, camera shake, flash).

**The blast reaches you too.** Dropping at low level kills the pilot and destroys the plane. Test in creative,
or set `damageEntities` to false.

## Testing

The flight physics is plain Java and was tested outside the game, including banked pulls, loops, stalls,
take-off and landing. The new camera, rider pose, wingtip trails and networking have not been run in game.
The explosion code and its effects were not run here.

## Known limits

- No engine sounds and no crafting recipes.
- At 8 blocks per tick (160 blocks a second) you can outrun chunk loading, especially in new terrain.
  Lower `afterburnerTopSpeed` or pre-generate the world if you do.
- If a server kicks the pilot for flying, set `allow-flight=true` in `server.properties`.

## Files

`models/` holds the Blockbench sources: your MiG-21bis, the RN-24 and its pylon.
