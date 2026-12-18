export JAVACMD_OPTIONS="-Xmx1500m -Duser.home=$PWD/osmo"
export OSMOSIS_OPTS="$JAVACMD_OPTIONS"
osm=./osmosis-0.49.2/bin/osmosis
"$osm" --rb file=sample.osm.pbf --mw file=noclip.map type=hd threads=2 bbox=23.62,117.355,23.79,117.51 preferred-languages=zh,en way-clipping=false polygon-clipping=true simplification-factor=1.0 simplification-max-zoom=12
