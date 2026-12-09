package eu.neverblink.jelly.core.sparql;

import eu.neverblink.jelly.core.internal.ColumnLayout;

/**
 * Constants for the Jelly-SPARQL extension.
 */
public final class JellySparqlConstants {

    private JellySparqlConstants() {}

    public static final String JELLY_SPARQL_NAME = "Jelly-SPARQL";
    public static final String JELLY_SPARQL_FILE_EXTENSION = "jellys";
    public static final String JELLY_SPARQL_CONTENT_TYPE = "application/x-jelly-sparql";

    /**
     * How many values (cells) a writer puts in one frame by default.
     * <p>
     * Frames are sized in values rather than rows because the cost of a row depends on how many
     * variables the result set has: 4096 values is 4096 rows of a single-variable result set, but
     * only 204 rows of a 20-variable one. Writers turn this into a row limit once, when the number
     * of variables becomes known.
     */
    public static final int DEFAULT_MAX_VALUES_PER_FRAME = 4096;

    /**
     * Largest row count a frame may physically declare, whatever a reader is configured to accept.
     */
    public static final int MAX_ROWS_PER_FRAME = ColumnLayout.MAX_ROWS;

    /**
     * How many rows a writer puts in one frame by default, and how many a reader accepts in one
     * frame unless told otherwise.
     * <p>
     * Readers that legitimately need bigger frames can
     * raise the limit, up to {@link #MAX_ROWS_PER_FRAME}.
     */
    public static final int DEFAULT_MAX_ROWS_PER_FRAME = 1 << 20;

    /**
     * How many values (rows × variables) a reader accepts in one frame unless told otherwise.
     * <p>
     * A reader makes room for every value of a frame before it decodes the frame.
     * Without this limit, a frame of a few kilobytes declaring a
     * thousand variables and a million rows would make it allocate gigabytes.
     */
    public static final int DEFAULT_MAX_VALUES_PER_FRAME_READ = 1 << 24;

    /**
     * How many values (rows × variables, or rows if there are no variables) a stream may have
     * before the limit of values per entry applies.
     */
    public static final long VALUES_BEFORE_RATIO_CHECK = 1 << 20;

    /**
     * How many values a reader accepts per entry it takes to encode them (a value in a column or a
     * lookup entry, each at least a byte), unless told otherwise.
     * <p>
     * A frame can repeat one value in all of its rows, so without this limit, a few hundred bytes
     * of frames could make the reader produce millions of rows. Results that repeat the same values
     * a lot, e.g., sorted by a variable with few values, can have more values per entry. To read
     * such results from a source you trust, raise the limit, or set it to 0 to turn it off.
     */
    public static final int DEFAULT_MAX_VALUES_PER_ENTRY = 10;

    public static final int PROTO_VERSION_1_0_X = 1;
    public static final int PROTO_VERSION = PROTO_VERSION_1_0_X;

    public static final String PROTO_SEMANTIC_VERSION_1_0_0 = "1.0.0"; // First protocol version
    public static final String PROTO_SEMANTIC_VERSION = PROTO_SEMANTIC_VERSION_1_0_0;
}
