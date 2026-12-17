package map;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.junit.jupiter.api.Test;

import messagesbase.messagesfromclient.ETerrain;
import messagesbase.messagesfromclient.PlayerHalfMap;
import messagesbase.messagesfromclient.PlayerHalfMapNode;
import testutils.TestLogger;
import util.RandomManager;

public class MapGeneratorTetrominoTest {

    private static final Logger LOGGER = TestLogger.getLogger();

    @Test
    public void reproduceRejectedHalfMap() {
        MapGeneratorTetromino generator = new MapGeneratorTetromino();
        RandomManager.setSeed(1797184577897L);

        PlayerHalfMap halfMap = generator.generate("Fake1");

        assertEquals(50, halfMap.getMapNodes().size());

        logHalfMap(halfMap);
    }

    private void logHalfMap(PlayerHalfMap halfMap) {

        if (!LOGGER.isLoggable(Level.FINE)) {
            return;
        }

        int width = halfMap.getMapNodes().stream().mapToInt(PlayerHalfMapNode::getX).max().orElse(-1) + 1;

        int height = halfMap.getMapNodes().stream().mapToInt(PlayerHalfMapNode::getY).max().orElse(-1) + 1;

        String[][] grid = new String[height][width];

        for (String[] row : grid) {
            Arrays.fill(row, "?");
        }

        for (PlayerHalfMapNode node : halfMap.getMapNodes()) {

            String terrain = switch (node.getTerrain()) {
                case ETerrain.Grass -> "\uD83D\uDFE9";
                case ETerrain.Water -> "\uD83D\uDFE6";
                case ETerrain.Mountain -> "\uD83D\uDFEB";
            };

            if (node.isFortPresent()) {
                terrain = "🏰";
            }

            grid[node.getY()][node.getX()] = terrain;
        }

        StringBuilder result = new StringBuilder("Generated HalfMap:\n");

        for (String[] row : grid) {
            result.append(String.join("", row)).append("\n");
        }

        LOGGER.fine(result.toString());
    }
}
