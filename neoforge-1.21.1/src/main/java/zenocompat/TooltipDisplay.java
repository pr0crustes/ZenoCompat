package zenocompat;

/** Stand-in for 26.1's {@code TooltipDisplay}: 1.21.1 has no per-component tooltip hiding. */
public final class TooltipDisplay {
    public static final TooltipDisplay DEFAULT = new TooltipDisplay();

    private TooltipDisplay() {}
}
