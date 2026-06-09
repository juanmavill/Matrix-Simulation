# Matrix Agent Chase Simulator

A concurrent grid simulation where Agents hunt Neo across a walled maze, racing to catch him before he reaches an escape phone.

---

## What it does

Neo and the Agents each run on their own thread. They share a game board protected by read/write locks, communicate turn-by-turn through a `CyclicBarrier`, and push rendering updates to the UI through a `BlockingQueue`. The Swing interface never touches game state directly — it only reads event snapshots off the queue.

The simulation runs until one of two things happens: Neo steps onto a phone, or an Agent closes in on him.

---

## Concurrency design

This isn't just slapping `synchronized` on everything. Three distinct patterns are at play:

**Shared memory with structured locking** — `GameBoard` uses a `ReentrantReadWriteLock`. Multiple threads can read the grid simultaneously (BFS pathfinding, position queries), but writes (a move) are exclusive. This matters because pathfinding is read-heavy and happens every tick on every thread.

**Turn-based synchronization with `CyclicBarrier`** — Neo and all Agents sync at a barrier after each move. No one advances to the next turn until everyone has moved. The barrier's completion action publishes a board snapshot to the event queue. This gives the simulation a clean, deterministic tick structure despite running on independent threads.

**Message passing via `BlockingQueue`** — The simulation never directly touches the UI. Instead, it puts `GameEvent` snapshots (immutable records) into a `LinkedBlockingQueue`. A `Swing Timer` on the Event Dispatch Thread drains the queue every 30ms and updates the view. This separates the simulation's clock from the rendering clock, and keeps the EDT free of blocking calls.

```
Neo Thread  ──┐
               ├── CyclicBarrier ──► barrier action ──► BlockingQueue ──► Swing Timer ──► UI
Agent 0     ──┤
Agent 1     ──┘
               All share GameBoard (RW locked)
```

---

## How to build

You need JDK 21.

```bash
# Install JDK if needed (Ubuntu/Debian)
sudo apt install openjdk-21-jdk

# Build
./build.sh

# Run
./run.sh
# or directly:
java -jar target/matrix-sim.jar
```

Alternatively, with Maven (3.8+):

```bash
mvn package
java -jar target/matrix-sim.jar
```

---

## Controls

| Control | Effect |
|---|---|
| **START** | Generates a new random board and starts the simulation |
| **STOP** | Interrupts all threads and stops the current run |
| **Agents** spinner | Choose how many agents (1–6) before starting |
| **Speed** slider | Controls tick delay — drag left for faster, right for slower |

---

## Grid legend

| Symbol | Meaning |
|---|---|
| **N** (green) | Neo — finds the shortest path to the nearest phone |
| **A** (red) | Agent — chases Neo using BFS |
| **#** (gold) | Escape phone — Neo's goal |
| Hatched cell | Wall — impassable for both Neo and Agents |

---

## Project structure

```
src/main/java/com/matrix/
├── Main.java
├── model/
│   ├── CellType.java       — enum: EMPTY, WALL, NEO, AGENT, PHONE
│   ├── Position.java       — immutable (row, col) record
│   ├── GameState.java      — RUNNING / NEO_WINS / AGENTS_WIN
│   ├── GameBoard.java      — shared grid with RW lock + BFS
│   └── GameEvent.java      — immutable snapshot for message passing
├── engine/
│   ├── BoardFactory.java   — random board generation with validity check
│   ├── NeoThread.java      — Neo's thread (BFS escape + danger avoidance)
│   ├── AgentThread.java    — one thread per agent (BFS chase)
│   └── GameEngine.java     — wires threads, barrier, and queue together
└── ui/
    ├── MainWindow.java     — JFrame, controls, event queue consumer
    ├── GridPanel.java      — grid renderer (Matrix dark theme)
    ├── MatrixRainPanel.java — background falling characters animation
    └── LogPanel.java       — styled terminal event log
```

---

## Notes

Board generation retries until Neo has at least one reachable phone via BFS. Walls are placed randomly with ~15% density. Neo's quadrant is top-left; phones go bottom-right; Agents spawn in the other two quadrants. If Neo can't find a clear BFS path, he falls back to a random walkable neighbor.

Neo attempts to avoid agents when they're within 3 cells. If all paths are blocked, he stays put for that tick.
