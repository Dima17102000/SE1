package engine;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.logging.Level;
import java.util.logging.Logger;
import logic.GameHelper;
import logic.IStrategy;
import logic.StrategyAlwaysClosest;
import logic.StrategyPlannedTour;
import map.MapGeneratorBaseline;
import map.IMapGenerator;
import messagesbase.UniquePlayerIdentifier;
import messagesbase.messagesfromclient.PlayerHalfMap;
import messagesbase.messagesfromclient.PlayerMove;
import messagesbase.messagesfromserver.GameState;
import view.ConsoleView;
import view.SwingView;
import map.MapGeneratorTetromino;
import map.MapGeneratorTetrominoHeuristic;

import messagesbase.messagesfromclient.EMove;
import messagesbase.messagesfromclient.ETerrain;
import messagesbase.messagesfromserver.FullMap;
import messagesbase.messagesfromserver.FullMapNode;
import messagesbase.messagesfromserver.ETreasureState;
import messagesbase.messagesfromserver.EFortState;

/*
TODO:
1) Add information about who Lost/Won
2) implement MustWait state logic
 */

public class GameSimulator {

  private static final Logger LOGGER = Logger.getLogger(GameSimulator.class.getName());

  public static void main(String[] args) {

    setupLogging();
    LOGGER.info("Game simulation started...");
    // singlePlayer(args);
    // multiPlayer(args);
    collectData();
    // LOGGER.info("Game simulation ended.");
  }

  public static void singlePlayer(String[] args) {
    FakeEngine engine = new FakeEngine();

    String playerId_1 = "player_1";
    String playerId_2 = "player_2";

    // IStrategy strategy_1 = new StrategyNearestNeighbour();
    // IStrategy strategy_1 = new StrategyAlwaysClosest();
    IStrategy strategy_1 = new StrategyPlannedTour();

    IMapGenerator mapGenerator_1 = new MapGeneratorBaseline();
    PlayerHalfMap halfMapData_1 = mapGenerator_1.generate(playerId_1);
    engine.registerPlayer(playerId_1, halfMapData_1);

    IMapGenerator mapGenerator_2 = new MapGeneratorBaseline();
    PlayerHalfMap halfMapData_2 = mapGenerator_2.generate(playerId_2);
    engine.registerPlayer(playerId_2, halfMapData_2);

    GameHelper helper = new GameHelper(new UniquePlayerIdentifier(playerId_1));
    ConsoleView view = new ConsoleView();

    while (true) {
      GameState state = engine.getState(playerId_1);

      helper.update(state);
      view.render(helper);

      if (engine.isFinished()) {
        break;
      }

      PlayerMove move = strategy_1.calculateNextMove(helper);
      engine.applyMove(move);
    }
  }

  public static void multiPlayer(String[] args) {
    FakeEngine engine = new FakeEngine();

    String playerId_1 = "player_1";
    String playerId_2 = "player_2";

    // IStrategy strategy_1 = new StrategyAlwaysClosest();
    // IStrategy strategy_1 = new StrategyNearestNeighbour();
    // IStrategy strategy_1 = new StrategyPlannedTour();
    // IStrategy strategy_2 = new StrategyAlwaysClosest();
    // ConsoleView view = new ConsoleView();
    IStrategy strategy_1 = new StrategyPlannedTour();
    IStrategy strategy_2 = new StrategyPlannedTour();
    // Logger.getLogger(strategy_1.getClass().getName()).setLevel(Level.FINE);
    // Logger.getLogger(strategy_2.getClass().getName()).setLevel(Level.OFF);
    Logger.getLogger(StrategyPlannedTour.class.getName()).setLevel(Level.WARNING);
    // IMapGenerator mapGenerator_1 = new MapGeneratorBaseline();
    // IMapGenerator mapGenerator_1 = new MapGeneratorTetromino();
    IMapGenerator mapGenerator_1 = new MapGeneratorTetrominoHeuristic();
    PlayerHalfMap halfMapData_1 = mapGenerator_1.generate(playerId_1);
    engine.registerPlayer(playerId_1, halfMapData_1);

    // IMapGenerator mapGenerator_2 = new MapGeneratorBaseline();
    // IMapGenerator mapGenerator_2 = new MapGeneratorTetrominoHeuristic();
    IMapGenerator mapGenerator_2 = new MapGeneratorTetromino();
    PlayerHalfMap halfMapData_2 = mapGenerator_2.generate(playerId_2);
    engine.registerPlayer(playerId_2, halfMapData_2);

    GameHelper helper_1 = new GameHelper(new UniquePlayerIdentifier(playerId_1));
    GameHelper helper_2 = new GameHelper(new UniquePlayerIdentifier(playerId_2));
    ConsoleView view = new ConsoleView();
    // SwingView view = new SwingView();

    // while (true) {
    // GameState state_1 = engine.getState(playerId_1);
    // GameState state_2 = engine.getState(playerId_2);

    // helper_1.update(state_1);
    // helper_2.update(state_2);
    // // view.render(helper_1);
    // // try {
    // // Thread.sleep(100);
    // // } catch (InterruptedException e) {
    // // }
    // if (engine.isFinished()) {
    // break;
    // }

    // PlayerMove move_1 = strategy_1.calculateNextMove(helper_1);
    // engine.applyMove(move_1);
    // PlayerMove move_2 = strategy_2.calculateNextMove(helper_2);
    // engine.applyMove(move_2);
    // }
    while (true) {

      GameState state_1 = engine.getState(playerId_1);
      helper_1.update(state_1);

      view.render(helper_1);

      PlayerMove move_1 = strategy_1.calculateNextMove(helper_1);
      engine.applyMove(move_1);

      if (engine.isFinished()) {
        break;
      }

      GameState state_2 = engine.getState(playerId_2);
      helper_2.update(state_2);

      PlayerMove move_2 = strategy_2.calculateNextMove(helper_2);
      engine.applyMove(move_2);

      if (engine.isFinished()) {
        break;
      }
    }

    helper_1.update(engine.getState(playerId_1));
    view.render(helper_1);

    if (engine.playerHasWon(playerId_1)) {
      LOGGER.info("Player 1 WON!");
      // view.printGameResult(true);

    } else if (engine.playerHasWon(playerId_2)) {
      LOGGER.info("Player 2 WON!");
      // view.printGameResult(false);
    } else {
      LOGGER.warning("Winner is NULL.");
    }
  }

  public static void collectData() {

    StringBuilder log = new StringBuilder();

    simulateExperiment(log);

    LOGGER.info(log.toString());
  }

  private static void setupLogging() {

    Logger root = Logger.getLogger("");

    root.setLevel(Level.FINE);

    for (var handler : root.getHandlers()) {
      handler.setLevel(Level.FINE);
    }

    Logger.getLogger(StrategyPlannedTour.class.getName())
        .setLevel(Level.FINE);
  }

  private static class StrategyAFK implements IStrategy {

    EMove lastMove = EMove.Right;

    @Override
    public PlayerMove calculateNextMove(GameHelper gameHelper) {

      if (lastMove == EMove.Right) {
        lastMove = EMove.Left;
      } else {
        lastMove = EMove.Right;
      }

      return PlayerMove.of(
          gameHelper.getPlayerId(),
          lastMove);
    }
  }

  private static class GameHelperNoTreasure extends GameHelper {

    GameHelperNoTreasure(UniquePlayerIdentifier id) {
      super(id);
    }

    @Override
    public boolean hasTreasure() {
      return false;
    }

    public static GameState clearTreasure(GameState s) {

      List<FullMapNode> nodes = s.getMap()
          .getMapNodes()
          .stream()
          .map(n -> new FullMapNode(
              n.getTerrain(),
              n.getPlayerPositionState(),
              ETreasureState.NoOrUnknownTreasureState,
              n.getFortState(),
              n.getX(),
              n.getY()))
          .collect(Collectors.toList());

      return new GameState(
          new FullMap(nodes),
          s.getPlayers(),
          s.getGameStateId());
    }

    public boolean hasObservedAllGrass() {

      long stillUnobserved = getMap()
          .getMapNodes()
          .stream()
          .filter(n -> n.getTerrain() == ETerrain.Grass)
          .filter(this::insideMine)
          .filter(n -> !this.isObserved(n))
          .count();

      return stillUnobserved == 0;
    }

    public List<Point> getNormalizedTour() {

      List<Point> tour = new ArrayList<>();

      for (Point p : getPlayerPosHistory()) {

        Point np = new Point(
            p.x - myXmin,
            p.y - myYmin);

        if (tour.isEmpty()
            || !tour.get(tour.size() - 1).equals(np)) {

          tour.add(np);
        }
      }

      return tour;
    }

    public String getCoordinates() {

      return "{myXmin=" + myXmin
          + ", myXmax=" + myXmax
          + ", myYmin=" + myYmin
          + ", myYmax=" + myYmax
          + ", enemyXmin=" + enemyXmin
          + ", enemyXmax=" + enemyXmax
          + ", enemyYmin=" + enemyYmin
          + ", enemyYmax=" + enemyYmax
          + "}";
    }
  }

  private static void simulateExperiment(StringBuilder log) {

    FakeEngine engine = new FakeEngine();

    String playerId_1 = "player_1";
    String playerId_2 = "player_2";

    StrategyPlannedTour strategy_1 = new StrategyPlannedTour();
    StrategyPlannedTour strategy_2 = new StrategyPlannedTour();

    IStrategy afk_1 = new StrategyAFK();
    IStrategy afk_2 = new StrategyAFK();

    IMapGenerator mapGenerator_1 = new MapGeneratorTetromino();

    IMapGenerator mapGenerator_2 = new MapGeneratorTetromino();

    PlayerHalfMap halfMapData_1 = mapGenerator_1.generate(playerId_1);

    PlayerHalfMap halfMapData_2 = mapGenerator_2.generate(playerId_2);

    engine.registerPlayer(playerId_1, halfMapData_1);
    engine.registerPlayer(playerId_2, halfMapData_2);

    GameHelperNoTreasure helper_1 = new GameHelperNoTreasure(
        new UniquePlayerIdentifier(playerId_1));

    GameHelper helper_2 = new GameHelper(
        new UniquePlayerIdentifier(playerId_2)) {

      private boolean forceReplanning = true;

      @Override
      public boolean playerRecentlyMoved() {

        if (hasTreasure() && forceReplanning) {

          forceReplanning = false;
          return true;
        }

        return super.playerRecentlyMoved();
      }
    };

    boolean greenFinished = false;

    Integer redGoldPickupTime = null;
    Integer castleSearchStartTime = null;
    Integer castleCaptureTime = null;

    List<Point> greenHistory = new ArrayList<>();

    Integer greenFinishedTime = null;

    int turnCount = 0;

    boolean redCastleSearchStarted = false;

    final int MAX_TURNS = 1000;
    ConsoleView view = new ConsoleView();

    for (turnCount = 0; turnCount < MAX_TURNS; turnCount++) {

      // GREEN PLAYER

      GameState state_1 = engine.getState(playerId_1);

      state_1 = GameHelperNoTreasure.clearTreasure(state_1);

      helper_1.update(state_1);

      if (turnCount == 0) {
        view.render(helper_1);
      }

      if (!greenFinished && helper_1.hasObservedAllGrass()) {

        greenFinished = true;
        greenFinishedTime = turnCount;

        greenHistory = new ArrayList<>(
            helper_1.getPlayerPosHistory());
      }

      PlayerMove move_1;

      if (!greenFinished) {

        move_1 = strategy_1.calculateNextMove(helper_1);

      } else {

        move_1 = afk_1.calculateNextMove(helper_1);
      }

      engine.applyMove(move_1);

      if (engine.isFinished()) {
        break;
      }

      // RED PLAYER

      GameState state_2 = engine.getState(playerId_2);

      helper_2.update(state_2);

      if (helper_2.hasTreasure()
          && redGoldPickupTime == null) {

        redGoldPickupTime = turnCount;
      }

      PlayerMove move_2;

      if (redGoldPickupTime == null) {

        // Normal gold search

        move_2 = strategy_2.calculateNextMove(helper_2);

      } else if (!greenFinished
          || helper_2.getFirstTrueEnemyPosition() == null) {

        // Wait until green finishes exploration
        // and the enemy position becomes known

        move_2 = afk_2.calculateNextMove(helper_2);

      } else {

        // Castle search

        if (!redCastleSearchStarted) {

          engine.clearMoveBuffer(playerId_2);
          redCastleSearchStarted = true;
          castleSearchStartTime = turnCount;
        }

        move_2 = strategy_2.calculateNextMove(helper_2);
      }

      engine.applyMove(move_2);

      if (engine.isFinished()) {

        helper_2.update(engine.getState(playerId_2));

        FullMapNode redPosition = helper_2.getMyPosition();

        if (engine.playerHasWon(playerId_2)
            && redCastleSearchStarted
            && helper_2.hasTreasure()
            && redPosition != null
            && redPosition.getFortState() == EFortState.EnemyFortPresent) {

          castleCaptureTime = turnCount + 1;
        }

        break;
      }
    }
    log.append("Final Turn: ")
        .append(turnCount).append('\n');

    log.append("Engine Finished: ")
        .append(engine.isFinished()).append('\n');

    log.append("Green Won: ")
        .append(engine.isFinished()
            ? engine.playerHasWon(playerId_1)
            : null)
        .append('\n');

    log.append("Red Won: ")
        .append(engine.isFinished()
            ? engine.playerHasWon(playerId_2)
            : null)
        .append('\n');
    log.append("Green Initial Tour Score: ")
        .append(strategy_1.getInitialTourScore())
        .append('\n');

    log.append("Red Initial Tour Score: ")
        .append(strategy_2.getInitialTourScore())
        .append('\n');

    log.append("Green HalfMap: ")
        .append(halfMapData_1.getMapNodes()).append('\n');

    log.append("Red HalfMap: ")
        .append(halfMapData_2.getMapNodes()).append('\n');

    log.append("Green Finished: ")
        .append(greenFinished).append('\n');

    log.append("Green Finished Time: ")
        .append(greenFinishedTime).append('\n');

    log.append("Red Gold Pickup Time: ")
        .append(redGoldPickupTime).append('\n');

    log.append("Castle Search Start Time: ")
        .append(castleSearchStartTime).append('\n');

    log.append("Castle Capture Time: ")
        .append(castleCaptureTime).append('\n');

    log.append("FullMap: ")
        .append(helper_1.getMap().getMapNodes()).append('\n');

    log.append("Coordinates: ")
        .append(helper_1.getCoordinates()).append('\n');

    log.append("Green PlayerPosHistory: ")
        .append(greenHistory).append('\n');

    log.append("Green Normalized Tour: ")
        .append(helper_1.getNormalizedTour())
        .append('\n');

    if (castleCaptureTime != null
        && castleSearchStartTime != null) {

      int T_castle = castleCaptureTime - castleSearchStartTime;

      log.append("T_castle: ")
          .append(T_castle).append('\n');
    }

    log.append("Status: ")
        .append(greenFinished && castleCaptureTime != null
            ? "OK"
            : "INCOMPLETE")
        .append('\n');
  }
}
