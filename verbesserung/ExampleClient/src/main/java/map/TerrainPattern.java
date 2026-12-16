package map;

import java.awt.Point;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import util.RandomManager;

/* TODO: review this class */

public class TerrainPattern {

    private static final int ROTATION_COUNT = 4;

    private final Set<Point> pattern;

    public TerrainPattern(Set<Point> coordinates) {

        this.pattern = copy(coordinates);

        normalize(this.pattern);
    }

    private static Set<Point> copy(Set<Point> coordinates) {

        return new HashSet<>(coordinates);
    }

    public Set<Point> view(int rotation) {

        Set<Point> current = copy(pattern);

        for (int i = 0; i < rotation; i++) {

            current = rotate(current);
        }
        return current;
    }

    private Set<Point> rotate(Set<Point> coordinates) {

        Set<Point> rotated = new HashSet<>();

        for (Point point : coordinates) {
            rotated.add(new Point(-point.y, point.x));
        }
        normalize(rotated);

        return rotated;
    }

    public static void normalize(Set<Point> coordinates) {

        int minX = coordinates.stream().mapToInt(p -> p.x).min().orElseThrow();
        int minY = coordinates.stream().mapToInt(p -> p.y).min().orElseThrow();

        List<Point> points = new ArrayList<>(coordinates);

        coordinates.clear();

        for (Point point : points) {

            point.translate(-minX, -minY);
            coordinates.add(point);
        }
    }

    public boolean matches(Set<Point> cluster) {

        Set<Point> normalizedCluster = copy(cluster);

        normalize(normalizedCluster);

        for (int rotation = 0; rotation < ROTATION_COUNT; rotation++) {

            if (normalizedCluster.equals(view(rotation))) {
                return true;
            }
        }

        return false;
    }

    public Set<Point> randomView() {
        return view(RandomManager.getRandom().nextInt(ROTATION_COUNT));
    }

    public static final TerrainPattern I = new TerrainPattern(
            Set.of(new Point(0, 0), new Point(1, 0), new Point(2, 0), new Point(3, 0)));

    public static final TerrainPattern O = new TerrainPattern(
            Set.of(new Point(0, 0), new Point(1, 0), new Point(0, 1), new Point(1, 1)));

    public static final TerrainPattern T = new TerrainPattern(
            Set.of(new Point(0, 0), new Point(1, 0), new Point(2, 0), new Point(1, 1)));

    public static final TerrainPattern L = new TerrainPattern(
            Set.of(new Point(0, 0), new Point(0, 1), new Point(0, 2), new Point(1, 2)));

    public static final TerrainPattern S = new TerrainPattern(
            Set.of(new Point(1, 0), new Point(2, 0), new Point(0, 1), new Point(1, 1)));

    public static final List<TerrainPattern> ALL_PATTERNS = List.of(I, O, T, L, S);
}
