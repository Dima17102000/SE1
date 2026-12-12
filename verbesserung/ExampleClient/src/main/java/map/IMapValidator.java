package map;

import messagesbase.messagesfromclient.ETerrain;

public interface IMapValidator {

    public boolean validate(ETerrain[][] map);
}
