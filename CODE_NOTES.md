# ATC Game — Code Cheat Sheet

A short reference for explaining how the program works. Yellow highlights = the
parts to talk about during the demo.

## What it is
A 2D air traffic control game built in Java + Swing.
Click a plane to select it, then click a spot to send it there.
Land planes on the runway. Game ends when **6 planes have crashed**.

## Files
| File | Job |
|---|---|
| `ATCGame.java` | Main panel, game loop, drawing, levels |
| `Plane.java` | Plane data, steering toward a target, fuel gauge |
| `Obstacle.java` | Birds, storm clouds, tornados |
| `Boom.java` | Landing / crash flash effects |

## <mark>Levels</mark>
- `setupLevel()` builds the right map for the chosen level — `ATCGame.java:66`
- Time-based progression — `ATCGame.java:445–449` (goals live in `levelTimeGoals`)

| Level | What's new | Clear by |
|---|---|---|
| 1 | One horizontal runway, no obstacles | <mark>30 sec</mark> survived |
| 2 | Bigger map + diagonal runway + birds / clouds / tornados | <mark>30 sec</mark> more survived |
| 3 | Adds shifting <mark>wind</mark> | <mark>30 sec</mark> more survived |
| 4 | Adds <mark>fuel</mark> — each plane has 25–35 sec of fuel | Until 6 crashes |

## Key Math

### <mark>Distance formula</mark>  d = √(dx² + dy²)
The workhorse — used for every proximity / collision test.
- Click → select plane: `ATCGame.java:177`
- Plane steers toward target: `Plane.java:68`
- Plane-to-plane crash: `ATCGame.java:464`
- Plane-to-obstacle hit: `ATCGame.java:550`
- Distance to angled runway end: `ATCGame.java:369, 372`

### <mark>Unit vector + dot product</mark> — angled runway landing (Levels 2+)
The diagonal runway is a vector from `(angX1, angY1)` to `(angX2, angY2)`.
We divide by its length so it becomes a unit vector (length 1).
- Normalize: `ATCGame.java:82–86`
- Dot product **`vx·dirX + vy·dirY`** = speed *along* the runway
- Perpendicular dot product = sideways drift (must be ~0 to land cleanly)
- Both lines: `ATCGame.java:376–378`

### <mark>Trig (cos / sin)</mark> — random angle → <mark>wind vector</mark>
Pick a random angle in radians, convert to a push vector `(x, y)`.
- Starting wind: `ATCGame.java:109–111`
- New wind target every 4 sec: `ATCGame.java:291–293`

### <mark>Lerp</mark> (linear interpolation) — smooth wind change
`a = a + (b − a) · t`  with `t = 0.02` per frame, so it eases over a few seconds.
- `ATCGame.java:296–297`

### <mark>atan2</mark> — vector back to angle
For the HUD wind arrow, recover the angle from `(windX, windY)` and rotate the
arrow drawing to match.
- `ATCGame.java:727`

### Modular arithmetic — grass checkerboard
`(row/32 + col/32) % 2 == 0` toggles between the two greens.
- `ATCGame.java:585`

## Wind (Levels 3–4) in one paragraph
Two vectors are tracked: `(windX, windY)` is the current wind, and
`(windTargetX, windTargetY)` is where it's heading. Every <mark>4 seconds</mark> a
new target angle is picked with `cos`/`sin`. Every frame the current wind
<mark>lerps</mark> toward the target so the direction changes smoothly, then
`windX, windY` are added to every plane's position. The HUD arrow uses
<mark>`atan2`</mark> to point in the current direction.

## Fuel (Level 4) in one paragraph
Each new plane gets `giveFuel(frames)` with 1500–2100 frames (25–35 sec) of
fuel — `ATCGame.java:262`. `Plane.update()` subtracts one per frame
(`Plane.java:58–60`). A bar above the plane shows `fuelLeft / fuelMax`:
green, then yellow under 50%, then blinking red under 25%. When it hits 0,
`outOfFuel()` is true and the plane crashes — `ATCGame.java:395`.

## Adding another level
1. Add its time goal to `levelTimeGoals` (0 = no goal, play until 6 crashes).
2. Use `level >= N` checks so later levels keep earlier features.
3. Add its instruction text and "click to start level N" text in `paintComponent`.

## Game over
- Plane-plane collision → **+2** crashes (both planes die)
- Plane hits an obstacle → **+1** crash
- Plane runs out of fuel (Level 4) → **+1** crash
- At **6** total crashes → `gameOver = true`
- Flying off the edge of the screen is *not* a crash — you just lose 30 points.
