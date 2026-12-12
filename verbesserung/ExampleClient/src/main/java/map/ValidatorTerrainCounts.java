package map;

import java.util.Arrays;
import java.util.List;

import messagesbase.messagesfromclient.ETerrain;

public class ValidatorTerrainCounts implements IMapValidator {

    @Override
    public boolean validate(ETerrain[][] map) {

        List<ETerrain> terrains = Arrays.stream(map).flatMap(Arrays::stream).toList();

        return validateCount(terrains, ETerrain.Grass, 0.48) && validateCount(terrains, ETerrain.Mountain, 0.10)
                && validateCount(terrains, ETerrain.Water, 0.14);
    }

    private boolean validateCount(List<ETerrain> terrains, ETerrain terrain, double minPercentage) {
        long count = terrains.stream().filter(t -> {
            return t == terrain;
        }).count();

        return count >= Math.ceil(terrains.size() * minPercentage);
    }
}
