package map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.awt.Point;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import messagesbase.messagesfromclient.ETerrain;
import messagesbase.messagesfromclient.PlayerHalfMap;
import messagesbase.messagesfromclient.PlayerHalfMapNode;

public class ValidatorTetrominoTest {

    @Test
    void samePatternsAreStoredOnlyOnce() {
        Set<TerrainPattern> usedPatterns = new HashSet<>();

        usedPatterns.add(TerrainPattern.T);
        usedPatterns.add(TerrainPattern.T);
        assertEquals(1, usedPatterns.size());
    }
}
