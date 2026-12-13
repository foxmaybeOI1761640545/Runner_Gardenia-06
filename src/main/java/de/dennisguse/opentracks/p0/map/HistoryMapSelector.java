package de.dennisguse.opentracks.p0.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;

/** Does not persist a selection. A successful handle is transferred, every other handle closes. */
public final class HistoryMapSelector {
    private HistoryMapSelector() {}
    public interface Source<E,T> {
        T open(E entry) throws Exception;
        boolean covers(T handle) throws Exception;
        void close(T handle);
    }
    public record Match<E,T>(E entry, T handle) {}
    public static <E,T> Match<E,T> select(List<E> entries, E current, Source<E,T> source, BooleanSupplier cancelled) {
        List<E> ordered = new ArrayList<>(entries);
        ordered.sort((a,b) -> Boolean.compare(Objects.equals(b, current), Objects.equals(a, current)));
        for (var entry : ordered) {
            if (cancelled.getAsBoolean()) return null;
            T handle = null;
            try {
                handle = source.open(entry);
                if (source.covers(handle) && !cancelled.getAsBoolean()) {
                    var match = new Match<>(entry, handle); handle = null; return match;
                }
            } catch (Exception unreadable) {
                // A corrupt or deleted map must not suppress another installed map.
            } finally { if (handle != null) source.close(handle); }
        }
        return null;
    }
}
