package map;

import java.util.ArrayDeque;
import java.util.Queue;
import java.awt.Point;

import messagesbase.messagesfromclient.ETerrain;

public class ValidatorConnectivity implements IMapValidator {

    @Override
    public boolean validate(ETerrain[][] map) {
        int height = map.length;
        int width = map[0].length;

        boolean[][] visited = new boolean[height][width];

        Queue<Point> queue = new ArrayDeque<>();

        int walkableCount = 0;
        Point start = null;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                assert map[y][x] != null;
                if (map[y][x] != ETerrain.Water) {
                    walkableCount++;

                    if (start == null) {
                        start = new Point(x, y);
                    }
                }
            }
        }

        assert start != null;

        queue.add(start);
        visited[start.y][start.x] = true;

        int connectedCount = 0;

        int[][] dirs = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };

        while (!queue.isEmpty()) {
            Point current = queue.poll();
            connectedCount++;
            for (int[] direction : dirs) {
                int nx = current.x + direction[0];
                int ny = current.y + direction[1];

                if (nx >= 0 && nx < width && ny >= 0 && ny < height && !visited[ny][nx]
                        && map[ny][nx] != ETerrain.Water) {
                    visited[ny][nx] = true;
                    queue.add(new Point(nx, ny));
                }
            }
        }
        return connectedCount == walkableCount;
    }
}
