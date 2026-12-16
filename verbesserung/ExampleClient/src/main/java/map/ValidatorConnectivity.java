package map;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.Set;

import map.MapUtils.Direction;

import java.awt.Point;

import messagesbase.messagesfromclient.ETerrain;

public class ValidatorConnectivity implements IMapValidator {

    // @Override
    // public boolean validate(ETerrain[][] map) {
    // int height = map.length;
    // int width = map[0].length;

    // boolean[][] visited = new boolean[height][width];

    // Queue<Point> queue = new ArrayDeque<>();

    // int walkableCount = 0;
    // Point start = null;

    // for (int y = 0; y < height; y++) {
    // for (int x = 0; x < width; x++) {
    // assert map[y][x] != null;
    // if (map[y][x] != ETerrain.Water) {
    // walkableCount++;

    // if (start == null) {
    // start = new Point(x, y);
    // }
    // }
    // }
    // }

    // assert start != null;

    // queue.add(start);
    // visited[start.y][start.x] = true;

    // int connectedCount = 0;

    // while (!queue.isEmpty()) {
    // Point current = queue.poll();
    // connectedCount++;
    // for (Direction direction : Direction.values()) {

    // Point neighbor = new Point(current.x + direction.getDx(), current.y +
    // direction.getDy());

    // if (MapUtils.isInsideMap(map, neighbor) && !visited[neighbor.y][neighbor.x]
    // && map[neighbor.y][neighbor.x] != ETerrain.Water) {

    // visited[neighbor.y][neighbor.x] = true;
    // queue.add(neighbor);
    // }
    // }
    // }
    // return connectedCount == walkableCount;
    // }

    @Override
    public boolean validate(ETerrain[][] map) {

        Set<Set<Point>> clusters = MapUtils.findClusters(
                map,
                terrain -> terrain != null
                        && terrain != ETerrain.Water);

        return clusters.size() == 1;
    }
}
