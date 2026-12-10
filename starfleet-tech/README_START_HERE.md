# Starfleet Tech (Stage 6)

## New in stage 6
- NEW world type "Ocean Crash" (World Type button when creating a world): a deep ocean world.
  The crash islet (with two trees) is built at spawn. Ad Astra planets and the Class M planets work as before.
- Fixed: arriving on a planet could put you underground (the landing area was not loaded yet).
  The ship now lands 20 blocks above the ground.
- Mission rewards are halved (rounded up) and the crash crate is much smaller.


## New in stage 5
- Crash site: in a NEW world, your first join builds a sandy islet at spawn with ship wreckage, a salvaged
  Fabricator and a supply chest (boat, iron tools, iron, redstone, glass, food).
- The 8 Class M planets are now alien: custom sky, fog, water and grass colors, their own mobs, and
  dilithium ore underground. They need a NEW world to appear (existing worlds keep their saved planet data).
- Warp arrival: the ship now lands 12 blocks above the ground (or water) at the destination instead of y 200.
- For a full ocean world, install the Abyssia mod and choose its ocean world type when creating the world.


Not compiled or tested by the author. If the GitHub build fails, send the first red error.

## What is new
- PDA (right-click): Missions (27 missions, 5 chapters), Ship checklist, scan Database, Planets, and a
  scripted ship Computer you can type questions to. You get a PDA and Tricorder on first join.
- Tricorder scans now fill the database and unlock Fabricator blueprints.
- Fabricator: right-click cycles unlocked blueprints, sneak + right-click builds. Craft it with
  iron / redstone+glass+redstone / iron (shaped, iron rows top and bottom).
- Power grid: Fusion Reactor (fuel with Dilithium Crystals, 3000 energy each) + Power Conduits.
  Machines that touch the network draw power.
- Sensor Array (100 energy): nearby life signs and dilithium.
- Transporter Pads (300 energy): tricorder sets channel 1-8, empty hand beams to the next pad on the channel.
- 8 new breathable Class M planets: Vulcan, Risa, Bajor, Andoria, Cardassia, Betazed, Ferenginar, Qo'noS.
  They are in the Warp Console destination list.
- New textures, facing consoles, and tooltips on every item.

## Resource pack: starfleet-reskin-pack.zip
Futuristic look for Eureka parts (pilot stations, antigrav cells, thruster cores...).
Put it in the instance's resourcepacks folder and enable it in Options > Resource Packs.

## Updating the repo
Upload this zip's `src` folder (and gradle.properties) next to build.gradle on GitHub, commit, build.
Delete the old starfleet_tech jar before adding starfleet_tech-0.4.0.jar.
New planets only appear in worlds that load the new datapack data; if a planet says unavailable, make a new world.
