package com.pomopet.app;

/** Monotonic elapsed-time arithmetic; screen-on intervals never enter the counter. */
final class DeepClock {
    static long remaining(long saved, long anchor, long now) {
        return Math.max(0, saved - (anchor >= 0 ? Math.max(0, now-anchor) : 0));
    }
    static int seconds(long ms) { return (int)((Math.max(0, ms)+999)/1000); }
}
