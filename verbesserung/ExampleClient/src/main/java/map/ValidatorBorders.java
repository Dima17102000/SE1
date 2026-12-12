package map;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import messagesbase.messagesfromclient.ETerrain;

public class ValidatorBorders implements IMapValidator {

    @Override
    public boolean validate(ETerrain[][] map) {

        int rows = map.length;
        int cols = map[0].length;
        List<ETerrain> top = IntStream.range(0, cols).mapToObj(c -> map[0][c]).toList();
        List<ETerrain> bottom = IntStream.range(0, cols).mapToObj(c -> map[rows - 1][c]).toList();
        List<ETerrain> left = IntStream.range(0, rows).mapToObj(r -> map[r][0]).toList();
        List<ETerrain> right = IntStream.range(0, rows).mapToObj(r -> map[r][cols - 1]).toList();

        return validateCount(top) && validateCount(right) && validateCount(left) && validateCount(bottom);
    }

    private boolean validateCount(List<ETerrain> terrains) {

        long accessible = terrains.stream().filter(terrain -> {
            return terrain != ETerrain.Water;
        }).count();

        return accessible >= Math.ceil(terrains.size() * 0.51);
    }
}
