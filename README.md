# App Smash 3D: Focus Bachao!

A native Android 3D physics target-smashing game built with **Kotlin, Jetpack Compose, OpenGL ES 2.0, custom 3D rigid-body physics, and procedural PCM audio**.

## Features
- **Glossy 3D Beveled Squircle App Tiles** — Procedural CNC-beveled squircle meshes rendered with crisp 512×512 offscreen Canvas textures, embossed white emblems, dual clearcoat specular lobes, Schlick Fresnel rim lighting, and analytical RoomEnvironment studio softbox reflections.
- **Custom 3D Rigid-Body Physics** — Sequential-impulse solver with OBB-OBB SAT collisions, Sphere-OBB collisions, stage disk contacts, Coulomb friction, toppling angular momentum, rotating barriers, rotating Boss stage, and slow-motion hit-stop.
- **6 Handcrafted Levels**
  1. **Reel Detox** — Knock off all Social tiles (4 shots)
  2. **Night Binge Breaker** — Topple the OTT tower in 3 shots
  3. **AI Ko Bachao!** — Smash Social tiles while keeping AI tiles standing
  4. **Gaana Band Karo** — Clear Music + OTT pillars around rotating barriers
  5. **Algorithm Pyramid** — Hit glowing `×2` targets and clear the full pyramid
  6. **Final Exam Boss** — Rotating multi-tier stage with Safe AI tiles and Explosive Bonus Orb
- **Safe Parody Mode** — Switch seamlessly between real app labels and playful parody badges in Settings.
- **Zero External Media** — 100% procedurally generated textures and Web-Audio-style PCM sound effects (velocity-scaled glass clacks, combo chimes, buzzes, launch whoosh, explosion boom, and fanfares).
- **Progress Persistence** — Unlocks, 1–3 star ratings, high score, mute state, and Safe Parody Mode persist locally.

## Controls
- **Drag back & release** anywhere on the play stage to aim your gleaming **Focus Orb** along the glowing 3D trajectory preview arc.
- Tap the **Camera** icon to cycle between Classic, Dynamic, and High angles.
- Tap the **Bonus Orb** chip on Level 6 to arm the explosive Focus Bomb.

## Architecture
- `game/Models.kt` — Game domain models, UI state, and role definitions
- `game/AppsData.kt` — 12 apps across Social, AI, Music, and OTT categories with Hinglish callouts
- `game/Levels.kt` — 6 handcrafted 3D tower layouts
- `game/PreferencesRepository.kt` — Local persistence for progress, stars, high score, mute, and parody toggle
- `game/math/Math3D.kt` — 3D vector, quaternion, and matrix utilities
- `game/physics/PhysicsWorld.kt` — Custom 3D rigid-body physics engine
- `game/audio/ProceduralAudioEngine.kt` — Procedural PCM audio synthesizer
- `game/render/TileTextureFactory.kt` — 512×512 offscreen Canvas app-icon generator
- `game/render/MeshBuilders.kt` — Procedural beveled squircle tile, sphere, and pedestal meshes
- `game/render/Shaders.kt` — GLSL ES 2.0 clearcoat/RoomEnvironment, cyclorama, stage, shadow, and glow shaders
- `game/render/GameGLRenderer.kt` — 60fps OpenGL ES 2.0 renderer & 3D→2D HUD projection
- `game/ui/` — Frosted-glass Compose HUD, Start showcase overlay, 3D-projected popups, and modals
