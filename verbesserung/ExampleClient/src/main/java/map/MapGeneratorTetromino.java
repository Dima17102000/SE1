package map;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import map.MapUtils.Direction;
import messagesbase.messagesfromclient.ETerrain;
import messagesbase.messagesfromclient.PlayerHalfMap;
import messagesbase.messagesfromclient.PlayerHalfMapNode;
import util.RandomManager;

public class MapGeneratorTetromino implements IMapGenerator {

    private static final int MAX_ATTEMPTS = 1000;
    private static final int TETROMINO_COUNT = 3;
    private static final double WATER_PERCENTAGE = 0.14;

    private final boolean useHeuristic;

    private final int height;
    private final int width;

    private final List<IMapValidator> validators;

    public MapGeneratorTetromino() {
        this(true);
    }

    public MapGeneratorTetromino(boolean useHeuristic) {
        this(5, 10, useHeuristic);
    }

    public MapGeneratorTetromino(int height, int width) {
        this(height, width, true);
    }

    public MapGeneratorTetromino(int height, int width,
            boolean useHeuristic) {

        this(height, width, List.of(
                new ValidatorConnectivity(),
                new ValidatorBorders(),
                new ValidatorTerrainCounts(),
                new ValidatorTetromino()), useHeuristic);
    }

    public MapGeneratorTetromino(int height, int width,
            List<IMapValidator> validators) {

        this(height, width, validators, true);
    }

    public MapGeneratorTetromino(int height, int width,
            List<IMapValidator> validators,
            boolean useHeuristic) {

        this.height = height;
        this.width = width;
        this.validators = List.copyOf(validators);
        this.useHeuristic = useHeuristic;
    }

    @Override
    public PlayerHalfMap generate(String playerId) {

        ETerrain[][] map = new ETerrain[height][width];

        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            MapUtils.clearMap(map);

            if (!addMountains(map)) {
                continue;
            }

            if (!addWater(map)) {
                continue;
            }

            addGrass(map);

            if (!validate(map)) {
                continue;
            }

            return toHalfMap(map, playerId);
        }

        throw new IllegalStateException(
                "Could not generate a valid tetromino map");
    }
    /*
     * private boolean addMountains(ETerrain[][] map) {
     * 
     * Random random = RandomManager.getRandom();
     * 
     * List<TerrainPattern> patterns = new ArrayList<>(TerrainPattern.ALL_PATTERNS);
     * 
     * Collections.shuffle(patterns, random);
     * 
     * for (int i = 0; i < TETROMINO_COUNT; i++) {
     * 
     * TerrainPattern pattern = patterns.get(i);
     * 
     * Set<Point> view = pattern.randomView();
     * 
     * List<Point> validPositions = findValidPositions(map, view);
     * 
     * if (validPositions.isEmpty()) {
     * return false;
     * }
     * 
     * Point offset = validPositions.get(
     * random.nextInt(validPositions.size()));
     * 
     * Set<Point> coordinates = MapUtils.applyOffset(view, offset);
     * 
     * MapUtils.placePattern(map, coordinates, ETerrain.Mountain);
     * }
     * 
     * return true;
     * }
     */

    private boolean addMountains(ETerrain[][] map) {

        Random random = RandomManager.getRandom();

        List<TerrainPattern> patterns = new ArrayList<>(TerrainPattern.ALL_PATTERNS);

        Collections.shuffle(patterns, random);

        for (int i = 0; i < TETROMINO_COUNT; i++) {

            TerrainPattern pattern = patterns.get(i);

            Set<Point> view = pattern.randomView();

            List<Point> validPositions = findValidPositions(map, view);

            if (validPositions.isEmpty()) {
                return false;
            }

            Point offset = useHeuristic
                    ? selectBestPosition(map, view, validPositions)
                    : validPositions.get(random.nextInt(validPositions.size()));

            Set<Point> coordinates = MapUtils.applyOffset(view, offset);

            MapUtils.placePattern(
                    map, coordinates, ETerrain.Mountain);
        }

        return true;
    }

    private List<Point> findValidPositions(
            ETerrain[][] map,
            Set<Point> pattern) {

        List<Point> positions = new ArrayList<>();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {

                Point offset = new Point(x, y);

                Set<Point> coordinates = MapUtils.applyOffset(pattern, offset);

                if (MapUtils.isAreaFree(map, coordinates)
                        && hasEnoughDistance(map, coordinates)) {

                    positions.add(offset);
                }
            }
        }

        return positions;
    }

    private boolean hasEnoughDistance(
            ETerrain[][] map,
            Set<Point> coordinates) {

        for (Point point : coordinates) {

            for (Direction direction : Direction.values()) {

                Point neighbor = new Point(point.x + direction.getDx(), point.y + direction.getDy());

                if (MapUtils.isInsideMap(map, neighbor) && map[neighbor.y][neighbor.x] == ETerrain.Mountain) {

                    return false;
                }
            }
        }

        return true;
    }

    private boolean addWater(ETerrain[][] map) {

        List<Point> freePositions = MapUtils.findTerrainPositions(map, null);

        Collections.shuffle(
                freePositions,
                RandomManager.getRandom());

        int waterCount = (int) Math.ceil(
                width * height * WATER_PERCENTAGE);

        if (freePositions.size() < waterCount) {
            return false;
        }

        for (int i = 0; i < waterCount; i++) {

            Point point = freePositions.get(i);

            map[point.y][point.x] = ETerrain.Water;
        }

        return true;
    }

    private void addGrass(ETerrain[][] map) {

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {

                if (map[y][x] == null) {
                    map[y][x] = ETerrain.Grass;
                }
            }
        }
    }

    private boolean validate(ETerrain[][] map) {

        boolean valid = true;

        for (IMapValidator validator : validators) {

            if (!validator.validate(map)) {
                valid = false;
            }
        }

        return valid;
    }

    private Point findFortPosition(ETerrain[][] map) {

        List<Point> grassPositions = MapUtils.findTerrainPositions(map, ETerrain.Grass);

        return grassPositions.get(RandomManager.getRandom().nextInt(grassPositions.size()));
    }

    private PlayerHalfMap toHalfMap(
            ETerrain[][] map,
            String playerId) {

        Point fort = findFortPosition(map);

        List<PlayerHalfMapNode> nodes = new ArrayList<>();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {

                boolean fortPresent = x == fort.x && y == fort.y;

                nodes.add(new PlayerHalfMapNode(
                        x,
                        y,
                        fortPresent,
                        map[y][x]));
            }
        }

        return new PlayerHalfMap(playerId, nodes);
    }

    private int calculatePlacementScore(ETerrain[][] map, Set<Point> coordinates) {
        Set<Point> visiblePositions = new HashSet<>();
        for (Point point : coordinates) {

            for (int dy = -1; dy <= 1; dy++) {

                for (int dx = -1; dx <= 1; dx++) {

                    Point neighbor = new Point(point.x + dx, point.y + dy);

                    if (MapUtils.isInsideMap(map, neighbor) && !coordinates.contains(neighbor)
                            && map[neighbor.y][neighbor.x] == null) {
                        visiblePositions.add(neighbor);
                    }
                }
            }
        }
        return visiblePositions.size();
    }

    private Point selectBestPosition(ETerrain[][] map, Set<Point> pattern,
            List<Point> validPositions) {

        int bestScore = -1;

        List<Point> bestPositions = new ArrayList<>();

        for (Point offset : validPositions) {

            Set<Point> coordinates = MapUtils.applyOffset(pattern, offset);

            int score = calculatePlacementScore(map, coordinates);

            if (score > bestScore) {

                bestScore = score;

                bestPositions.clear();

                bestPositions.add(offset);
            }

            else if (score == bestScore) {
                bestPositions.add(offset);
            }
        }
        return bestPositions.get(RandomManager.getRandom().nextInt(bestPositions.size()));
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public int getWidth() {
        return width;
    }
}