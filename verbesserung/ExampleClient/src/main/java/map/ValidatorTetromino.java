package map;

import java.awt.Point;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;
import map.MapUtils.Direction;

import messagesbase.messagesfromclient.ETerrain;

public class ValidatorTetromino implements IMapValidator {

    @Override
    public boolean validate(ETerrain[][] map) {

        Set<Set<Point>> clusters = MapUtils.findClusters(map, terrain -> terrain == ETerrain.Mountain);

        if (clusters.size() != 3) {
            return false;
        }

        Set<TerrainPattern> usedPatterns = new HashSet<>();

        for (Set<Point> cluster : clusters) {

            if (cluster.size() != 4) {
                return false;
            }

            if (MapUtils.touchesTerrain(map, cluster, ETerrain.Mountain)) {
                return false;
            }

            TerrainPattern pattern = identifyPattern(cluster);

            if (pattern == null) {
                return false;
            }

            if (!usedPatterns.add(pattern)) {
                return false;
            }
        }
        return true;
    }

    private TerrainPattern identifyPattern(Set<Point> cluster) {

        for (TerrainPattern pattern : TerrainPattern.ALL_PATTERNS) {

            if (pattern.matches(cluster)) {

                return pattern;

            }
        }
        return null;
    }
}
