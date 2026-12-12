package de.dennisguse.opentracks.p0.map;

import de.dennisguse.opentracks.p0.app.RouteGeometry;
import org.mapsforge.core.model.Tile;
import org.mapsforge.core.util.MercatorProjection;
import org.mapsforge.map.reader.MapFile;
import java.util.LinkedHashSet;
import java.util.Set;

/** Exact raw-point envelope plus bounded, deduplicated tile probes (before route reduction). */
public final class HistoryMapCoverage {
    public static final byte ZOOM = 14;
    private static final int MAX_TILES = 4096;
    private final Set<Tile> tiles = new LinkedHashSet<>();
    private double minLat = 90, maxLat = -90, minLon = 180, maxLon = -180;
    private boolean uncertain;
    public void add(RouteGeometry.Point p) {
        if (!p.valid()) return;
        minLat = Math.min(minLat, p.latitude()); maxLat = Math.max(maxLat, p.latitude());
        minLon = Math.min(minLon, p.longitude()); maxLon = Math.max(maxLon, p.longitude());
        if (Math.abs(p.latitude()) > 85.05112878) { uncertain = true; return; }
        if (tiles.size() <= MAX_TILES) tiles.add(new Tile(MercatorProjection.longitudeToTileX(p.longitude(), ZOOM),
                MercatorProjection.latitudeToTileY(p.latitude(), ZOOM), ZOOM, 256));
        if (tiles.size() > MAX_TILES) uncertain = true;
    }
    public boolean covers(MapFile map) { return covers(map, () -> false); }
    public boolean covers(MapFile map, java.util.function.BooleanSupplier cancelled) {
        if (uncertain || tiles.isEmpty()) return false;
        var box = map.boundingBox();
        if (box.minLatitude > minLat || box.maxLatitude < maxLat || box.minLongitude > minLon || box.maxLongitude < maxLon) return false;
        for (Tile tile : tiles) {
            if (cancelled.getAsBoolean() || Thread.currentThread().isInterrupted()) return false;
            if (!map.supportsTile(tile)) return false;
            var data = map.readMapData(tile);
            // In 0.25 supportsTile is only an intersection test, and readMapData may
            // return a non-null EMPTY result outside actual extracts / after decode errors.
            // isWater is deprecated in this reader. Require actual vector features.
            if (data == null || (data.ways.isEmpty() && data.pois.isEmpty())) return false;
        }
        return true;
    }
}
