package com.matrix.engine;

import com.matrix.model.GameBoard;
import com.matrix.model.Position;

import java.util.*;

/**
 * Generates a randomised board with Neo, agents, phones, and walls.
 * Guarantees that at least one phone is reachable from Neo's start position.
 */
public class BoardFactory {

    private final Random rng = new Random();

    public GameBoard createBoard(int rows, int cols, int numAgents, int numPhones, double wallDensity) {
        GameBoard board;
        do {
            board = tryBuild(rows, cols, numAgents, numPhones, wallDensity);
        } while (!isValid(board));
        return board;
    }

    private GameBoard tryBuild(int rows, int cols, int numAgents, int numPhones, double wallDensity) {
        GameBoard board = new GameBoard(rows, cols);
        Set<Position> used = new HashSet<>();

        // Neo spawns in top-left quadrant
        Position neoPos = randomFreePosition(rows / 2, cols / 2, 0, 0, used);
        board.placeNeo(neoPos);
        used.add(neoPos);

        // Phones in bottom-right quadrant
        for (int i = 0; i < numPhones; i++) {
            Position p = randomFreePosition(rows, cols, rows / 2, cols / 2, used);
            board.addPhone(p);
            used.add(p);
        }

        // Agents alternate quadrants
        for (int i = 0; i < numAgents; i++) {
            Position p;
            if (i % 2 == 0) {
                p = randomFreePosition(rows / 2, cols, 0, cols / 2, used);
            } else {
                p = randomFreePosition(rows, cols / 2, rows / 2, 0, used);
            }
            board.addAgent(p);
            used.add(p);
        }

        // Scatter walls
        int wallCount = (int) (rows * cols * wallDensity);
        for (int w = 0; w < wallCount; w++) {
            int r = rng.nextInt(rows);
            int c = rng.nextInt(cols);
            Position wp = new Position(r, c);
            if (!used.contains(wp)) {
                board.placeWall(r, c);
                used.add(wp);
            }
        }

        return board;
    }

    private Position randomFreePosition(int maxRow, int maxCol, int minRow, int minCol, Set<Position> used) {
        Position pos;
        do {
            int r = minRow + rng.nextInt(Math.max(1, maxRow - minRow));
            int c = minCol + rng.nextInt(Math.max(1, maxCol - minCol));
            pos = new Position(r, c);
        } while (used.contains(pos));
        return pos;
    }

    private boolean isValid(GameBoard board) {
        Position neo = board.getNeoPosition();
        for (Position phone : board.getPhonePositions()) {
            if (!board.bfsPath(neo, phone, false).isEmpty()) return true;
        }
        return false;
    }
}
