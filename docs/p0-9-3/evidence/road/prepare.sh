set -e
url=https://download.geofabrik.de/asia/china/fujian/fujian-261217.osm.pbf
test -s fj.pbf || curl -fsSL "$url" -o fj.pbf
sha256sum fj.pbf osmo/.openstreetmap/osmosis/plugins/writer.jar
export JAVACMD_OPTIONS="-Xmx1500m -Duser.home=$PWD/osmo"
export OSMOSIS_OPTS="$JAVACMD_OPTIONS"
osm=./osmosis-0.49.2/bin/osmosis
"$osm" --read-pbf file=fj.pbf --bounding-box left=117.355 top=23.79 right=117.51 bottom=23.62 completeWays=yes --write-pbf file=sample.osm.pbf omitmetadata=true
"$osm" --rb file=sample.osm.pbf --mw file=sample.map type=hd threads=2 bbox=23.62,117.355,23.79,117.51 preferred-languages=zh,en way-clipping=true polygon-clipping=true simplification-factor=1.0 simplification-max-zoom=12
PYTHONPATH=pythonlib python3 "${REPO_ROOT:?Set REPO_ROOT}"/tools/routing-lab/build_topology.py sample.osm.pbf sample.map sample.sqlite --pbf-sha256 "$(sha256sum sample.osm.pbf|cut -d' ' -f1)"
cat sample.manifest.json
