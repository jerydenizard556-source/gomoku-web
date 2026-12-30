package com.flashdengames.adtest;

import java.util.HashSet;
import java.util.Set;

/** Pure, clock-injected policy. Calls are serialized by the host's UI thread. */
public final class PostMatchAdGate {
    public enum Entitlement { UNKNOWN, FREE, PREMIUM }
    public enum Decision { SHOW, NOT_FREE, UNSAFE_TRANSITION, DUPLICATE, RATE_LIMIT, NOT_READY }

    public static final int MATCHES_BETWEEN_ADS = 2;
    public static final long COOLDOWN_MS = 120_000L;
    private final Set<String> consumed = new HashSet<>();
    private int completedExitsSinceAttempt = 0;
    private long lastAttempt = -1;

    /**
     * Only call once the result of the entire non-money match/series is final
     * AND the user explicitly returns to the lobby. A request to replay is not an exit.
     * The real host must derive these flags and entitlement from trusted game/server state.
     */
    public Decision onExit(String completedSeriesId, boolean finalResult,
                           boolean returnedToLobby, boolean spectator,
                           boolean moneyMatch, boolean rematchPending,
                           Entitlement entitlement, boolean canDisplay,
                           long elapsedMs) {
        if (!finalResult || !returnedToLobby || spectator || moneyMatch || rematchPending
                || completedSeriesId == null || completedSeriesId.trim().isEmpty()) {
            return Decision.UNSAFE_TRANSITION;
        }
        if (!consumed.add(completedSeriesId)) return Decision.DUPLICATE;
        if (entitlement != Entitlement.FREE) return Decision.NOT_FREE;
        completedExitsSinceAttempt = Math.min(MATCHES_BETWEEN_ADS, completedExitsSinceAttempt + 1);
        if (completedExitsSinceAttempt < MATCHES_BETWEEN_ADS
                || (lastAttempt >= 0 && (elapsedMs < lastAttempt || elapsedMs - lastAttempt < COOLDOWN_MS))) {
            return Decision.RATE_LIMIT;
        }
        if (!canDisplay) return Decision.NOT_READY;
        lastAttempt = elapsedMs;
        completedExitsSinceAttempt = 0;
        return Decision.SHOW;
    }

    public void resetSession() {
        consumed.clear();
        completedExitsSinceAttempt = 0;
        // Keep the cooldown across account changes in the same process.
    }
}
