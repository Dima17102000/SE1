package map;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.awt.Point;

import messagesbase.messagesfromclient.ETerrain;

public class MapUtils {

    public enum Direction {

        RIGHT(1, 0),
        LEFT(-1, 0),
        DOWN(0, 1),
        UP(0, -1),

        UP_LEFT(-1, -1),
        UP_RIGHT(1, -1),
        DOWN_LEFT(-1, 1),
        DOWN_RIGHT(1, 1);

        private final int dx;
        private final int dy;

        Direction(int dx, int dy) {
            this.dx = dx;
            this.dy = dy;
        }

        public int getDx() {
            return dx;
        }

        public int getDy() {
            return dy;
        }
    }

    public static final List<Direction> DIRECTIONS_4 = List.of(Direction.RIGHT, Direction.LEFT, Direction.DOWN,
            Direction.UP);

    public static final List<Direction> DIRECTIONS_8 = List.of(Direction.values());

    public static boolean isInsideMap(ETerrain[][] map, Point point) {

        return point.y >= 0 && point.y < map.length && point.x >= 0 && point.x < map[point.y].length;
    }

    public static Set<Point> applyOffset(Set<Point> coordinates, Point offset) {
        return coordinates.stream().map(point -> new Point(point.x + offset.x, point.y + offset.y))
                .collect(Collectors.toSet());
    }

    public static void clearMap(ETerrain[][] map) {

        for (ETerrain[] row : map) {
            Arrays.fill(row, null);
        }
    }

    public static boolean isAreaFree(ETerrain[][] map, Set<Point> coordinates) {

        return coordinates.stream().allMatch(point -> isInsideMap(map, point) && map[point.y][point.x] == null);
    }

    public static List<Point> findTerrainPositions(ETerrain[][] map, ETerrain terrain) {

        List<Point> positions = new ArrayList<>();

        for (int y = 0; y < map.length; y++) {

            for (int x = 0; x < map[y].length; x++) {

                if (map[y][x] == terrain) {

                    positions.add(new Point(x, y));
                }
            }
        }
        return positions;
    }

    public static void placePattern(ETerrain[][] map, Set<Point> coordinates, ETerrain terrain) {

        for (Point point : coordinates) {

            map[point.y][point.x] = terrain;
        }
    }

    public static boolean touchesTerrain(ETerrain[][] map, Set<Point> coordinates, ETerrain terrain) {
        for (Point point : coordinates) {

            for (Direction dir : DIRECTIONS_8) {

                Point neighbor = new Point(point.x + dir.getDx(), point.y + dir.getDy());

                if (isInsideMap(map, neighbor) && !coordinates.contains(neighbor)
                        && map[neighbor.y][neighbor.x] == terrain) {

                    return true;
                }
            }
        }
        return false;
    }

    private static Set<Point> findCluster_helper(ETerrain[][] map, Point start, boolean[][] visited,
            Predicate<ETerrain> condition) {

        Set<Point> cluster = new HashSet<>();

        if (!isInsideMap(map, start) || visited[start.y][start.x] || !condition.test(map[start.y][start.x])) {

            return cluster;
        }

        Queue<Point> queue = new ArrayDeque<>();

        queue.add(start);
        visited[start.y][start.x] = true;

        while (!queue.isEmpty()) {

            Point current = queue.poll();

            cluster.add(current);

            for (Direction direction : DIRECTIONS_4) {
                Point neighbor = new Point(current.x + direction.getDx(), current.y + direction.getDy());

                if (isInsideMap(map, neighbor) && !visited[neighbor.y][neighbor.x]
                        && condition.test(map[neighbor.y][neighbor.x])) {

                    visited[neighbor.y][neighbor.x] = true;

                    queue.add(neighbor);
                }
            }
        }
        return cluster;
    }

    public static Set<Set<Point>> findClusters(ETerrain[][] map, Predicate<ETerrain> condition) {

        int rows = map.length;
        int cols = map[0].length;

        boolean[][] visited = new boolean[rows][cols];

        Set<Set<Point>> clusters = new HashSet<>();

        for (int y = 0; y < rows; y++) {

            for (int x = 0; x < cols; x++) {

                if (!visited[y][x] && condition.test(map[y][x])) {

                    clusters.add(findCluster_helper(map, new Point(x, y), visited, condition));
                }
            }
        }
        return clusters;
    }
}