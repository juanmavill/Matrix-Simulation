package com.matrix.engine;

import com.matrix.model.*;

import java.util.List;
import java.util.Random;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicReference;

/**
 * One Agent's dedicated thread.
 *
 * Strategy: BFS directly toward Neo's current position.
 * Each agent operates independently — no coordination between agents.
 *
 * Synchronisation:
 *  - Same CyclicBarrier as Neo — agents and Neo advance in lockstep.
 *  - Board access guarded by GameBoard's internal RW lock.
 */
public class AgentThread extends Thread {

    private final int agentIndex;
    private final GameBoard board;
    private final CyclicBarrier barrier;
    private final AtomicReference<GameState> gameState;
    private final GameEngine engine;
    private final Random rng = new Random();

    public AgentThread(int agentIndex, GameBoard board, CyclicBarrier barrier,
                       AtomicReference<GameState> gameState, GameEngine engine) {
        super("Agent-Thread-" + agentIndex);
        this.agentIndex = agentIndex;
        this.board = board;
        this.barrier = barrier;
        this.gameState = gameState;
        this.engine = engine;
    }

    @Override
    public void run() {
        while (gameState.get() == GameState.RUNNING) {
            try {
                List<Position> agents = board.getAgentPositions();
                if (agentIndex >= agents.size()) break;

                Position agentPos = agents.get(agentIndex);
                Position neoPos = board.getNeoPosition();

                // Check if we've caught Neo
                if (agentPos.equals(neoPos) ||
                    (Math.abs(agentPos.row() - neoPos.row()) + Math.abs(agentPos.col() - neoPos.col())) == 1) {
                    gameState.compareAndSet(GameState.RUNNING, GameState.AGENTS_WIN);
                    engine.publishEvent(GameEvent.EventType.GAME_OVER_AGENTS_WIN,
                            "Agent " + agentIndex + " caught Neo!");
                    barrier.await();
                    break;
                }

                // BFS toward Neo
                List<Position> path = board.bfsPath(agentPos, neoPos, false);
                Position nextStep = null;

                if (path.size() >= 2) {
                    nextStep = path.get(1);
                } else {
                    nextStep = randomNeighbour(agentPos);
                }

                if (nextStep != null) {
                    board.moveAgent(agentIndex, agentPos, nextStep);
                }

                // Wait at the barrier for Neo and all other agents
                barrier.await();

                Thread.sleep(engine.getTickMs());

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (BrokenBarrierException e) {
                break;
            }
        }
    }

    private Position randomNeighbour(Position pos) {
        int[][] dirs = {{-1,0},{1,0},{0,-1},{0,1}};
        java.util.List<Position> candidates = new java.util.ArrayList<>();
        for (int[] d : dirs) {
            int nr = pos.row() + d[0];
            int nc = pos.col() + d[1];
            if (nr >= 0 && nr < board.getRows() && nc >= 0 && nc < board.getCols()) {
                CellType cell = board.getCell(nr, nc);
                if (cell != CellType.WALL && cell != CellType.AGENT) {
                    candidates.add(new Position(nr, nc));
                }
            }
        }
        if (candidates.isEmpty()) return null;
        return candidates.get(rng.nextInt(candidates.size()));
    }
}
