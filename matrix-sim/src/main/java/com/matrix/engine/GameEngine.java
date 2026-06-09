package com.matrix.engine;

import com.matrix.model.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Orchestrates the simulation.
 *
 * Concurrency architecture:
 *
 *  ┌──────────────┐    CyclicBarrier    ┌────────────────────┐
 *  │  Neo Thread  │◄───────────────────►│  Agent Thread × N  │
 *  └──────┬───────┘                     └─────────┬──────────┘
 *         │ writes                                │ writes
 *         └──────────────┬────────────────────────┘
 *                        ▼
 *                 ┌────────────┐
 *                 │  GameBoard │  ← shared memory (RW locked)
 *                 └─────┬──────┘
 *                       │ read snapshots
 *                       ▼
 *              ┌──────────────────┐
 *              │  BlockingQueue   │  ← message passing to UI
 *              └────────┬─────────┘
 *                       │
 *                       ▼
 *                  ┌─────────┐
 *                  │  Swing  │  (EDT consumer)
 *                  └─────────┘
 */
public class GameEngine {

    private final GameBoard board;
    private final BlockingQueue<GameEvent> eventQueue;
    private final AtomicReference<GameState> gameState = new AtomicReference<>(GameState.RUNNING);
    private final List<Thread> threads = new ArrayList<>();
    private volatile int tickMs = 400;

    public GameEngine(GameBoard board, BlockingQueue<GameEvent> eventQueue) {
        this.board = board;
        this.eventQueue = eventQueue;
    }

    public void start(int numAgents) {
        // +1 in barrier for the barrierAction (snapshot + event publish)
        CyclicBarrier barrier = new CyclicBarrier(numAgents + 1, this::onTurnEnd);

        NeoThread neo = new NeoThread(board, barrier, gameState, this);
        threads.add(neo);

        for (int i = 0; i < numAgents; i++) {
            AgentThread agent = new AgentThread(i, board, barrier, gameState, this);
            threads.add(agent);
        }

        threads.forEach(Thread::start);
    }

    /** Called automatically by CyclicBarrier after every round completes. */
    private void onTurnEnd() {
        if (gameState.get() == GameState.RUNNING) {
            publishBoardUpdate("Turn complete");
        }
    }

    public void stop() {
        gameState.set(GameState.AGENTS_WIN); // force-stop state
        threads.forEach(Thread::interrupt);
    }

    public void publishBoardUpdate(String msg) {
        try {
            GameEvent event = new GameEvent(
                    GameEvent.EventType.BOARD_UPDATE,
                    board.getGridSnapshot(),
                    board.getNeoPosition(),
                    board.getAgentPositions(),
                    msg
            );
            eventQueue.put(event);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public void publishEvent(GameEvent.EventType type, String msg) {
        try {
            GameEvent event = new GameEvent(
                    type,
                    board.getGridSnapshot(),
                    board.getNeoPosition(),
                    board.getAgentPositions(),
                    msg
            );
            eventQueue.put(event);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public int getTickMs() { return tickMs; }
    public void setTickMs(int tickMs) { this.tickMs = tickMs; }
    public GameState getState() { return gameState.get(); }
    public GameBoard getBoard() { return board; }
}
