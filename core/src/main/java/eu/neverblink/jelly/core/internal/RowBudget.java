package eu.neverblink.jelly.core.internal;

import eu.neverblink.jelly.core.InternalApi;
import eu.neverblink.jelly.core.RdfProtoDeserializationError;
import eu.neverblink.jelly.core.proto.v1.RdfColumn;
import eu.neverblink.jelly.core.proto.v1.RdfLookupEntryPacked;

/**
 * Limits how many rows a stream in the column layout may have for its size.
 * <p>
 * The budget counts the rows of a stream and the entries it took to encode them: the values of its
 * columns, lookup entries, and one for each batch. Each entry takes at least a byte, so this is
 * stricter than counting bytes. After a number of rows that is always allowed, a stream may have at
 * most a fixed number of rows per entry.
 */
@InternalApi
public final class RowBudget {

    private final long maxPerEntry;
    private final long beforeCheck;
    private final String unit;
    private long rows = 0;
    private long entries = 0;

    /**
     * @param maxPerEntry how many rows the stream may have per entry, or 0 for no limit
     * @param beforeCheck how many rows the stream may have before the limit applies
     * @param unit what the rows are called in the error message, e.g. "rows" or "values"
     */
    public RowBudget(long maxPerEntry, long beforeCheck, String unit) {
        this.maxPerEntry = maxPerEntry;
        this.beforeCheck = beforeCheck;
        this.unit = unit;
    }

    /**
     * Adds the rows of a batch and the entries that encode them.
     *
     * @throws RdfProtoDeserializationError if the stream now has too many rows for its entries
     */
    public void add(long rows, long entries) {
        this.rows += rows;
        this.entries += entries;
        if (maxPerEntry > 0 && this.rows > beforeCheck && this.rows > maxPerEntry * this.entries) {
            throw new RdfProtoDeserializationError(
                "The stream has %d %s encoded with %d entries, more than the %d %s per entry allowed.".formatted(
                    this.rows,
                    unit,
                    this.entries,
                    maxPerEntry,
                    unit
                )
            );
        }
    }

    /** The number of entries in a column, or 0 if there is no column. */
    public static long entries(RdfColumn column) {
        if (column == null) {
            return 0;
        }
        return (
            (long) column.getKinds().size() +
            column.getLayouts().size() +
            column.getNameIds().size() +
            column.getPrefixIds().size() +
            column.getLexValues().size() +
            column.getLiteralKinds().size() +
            column.getLangtags().size() +
            column.getLangtagDirections().size() +
            column.getBnodes().size() +
            column.getTripleTerms().size()
        );
    }

    /** The number of values in packed lookup entries. */
    public static long entries(Iterable<RdfLookupEntryPacked> lookupEntries) {
        long n = 0;
        for (final RdfLookupEntryPacked entry : lookupEntries) {
            n += entry.getValues().size();
        }
        return n;
    }
}
