#!/usr/bin/env python3

import argparse
from pathlib import Path


def resolve_logs_dir(logs_dir):
    logs_path = Path(logs_dir)

    if logs_path.is_absolute():
        return logs_path

    script_dir = Path(__file__).resolve().parent
    project_root = script_dir.parent

    return project_root / logs_path


def parse_game(path):
    text = path.read_text(encoding="utf-8")
    lines = text.strip().splitlines()

    if not lines:
        raise ValueError("Empty log")

    p1_won = "Player 1 WON!" in lines[-1]
    p2_won = "Player 2 WON!" in lines[-1]

    if not (p1_won or p2_won):
        raise ValueError("Incomplete game")

    maps = text.split("📜 Aktuelle Spielkarte:")[1:]

    if not maps:
        raise ValueError("No maps found")

    T_gold = None
    T_fort = None

    T_end = len(maps) - 1

    # Determine when the player collected gold.
    for step, game_map in enumerate(maps):

        if T_gold is None and "🟡" in game_map:
            T_gold = step

    # Assume victory means enemy fort capture.
    if p1_won:
        T_fort = T_end
    else:
        T_fort = None

    return T_gold, T_fort


def parse_logs(log_dir):
    totalGames = 0

    goldFound = 0
    fortFound = 0

    sumGoldTime = 0
    sumFortTime = 0

    for path in Path(log_dir).glob("*.txt"):
        try:
            T_gold, T_fort = parse_game(path)

            totalGames += 1

            if T_gold is not None:
                goldFound += 1
                sumGoldTime += T_gold

                if T_fort is not None:
                    fortFound += 1
                    sumFortTime += max(0, T_fort - T_gold)

        except NotImplementedError:
            raise

        except Exception as e:
            print(f"Skipping {path}: {e}")

    averageGoldTime = (
        sumGoldTime / goldFound
        if goldFound > 0 else None
    )

    averageFortTime = (
        sumFortTime / fortFound
        if fortFound > 0 else None
    )

    return {
        "totalGames": totalGames,
        "goldFound": goldFound,
        "fortFound": fortFound,
        "averageGoldTime": averageGoldTime,
        "averageFortTime": averageFortTime
    }


def main():
    parser = argparse.ArgumentParser()

    parser.add_argument(
        "--logs_dir",
        default="logs/logs_algo",
        help="Directory containing log txt files"
    )

    args = parser.parse_args()

    logs_dir = resolve_logs_dir(args.logs_dir)

    if not logs_dir.is_dir():
        parser.error(f"Directory not found: {logs_dir}")

    statistics = parse_logs(logs_dir)

    print(f"Logs directory: {logs_dir}")
    print(f"Total games: {statistics['totalGames']}")
    print(f"Gold found: {statistics['goldFound']}")
    print(f"Fort found with gold: {statistics['fortFound']}")
    print(f"Average gold time: {statistics['averageGoldTime']}")
    print(f"Average fort time: {statistics['averageFortTime']}")


if __name__ == "__main__":
    main()