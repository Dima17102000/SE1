package model;

public class GameSettings {
  private String studentId;
  private EGameMode gameMode;
  private StrategyType playerStrategy;
  private StrategyType enemyStrategy;
  private MapGeneratorType playerMapGenerator;
  private MapGeneratorType enemyMapGenerator;
  private ViewType viewType;
  private String serverURL;
  private String gameId;
  private int delay;
  private Long fixedSeed;

  public GameSettings(
      String studentId,
      EGameMode gameMode,
      StrategyType playerStrategy,
      StrategyType enemyStrategy,
      MapGeneratorType playerMapGenerator,
      MapGeneratorType enenmyMapGenerator,
      String serverURL,
      String gameId,
      int delay,
      Long fixedSeed,
      ViewType viewType) {
    this.studentId = studentId;
    this.gameMode = gameMode;
    this.playerStrategy = playerStrategy;
    this.enemyStrategy = enemyStrategy;
    this.playerMapGenerator = playerMapGenerator;
    this.enemyMapGenerator = enenmyMapGenerator;
    this.viewType = viewType;
    this.serverURL = serverURL;
    this.gameId = gameId;
    this.delay = delay;
    this.fixedSeed = fixedSeed;
  }

  public static GameSettings getDefaultSettings() {
    GameSettings defaults = new GameSettings(
        "Fake1",
        EGameMode.OFFLINE,
        StrategyType.PLANNED_TOUR,
        // StrategyType.ALWAYS_CLOSEST,
        StrategyType.PLANNED_TOUR,
        // StrategyType.NEAREST_NEIGHBOUR,
        // StrategyType.NEAREST_NEIGHBOUR,
        MapGeneratorType.TETROMINO,
        MapGeneratorType.TETROMINO_HEURISTIC,
        null,
        null,
        0,
        // 100,
        null,
        // ViewType.SWING
        ViewType.CONSOLE);
    return defaults;
  }

  public String getStudentId() {
    return studentId;
  }

  public StrategyType getPlayerStrategy() {
    return playerStrategy;
  }

  public StrategyType getEnemyStrategy() {
    return enemyStrategy;
  }

  public MapGeneratorType getPlayerMapGenerator() {
    return playerMapGenerator;
  }

  public MapGeneratorType getEnemyMapGenerator() {
    return enemyMapGenerator;
  }

  public String getServerURL() {
    return serverURL;
  }

  public String getGameId() {
    return gameId;
  }

  public EGameMode getGameMode() {
    return gameMode;
  }

  public int getDelay() {
    return delay;
  }

  public ViewType getViewType() {
    return viewType;
  }
}
