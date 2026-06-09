package com.matrix.model;

/**
 * Immutable snapshot sent through the BlockingQueue to the UI thread.
 * Using message-passing to decouple the simulation engine from the view.
 */
public record GameEvent(
        EventType type,
        int[][] grid,           // snapshot of the board
        Position neoPos,
        java.util.List<Position> agentPositions,
        String message
) {
    public enum EventType {
        BOARD_UPDATE,
        GAME_OVER_NEO_WINS,
        GAME_OVER_AGENTS_WIN,
        LOG
    }
}
