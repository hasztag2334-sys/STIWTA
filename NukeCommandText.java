package com.stiwta.nuke;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/** Builds the text of Kiloton's command: /nuke &lt;kilotons&gt; [x y z] [ground|air|high|&lt;metres&gt;] */
public final class NukeCommandText {
    private static final Pattern BURST = Pattern.compile("ground|air|high|\\d{1,6}(\\.\\d+)?");

    private NukeCommandText() {
    }

    public static boolean isValidBurst(String burst) {
        return burst != null && BURST.matcher(burst).matches();
    }

    /** Without the leading slash. */
    public static String build(double kilotons, int x, int y, int z, String burst) {
        return "nuke " + number(kilotons) + " " + x + " " + y + " " + z + " " + burst;
    }

    static String number(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }
}
