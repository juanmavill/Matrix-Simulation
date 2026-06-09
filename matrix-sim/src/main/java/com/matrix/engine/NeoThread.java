package com.matrix.engine;

import com.matrix.model.*;

import java.util.List;
import java.util.Random;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Neo's dedicated thread.
 *
 * Strategy: BFS toward the nearest phone, but if an agent is
 * too close he picks a secondary path to avoid them.
 *
 * Synchronisation:
 *  - CyclicBarrier keeps Neo and all agent threads in lockstep (turn-based).
 *  - Reads/writes to GameBoard are protected by its internal RW lock.
 */
public class NeoThread extends Thread {

    private static final int DANGER_RADIUS = 3;

    private final GameBoard board;
    private final CyclicBarrier barrier;
    private final AtomicReference<GameState> gameState;
    private final GameEngine engine;
    private final Random rng = new Random();

    public NeoThread(GameBoard board, CyclicBarrier barrier,
                     AtomicReference<GameState> gameState, GameEngine engine) {
        super("Neo-Thread");
        this.board = board;
        this.barrier = barrier;
        this.gameState = gameState;
        this.engine = engine;
    }

    @Override
    public void run() {
        while (gameState.get() == GameState.RUNNING) {
            try {
                Position neoPos = board.getNeoPosition();

                // Check win condition first
                if (board.isNeoAtPhone()) {
                    board.consumePhoneAtNeo();
                    gameState.compareAndSet(GameState.RUNNING, GameState.NEO_WINS);
                    engine.publishEvent(GameEvent.EventType.GAME_OVER_NEO_WINS, "Neo escaped through the phone!");
                    barrier.await();
                    break;
                }

                // Check capture condition
                if (board.isAgentAdjacent(neoPos)) {
                    gameState.compareAndSet(GameState.RUNNING, GameState.AGENTS_WIN);
                    engine.publishEvent(GameEvent.EventType.GAME_OVER_AGENTS_WIN, "Neo has been caught by an Agent!");
                    barrier.await();
                    break;
                }

                Position target = chooseBestPhone(neoPos);
                Position nextStep = null;

                if (target != null) {
                    // BFS avoiding agents if danger is close
                    boolean dangerClose = isDangerClose(neoPos);
                    List<Position> path = board.bfsPath(neoPos, target, dangerClose);

                    if (path.size() >= 2) {
                        nextStep = path.get(1);
                    }
                }

                // Fallback: random walkable neighbour
                if (nextStep == null) {
                    nextStep = randomNeighbour(neoPos);
                }

                if (nextStep != null) {
                    board.moveNeo(neoPos, nextStep);
                }

                engine.publishBoardUpdate("Neo moves to " + board.getNeoPosition());

                // Wait for all agents to also finish their move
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

    private boolean isDangerClose(Position neoPos) {
        for (Position agent : board.getAgentPositions()) {
            if (neoPos.distanceTo(agent) <= DANGER_RADIUS) return true;
        }
        return false;
    }

    private Position chooseBestPhone(Position neoPos) {
        Position best = null;
        int bestLen = Integer.MAX_VALUE;
        for (Position phone : board.getPhonePositions()) {
            List<Position> path = board.bfsPath(neoPos, phone, false);
            if (!path.isEmpty() && path.size() < bestLen) {
                bestLen = path.size();
                best = phone;
            }
        }
        return best;
    }

    private Position randomNeighbour(Position pos) {
        int[][] dirs = {{-1,0},{1,0},{0,-1},{0,1}};
        List<Position> candidates = new java.util.ArrayList<>();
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
