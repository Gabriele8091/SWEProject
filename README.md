# Heroquest — 2D Action RPG in Java

A top-down 2D action RPG built from scratch in Java, without an external game engine. The player explores five interconnected levels, collects weapons and consumables, fights enemies driven by simple AI and faces a final boss.

Developed by **Gabriele Lulli** and **Edoardo Miliani** for the Software Engineering course at the Università degli Studi di Firenze (a.y. 2025/2026).

<p align="center">
  <img src="UtilitiesXRelazione/Screenshots/MainMenu.png" width="45%" alt="Main menu"/>
  <img src="UtilitiesXRelazione/Screenshots/lvl1.png" width="45%" alt="First level"/>
</p>
<p align="center">
  <img src="UtilitiesXRelazione/Screenshots/lvl4.png" width="45%" alt="Castle level"/>
  <img src="UtilitiesXRelazione/Screenshots/Boss.png" width="45%" alt="Boss fight"/>
</p>

## Features

- **Five connected maps**: two outdoor areas and three castle levels, designed in [Tiled](https://www.mapeditor.org/) and linked by doors, stairs and trigger zones
- **Three combat styles**: melee (sword with cooldown), ranged (bow with limited arrows) and magic (Fireball and StormStrike, which cost mana)
- **Inventory and consumables**: chests with loot, potions to restore health and mana, weapon switching
- **Enemy AI**: zombies, skeletons and bats that switch between patrol, chase and attack behaviours, plus a final boss
- **Game states**: main menu, pause, settings, game over and victory screens, fullscreen toggle

## Architecture

The project uses a layered architecture that keeps rendering fully decoupled from game logic:

| Layer | Responsibility | Main classes |
|---|---|---|
| Presentation | Rendering, animations, UI, input capture | `GamePanel`, `UIManager`, `AnimationSystem`, `InputHandler` |
| Business logic | Game loop, map management, game systems | `GameLoop`, `World`, `AttackSystem`, `CollisionManager`, `ProjectileSystem` |
| Domain model | Entities, items and map objects | `Entity`, `Object`, `Interactive` |

Design patterns:

- **Observer**: map objects (chests, doors, stairs) notify the world when the player interacts with them
- **Strategy**: enemy AI behaviours (patrol, chase, attack) are interchangeable strategies
- **Factory**: enemies and items are created through factories

<p align="center"><img src="UtilitiesXRelazione/Class%20Diagram/TotalDiag.png" width="60%" alt="Layered architecture overview"/></p>

Class, sequence and use case diagrams are in [UtilitiesXRelazione](UtilitiesXRelazione).

The game loop runs at 60 FPS. Maps are exported from Tiled as JSON (`.tmj`) and parsed with Gson. A detailed breakdown is in [ARCHITECTURE.md](ARCHITECTURE.md).

## Controls

| Key | Action |
|---|---|
| W A S D | Move |
| Shift | Run |
| Left mouse click | Attack |
| → (right arrow) | Switch equipped item |
| E | Interact (chests, doors, stairs) |
| F | Use item |
| I | Show or hide controls |
| Esc | Pause |
| F11 | Toggle fullscreen |

## Getting started

**Requirements:** Java 17 or later (JDK). All dependencies are in `lib/`.

Run every command from the repository root, since the game loads maps and sprites from `tmjs/` and `pngs/`.

**Windows**

```bat
javac -cp "lib/*" -d out src/*.java
java -cp "out;lib/*" Main
```

**macOS / Linux**

```bash
javac -cp "lib/*" -d out src/*.java
java -cp "out:lib/*" Main
```

## Tests

The domain model and business logic are covered by 32 unit tests written with **JUnit 5** and **Mockito** (`test/`): attack, movement, collision, interaction, inventory, entities, enemy factory and world management. Graphics-only modules are deliberately left out of automated testing.

After building the game:

```bat
javac -cp "out;lib/*" -d out-test test/*.java
java -cp "out;out-test;lib/*" org.junit.platform.console.ConsoleLauncher execute --scan-classpath out-test
```

On macOS / Linux, replace `;` with `:` in the classpath. If `lib/` is missing, `setup_tests.ps1` downloads the test libraries.

## Project structure

```
src/                  Game source code
test/                 JUnit 5 + Mockito unit tests
tmjs/                 Levels exported from Tiled (JSON), loaded by the game
tiled/                Tiled source maps and tilesets (.tmx, .tsx) for editing levels
pngs/                 Sprites, tilesets and UI assets
lib/                  Gson, JUnit, Mockito
UtilitiesXRelazione/  UML diagrams (PlantUML sources + PNG), use cases and screenshots
SWE_Project_finalVersion.pdf   Full project report (Italian)
```

## Documentation

The full report (in Italian) covers requirements analysis with use case diagrams and templates, class and sequence diagrams, design pattern choices and the testing strategy: [SWE_Project_finalVersion.pdf](SWE_Project_finalVersion.pdf).

## Authors

- Gabriele Lulli — [LinkedIn](https://www.linkedin.com/in/gabriele-lulli-b3910339b)
- Edoardo Miliani
