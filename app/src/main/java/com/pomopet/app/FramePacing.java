package com.pomopet.app;

final class FramePacing {
    // Delay before the next display pulse. Negative means wait for user input.
    static long delay(long idleMs, boolean interacting, boolean running) {
        if (interacting) return 0;
        if (running) return 66;
        return idleMs < 8000 ? 50 : -1;
    }
}
