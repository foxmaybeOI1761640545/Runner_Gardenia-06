# P0.9.2 root cause audit

Baseline: PR10 merged 2026-12-13 into feature/p0-8-0-gpx-route-follow,
integration bb26095ebf081af8dab3c6ef9994e1d2c6b4048b. PR9 also merged; PR7 open.
No historical branch, Tag, Release or asset may be changed.

## Confirmed from source, before algorithm changes

* RoadGraph.plan uses a single nearest segment. A disconnected nearer road can
  hide a legal second candidate. Fix: bounded K candidates, joint consistent
  selection across ordered stops, keeping the 150 m limit and legal direction.
* Geometry node keys round to microdegrees and include encoded layer and
  structure. Same-layer bridge terminals can connect; different-layer bridge
  approaches cannot, even at a real shared OSM node. Removing layer would also
  create false crossings. Mapsforge 0.25.0 Way exposes geometry/tags/layer+5,
  not OSM node or way IDs. Fix: ID-aware optional sidecar, conservative fallback.
  Unknown geometry coincidence is not proof of an original shared OSM node.
* MapsforgeRoadReader uses readPoiData for both viewport and full map search.
  Named ways/roads are excluded. PlannerViewModel caches an in-memory index by
  map UUID/length/mtime. Process death discards it. Fix: readNamedItems, Unicode
  normalization, stable ordering, SHA/version-bound transactional SQLite index.
* RoutePlannerActivity loads the renderer's global initial viewport when no
  stops/view state exist. No planner location provider exists. Fix: independent
  cancellable foreground LocationManager request, recent-fix classification,
  street zoom, separate recenter and use-as-start actions, SavedStateHandle.

## Mapsforge 0.25.0 actual source audit

Maven source artifacts mapsforge-map-reader and mapsforge-map 0.25.0 inspected.
MapFile.java lines 176–177: public static wayFilterEnabled=true,
wayFilterDistance=20. processWays uses boundingBox.extendMeters: units metres.
processBlock sets filterRequired=queryZoomLevel>subFile.baseZoomLevel.
processWays skips whole decoded geometry blocks that do not intersect the
extended query box; this is not a routing snap radius. The settings are global
within a process, including renderers. Lab must use a separate Android process,
serial exclusive execution and finally restore both values. A configuration
with no filter predicate activation is not an effective A/B comparison.

## Five separate distances

Production boundary buffer 750 m (build_map.py metric polygon union), road
query padding baseline 1500 m, Mapsforge filtering 20 m, snapping 150 m maximum,
and reported horizontal GNSS uncertainty are distinct. No snap relaxation.
Reader bounds are a rectangle; membership does not prove polygon coverage.
Empty road data cannot distinguish a map polygon hole from absent OSM roads.

## Production data hypotheses

build_map.py retains complete ways via osmium smart extract but subsequently
uses way-clipping=true, polygon-clipping=true, simplification-factor=1.0,
simplification-max-zoom=12. Clipping at writer/tile/coverage boundaries and
missing access tags are plausible causes. They are not proven for the supplied
screenshots. Full provenance: original PBF SHA
c2f4fb0e0239219c4b9f02a90355f65c0d2986d7c3c948324acc72000a6f8be3.
Do not download today's PBF as a same-input substitute. Production experiments
must fail closed without those exact bytes. Existing map SHA
5412067262dace98d9f95b02621446516e7d98e1debbb6a314d575cae022ee1e,
105834033 bytes, is the required real-map fixture.

## Unresolved / excluded

Screenshots show successes and DISCONNECTED near Jieyang, but lack all exact
input stops and map identity. Video shows indexing then empty search, not a
crash. No exact replay or real GNSS acceptance is inferred from images.
A* already enforces pedestrian direction and weighted legal geometry; no
evidence warrants replacing it. Screen line crossings alone are not junctions.
No evidence establishes that increasing snapping distance is correct.
Sidecar for the existing map cannot be truthfully reconstructed without the
fixed original PBF. This remains an external-data gate, not a claimed fix.

## Additional confirmed localization loss

MapDataStore.extractLocalized returns only the selected language from the encoded
name. A default-language reader alone cannot index both stored zh/en variants.
Persistent index v3 reads default, en and zh per checkpoint transaction; absent
source aliases remain unavailable. This does not invent translated names.
