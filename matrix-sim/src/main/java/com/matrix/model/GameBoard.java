package com.matrix.model;

import java.util.*;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Shared memory: the game grid.
 *
 * Concurrency model:
 *  - ReentrantReadWriteLock allows multiple readers (e.g. BFS path computations)
 *    to query the board simultaneously, while writes (moves) are exclusive.
 *  - This is the classic shared-memory pattern: structured access to a
 *    mutable resource through read/write locking.
 */
public class GameBoard {

    private final int rows;
    private final int cols;
    private final int[][] grid;  // stores CellType ordinals
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    private Position neoPosition;
    private final List<Position> agentPositions = new ArrayList<>();
    private final List<Position> phonePositions = new ArrayList<>();

    public GameBoard(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;
        this.grid = new int[rows][cols];
    }

    // ── Write operations (exclusive lock) ──────────────────────────────────

    public void setCell(int row, int col, CellType type) {
        lock.writeLock().lock();
        try {
            grid[row][col] = type.ordinal();
        } finally {
            lock.writeLock().unlock();
        }
    }

    public boolean moveNeo(Position from, Position to) {
        lock.writeLock().lock();
        try {
            if (!isInBounds(to.row(), to.col())) return false;
            int target = grid[to.row()][to.col()];
            if (target == CellType.WALL.ordinal()) return false;
            grid[from.row()][from.col()] = CellType.EMPTY.ordinal();
            grid[to.row()][to.col()] = CellType.NEO.ordinal();
            neoPosition = to;
            return true;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public boolean moveAgent(int agentIndex, Position from, Position to) {
        lock.writeLock().lock();
        try {
            if (!isInBounds(to.row(), to.col())) return false;
            int target = grid[to.row()][to.col()];
            if (target == CellType.WALL.ordinal() || target == CellType.AGENT.ordinal()) return false;
            grid[from.row()][from.col()] = CellType.EMPTY.ordinal();
            grid[to.row()][to.col()] = CellType.AGENT.ordinal();
            agentPositions.set(agentIndex, to);
            return true;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /** Checks that (row, col) falls within the grid boundaries. */
    private boolean isInBounds(int row, int col) {
        return row >= 0 && row < rows && col >= 0 && col < cols;
    }

    // ── Read operations (shared lock) ──────────────────────────────────────

    public CellType getCell(int row, int col) {
        lock.readLock().lock();
        try {
            return CellType.values()[grid[row][col]];
        } finally {
            lock.readLock().unlock();
        }
    }

    public Position getNeoPosition() {
        lock.readLock().lock();
        try {
            return neoPosition;
        } finally {
            lock.readLock().unlock();
        }
    }

    public List<Position> getAgentPositions() {
        lock.readLock().lock();
        try {
            return List.copyOf(agentPositions);
        } finally {
            lock.readLock().unlock();
        }
    }

    public List<Position> getPhonePositions() {
        lock.readLock().lock();
        try {
            return List.copyOf(phonePositions);
        } finally {
            lock.readLock().unlock();
        }
    }

    public boolean isAgentAdjacent(Position pos) {
        lock.readLock().lock();
        try {
            for (Position a : agentPositions) {
                if (Math.abs(a.row() - pos.row()) + Math.abs(a.col() - pos.col()) <= 1) {
                    return true;
                }
            }
            return false;
        } finally {
            lock.readLock().unlock();
        }
    }

    public boolean isPhone(Position pos) {
        lock.readLock().lock();
        try {
            return grid[pos.row()][pos.col()] == CellType.PHONE.ordinal();
        } finally {
            lock.readLock().unlock();
        }
    }

    public boolean isNeoAtPhone() {
        lock.readLock().lock();
        try {
            for (Position p : phonePositions) {
                if (p.equals(neoPosition)) return true;
            }
            return false;
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * Removes the phone at Neo's current position from the board.
     * Called when Neo reaches a phone so it disappears from the grid.
     */
    public void consumePhoneAtNeo() {
        lock.writeLock().lock();
        try {
            phonePositions.removeIf(p -> p.equals(neoPosition));
        } finally {
            lock.writeLock().unlock();
        }
    }

    /** BFS shortest path from src to dst, avoiding walls and agent cells. */
    public List<Position> bfsPath(Position src, Position dst, boolean avoidAgents) {
        lock.readLock().lock();
        try {
            return computeBFS(src, dst, avoidAgents);
        } finally {
            lock.readLock().unlock();
        }
    }

    private List<Position> computeBFS(Position src, Position dst, boolean avoidAgents) {
        int[][] directions = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        Map<Position, Position> parent = new HashMap<>();
        Queue<Position> queue = new LinkedList<>();
        queue.add(src);
        parent.put(src, null);

        while (!queue.isEmpty()) {
            Position cur = queue.poll();
            if (cur.equals(dst)) break;
            for (int[] d : directions) {
                int nr = cur.row() + d[0];
                int nc = cur.col() + d[1];
                if (nr < 0 || nr >= rows || nc < 0 || nc >= cols) continue;
                int cell = grid[nr][nc];
                if (cell == CellType.WALL.ordinal()) continue;
                if (avoidAgents && cell == CellType.AGENT.ordinal()) continue;
                Position next = new Position(nr, nc);
                if (!parent.containsKey(next)) {
                    parent.put(next, cur);
                    queue.add(next);
                }
            }
        }

        if (!parent.containsKey(dst)) return Collections.emptyList();

        LinkedList<Position> path = new LinkedList<>();
        Position cur = dst;
        while (cur != null) {
            path.addFirst(cur);
            cur = parent.get(cur);
        }
        return path;
    }

    /** Returns a deep copy of the raw grid for UI rendering. */
    public int[][] getGridSnapshot() {
        lock.readLock().lock();
        try {
            int[][] snapshot = new int[rows][cols];
            for (int r = 0; r < rows; r++) {
                System.arraycopy(grid[r], 0, snapshot[r], 0, cols);
            }
            return snapshot;
        } finally {
            lock.readLock().unlock();
        }
    }

    // ── Setup helpers (called before threads start) ─────────────────────────

    public void placeNeo(Position pos) {
        neoPosition = pos;
        grid[pos.row()][pos.col()] = CellType.NEO.ordinal();
    }

    public void addAgent(Position pos) {
        agentPositions.add(pos);
        grid[pos.row()][pos.col()] = CellType.AGENT.ordinal();
    }

    public void addPhone(Position pos) {
        phonePositions.add(pos);
        grid[pos.row()][pos.col()] = CellType.PHONE.ordinal();
    }

    public void placeWall(int row, int col) {
        grid[row][col] = CellType.WALL.ordinal();
    }

    public int getRows() { return rows; }
    public int getCols() { return cols; }
}
