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
    IMapGenerator mapGenerator_1 = new MapGeneratorTetromino();
    PlayerHalfMap halfMapData_1 = mapGenerator_1.generate(playerId_1);
    engine.registerPlayer(playerId_1, halfMapData_1);

    // IMapGenerator mapGenerator_2 = new MapGeneratorBaseline();
    IMapGenerator mapGenerator_2 = new MapGeneratorTetrominoHeuristic();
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

  public static void collectData() {
    String playerId_1 = "player_1";
    String playerId_2 = "player_2";

    IMapGenerator generator = new MapGeneratorTetromino();
    PlayerHalfMap halfMapData_1 = generator.generate(playerId_1);
    PlayerHalfMap halfMapData_2 = generator.generate(playerId_2);

    ConsoleView view = new ConsoleView();

    LOGGER.info("Green HalfMap: " + halfMapData_1.getMapNodes());
    LOGGER.info("Red HalfMap: " + halfMapData_2.getMapNodes());

    // Game 1: treasure search
    LOGGER.info("=== TREASURE SEARCH ===");

    FakeEngine engine = new FakeEngine();
    engine.registerPlayer(playerId_1, halfMapData_1);
    engine.registerPlayer(playerId_2, halfMapData_2);

    GameHelperNoTreasure helper_1 =
        new GameHelperNoTreasure(new UniquePlayerIdentifier(playerId_1));
    GameHelper helper_2 =
        new GameHelper(new UniquePlayerIdentifier(playerId_2));

    IStrategy strategy_1 = new StrategyPlannedTour();
    IStrategy strategy_2 = new StrategyAFK();

    int turnCount;
    for (turnCount = 0; turnCount < 1000; turnCount++) {
      helper_1.update(GameHelperNoTreasure.clearTreasure(engine.getState(playerId_1)));
      view.render(helper_1);

      if (helper_1.hasObservedAllGrass()) {
        break;
      }

      engine.applyMove(strategy_1.calculateNextMove(helper_1));
      assert !engine.isFinished();

      helper_2.update(engine.getState(playerId_2));
      engine.applyMove(strategy_2.calculateNextMove(helper_2));
      assert !engine.isFinished();
    }

    if (!helper_1.hasObservedAllGrass()) {
      throw new IllegalStateException("Treasure exploration did not finish");
    }

    LOGGER.info("Green Finished Time: " + turnCount);
    LOGGER.info("FullMap: " + helper_1.getMap().getMapNodes());
    LOGGER.info("Coordinates: " + helper_1.getCoordinates());
    LOGGER.info("Green PlayerPosHistory: " + helper_1.getPlayerPosHistory());
    LOGGER.info("Green Normalized Tour: " + helper_1.getNormalizedTour());

    // Game 2: enemy castle search
    LOGGER.info("=== CASTLE SEARCH ===");

    engine = new FakeEngine();
    engine.registerPlayer(playerId_1, halfMapData_1);
    engine.registerPlayer(playerId_2, halfMapData_2);

    helper_1 = new GameHelperNoTreasure(new UniquePlayerIdentifier(playerId_1));
    helper_2 = new GameHelper(new UniquePlayerIdentifier(playerId_2));

    strategy_1 = new StrategyPlannedTour();
    strategy_2 = new StrategyPlannedTour();

    Integer redGoldPickupTime = null;

    for (turnCount = 0; turnCount < 1000; turnCount++) {
      helper_1.update(GameHelperNoTreasure.clearTreasure(engine.getState(playerId_1)));

      if (helper_1.hasObservedAllGrass() && !(strategy_1 instanceof StrategyAFK)) {
        strategy_1 = new StrategyAFK();
      }

      engine.applyMove(strategy_1.calculateNextMove(helper_1));
      assert !engine.isFinished();

      helper_2.update(engine.getState(playerId_2));
      view.render(helper_2);

      if (helper_2.hasTreasure() && redGoldPickupTime == null) {
        redGoldPickupTime = turnCount;
        LOGGER.info("Red Gold Pickup Time: " + redGoldPickupTime);
      }

      engine.applyMove(strategy_2.calculateNextMove(helper_2));

      if (engine.isFinished()) {
        break;
      }
    }

    if (!engine.isFinished() || !engine.playerHasWon(playerId_2)
        || redGoldPickupTime == null) {
      throw new IllegalStateException("Castle search did not finish correctly");
    }

    helper_2.update(engine.getState(playerId_2));
    view.render(helper_2);

    int castleCaptureTime = turnCount + 1;
    LOGGER.info("Castle Capture Time: " + castleCaptureTime);
    LOGGER.info("T_castle: " + (castleCaptureTime - redGoldPickupTime));
  }
}
