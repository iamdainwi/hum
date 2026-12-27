package in.dainwi.hum;

/** What one vertical drag does to a page that slides up. Distances are in pixels, down is positive, speeds are per second. */
final class Pull {
    private final boolean open;
    private final float travel;
    private final float flick;

    Pull(boolean open, float travel, float flick) {
        this.open = open;
        this.travel = travel;
        this.flick = flick;
    }

    /** How far the page is open during the drag, from 0 to 1. */
    float openness(float dy) {
        return Math.max(0, Math.min(1, open ? 1 - dy / travel : -dy / travel));
    }

    /** Where the page settles when the finger lifts: a flick decides, otherwise a quarter of the way is enough. */
    boolean endsOpen(float dy, float velocity) {
        if (Math.abs(velocity) > flick) return velocity < 0;
        return openness(dy) > (open ? 0.75f : 0.25f);
    }
}
