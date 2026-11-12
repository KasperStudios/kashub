package kasperstudios.kashub.util;

/**
 * Tracks which snippet was copied so the confirmation only appears on that one button.
 *
 * <p>The docs dialog previously kept a single dialog-wide flag, so clicking one COPY button made
 * every button in the view read "COPIED" even though only one snippet reached the clipboard.
 * Keeping the state in this small pure class makes the behaviour testable without a live GUI.
 */
public final class CopyFlash {

    private String source = "";
    private String label = "";
    private long until = 0L;

    /**
     * Records a copy of {@code code}.
     *
     * @param code     the snippet that reached the clipboard
     * @param toast    confirmation text, e.g. {@code COPIED 3 LINES}
     * @param now      current time in ms
     * @param duration how long the confirmation stays visible, in ms
     */
    public void record(String code, String toast, long now, long duration) {
        this.source = code == null ? "" : code;
        this.label = toast == null ? "" : toast;
        this.until = now + Math.max(0L, duration);
    }

    /**
     * @param code      snippet the button would copy
     * @param idleLabel label shown when this button has nothing to confirm
     * @param now       current time in ms
     * @return the confirmation only for the just-copied snippet, otherwise {@code idleLabel}
     */
    public String labelFor(String code, String idleLabel, long now) {
        return isActive(code, now) ? label : idleLabel;
    }

    /**
     * @param code snippet the button would copy
     * @param now  current time in ms
     * @return true only for the snippet that was just copied, while the confirmation is alive
     */
    public boolean isActive(String code, long now) {
        if (until <= now || label.isEmpty()) return false;
        return source.equals(code == null ? "" : code);
    }

    /** Clears the confirmation; used when the dialog closes. */
    public void clear() {
        source = "";
        label = "";
        until = 0L;
    }
}
