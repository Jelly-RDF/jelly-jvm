package eu.neverblink.jelly.core;

public final class JellyConstants {

    private JellyConstants() {}

    public static final String JELLY_NAME = "Jelly";
    public static final String JELLY_FILE_EXTENSION = "jelly";
    public static final String JELLY_CONTENT_TYPE = "application/x-jelly-rdf";

    public static final int PROTO_VERSION_1_0_X = 1;
    public static final int PROTO_VERSION_1_1_X = 2;
    public static final int PROTO_VERSION_1_2_X = 3;
    public static final int PROTO_VERSION = PROTO_VERSION_1_2_X;

    public static final String PROTO_SEMANTIC_VERSION_1_0_0 = "1.0.0"; // First protocol version
    public static final String PROTO_SEMANTIC_VERSION_1_1_0 = "1.1.0"; // Protocol version with namespace declarations
    public static final String PROTO_SEMANTIC_VERSION_1_1_1 = "1.1.1"; // Protocol version with metadata in RdfStreamFrame
    public static final String PROTO_SEMANTIC_VERSION_1_2_0 = "1.2.0"; // Protocol version with the column layout and RDF 1.2
    public static final String PROTO_SEMANTIC_VERSION = PROTO_SEMANTIC_VERSION_1_2_0;

    /**
     * How many statements a Jelly-RDF 1.2 stream (column layout) may have before
     * {@link #MAX_ROWS_PER_ENTRY} applies.
     */
    public static final long ROWS_BEFORE_RATIO_CHECK = 1 << 20;

    /**
     * How many statements a Jelly-RDF 1.2 stream may have per entry it takes to encode them: a
     * value in a column or a lookup entry, each at least a byte. A layout token can repeat a value
     * over millions of rows, so without this limit, a few bytes could make the reader produce
     * millions of statements. Streams of distinct statements have less than one statement per entry.
     */
    public static final long MAX_ROWS_PER_ENTRY = 10;

    /**
     * How many characters of IRIs a decoder may make on top of what
     * {@link #MAX_IRI_CHARS_PER_ENTRY_CHAR} allows.
     */
    public static final long IRI_CHARS_BEFORE_RATIO_CHECK = 1 << 26;

    /**
     * IRIs of up to this many characters (N) are always allowed. For longer IRIs, the decoder adds
     * up how many characters each one has beyond N. That total may be at most N × the length of
     * the prefixes received and of the names used in those IRIs, plus
     * {@link #IRI_CHARS_BEFORE_RATIO_CHECK}. An IRI is made of a prefix and a name, so without this
     * limit, a long prefix used with many short names could make the reader produce gigabytes of
     * IRIs from a few hundred kilobytes.
     */
    public static final long MAX_IRI_CHARS_PER_ENTRY_CHAR = 1000;

    /**
     * Whether a stream with the given protocol version uses the row layout (Jelly-RDF 1.0.x and
     * 1.1.x), as opposed to the column layout (Jelly-RDF 1.2.x).
     */
    public static boolean isRowLayout(int version) {
        return version < PROTO_VERSION_1_2_X;
    }

    /**
     * Whether a writer asked for this protocol version should write Jelly-RDF 1.0 or 1.1 (row
     * layout). Unlike {@link #isRowLayout}, which is for the version of an existing stream, version
     * 0 here means "not set", and the writer writes the newest version, Jelly-RDF 1.2.
     */
    public static boolean requestsRowLayout(int version) {
        return version == PROTO_VERSION_1_0_X || version == PROTO_VERSION_1_1_X;
    }
}
