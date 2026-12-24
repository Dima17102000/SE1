#!/usr/bin/env python3

import argparse
import re
import heapq

import random

from statistics import mean, correlation, linear_regression

from search_statistics_v2 import resolve_logs_dir, read_logs


def extract_field(text, name):
    pattern = rf"^(?:INFO: )?{re.escape(name)}:\s*(.+)$"

    match = re.search(pattern, text, re.MULTILINE)

    if match is None:
        raise ValueError(f"Missing field: {name}")

    return match.group(1).strip()

def parse_history(text):

    raw = extract_field(
        text, "Green PlayerPosHistory"
    )

    points = re.findall(
        r"java\.awt\.Point\[x=(\d+),y=(\d+)\]",
        raw
    )

    history = [
        (int(x), int(y))
        for x, y in points
    ]

    if not history:
        raise ValueError("Empty player history")

    return history

def parse_map(text):

    raw = extract_field(text, "FullMap")

    nodes = re.findall(
        r"FMN \[P=\w+, T=(\w+), TS=\w+, "
        r"FS=\w+, X=(\d+), Y=(\d+)\]",
        raw
    )

    full_map = {
        (int(x), int(y)): terrain
        for terrain, x, y in nodes
    }

    if len(full_map) != 100:
        raise ValueError("Incorrect full map size")

    return full_map

def parse_green_map(text, full_map):

    raw = extract_field(text, "Coordinates")

    bounds = {
        key: int(value)
        for key, value in re.findall(
            r"(\w+)=(\d+)", raw
        )
    }

    green_map = {
        (x, y): terrain
        for (x, y), terrain in full_map.items()
        if bounds["myXmin"] <= x < bounds["myXmax"]
        and bounds["myYmin"] <= y < bounds["myYmax"]
    }

    if len(green_map) != 50:
        raise ValueError("Incorrect green map size")

    return green_map

def calculate_observation_times(full_map, green_map, history):

    candidates = {
        position
        for position, terrain in green_map.items()
        if terrain == "Grass"
        and position != history[0]
    }

    observation_times = {}

    for t, (x, y) in enumerate(history):

        visible = {(x, y)}

        if full_map[(x, y)] == "Mountain":

            for dx in (-1, 0, 1):
                for dy in (-1, 0, 1):

                    visible.add((x + dx, y + dy))

        for position in visible & candidates:

            if position not in observation_times:
                observation_times[position] = t

    if len(observation_times) != len(candidates):
        raise ValueError("Not all gold candidates observed")

    return observation_times

def movement_cost(source, target):

    costs = {
        "Grass": 1,
        "Mountain": 2
    }

    return costs[source] + costs[target]

def dijkstra(full_map, start, target):

    distances = {start: 0}

    queue = [(0, start)]

    while queue:

        distance, position = heapq.heappop(queue)

        if distance > distances[position]:
            continue

        if position == target:
            return distance

        x, y = position

        neighbors = [
            (x + 1, y),
            (x - 1, y),
            (x, y + 1),
            (x, y - 1)
        ]

        for neighbor in neighbors:

            if neighbor not in full_map:
                continue

            if full_map[neighbor] == "Water":
                continue

            cost = movement_cost(
                full_map[position],
                full_map[neighbor]
            )

            new_distance = distance + cost

            if new_distance < distances.get(
                neighbor, float("inf")
            ):

                distances[neighbor] = new_distance

                heapq.heappush(
                    queue,
                    (new_distance, neighbor)
                )

    raise ValueError(f"No path from {start} to {target}")

def calculate_gold_time(
    full_map,
    history,
    observation_times
):

    pickup_times = {}

    for target, t in observation_times.items():

        start = history[t]

        distance = dijkstra(
            full_map,
            start,
            target
        )

        pickup_times[target] = t + distance

    return mean(pickup_times.values())

def parse_game(text):

    return {
        "status": extract_field(text, "Status"),

        "green_score": float(
            extract_field(text, "Green Initial Tour Score")
        ),

        "red_score": float(
            extract_field(text, "Red Initial Tour Score")
        ),

        "green_finished_time": int(
            extract_field(text, "Green Finished Time")
        ),

        "red_gold_time": int(
            extract_field(text, "Red Gold Pickup Time")
        ),

        "castle_start": int(
            extract_field(text, "Castle Search Start Time")
        ),

        "castle_capture": int(
            extract_field(text, "Castle Capture Time")
        ),

        "T_castle": int(
            extract_field(text, "T_castle")
        )
    }

def analyze_correlations(rows):

    scores = [r["green_score"] for r in rows]

    gold_times = [r["T_gold"] for r in rows]

    castle_times = [r["T_castle"] for r in rows]

    quality = [r["Q"] for r in rows]

    print("\nCorrelation analysis:")

    print(
        "Score vs T_gold:",
        round(correlation(scores, gold_times), 4)
    )

    print(
        "Score vs T_castle:",
        round(correlation(scores, castle_times), 4)
    )

    print(
        "Score vs Q:",
        round(correlation(scores, quality), 4)
    )

def analyze_regression(rows):

    scores = [r["green_score"] for r in rows]

    print("\nRegression analysis:")

    for target in ("T_gold", "T_castle", "Q"):

        values = [r[target] for r in rows]

        a, b = linear_regression(scores, values)

        r = correlation(scores, values)

        print(
            f"{target} = {a:.4f} * Score {b:+.4f}"
        )

        print(f"R² = {r ** 2:.4f}")

        print(
            f"Effect of Score +1: {a:+.4f}"
        )

        print()

def analyze_sampling(rows):

    rng = random.Random(42)

    sample_sizes = (2, 5, 10, 20)

    repeats = 10000

    scores = [r["green_score"] for r in rows]

    targets = ("T_gold", "T_castle", "Q")

    models = {}

    for target in targets:

        values = [r[target] for r in rows]

        models[target] = linear_regression(
            scores, values
        )

    print("\nSampling analysis:")

    for N in sample_sizes:

        if N > len(rows):
            continue

        score_improvements = []

        actual = {
            target: []
            for target in targets
        }

        predicted = {
            target: []
            for target in targets
        }

        for _ in range(repeats):

            sample = rng.sample(rows, N)

            best = max(
                sample,
                key=lambda r: r["green_score"]
            )

            baseline_score = mean(
                r["green_score"] for r in sample
            )

            delta_score = (
                best["green_score"] - baseline_score
            )

            score_improvements.append(delta_score)

            for target in targets:

                baseline = mean(
                    r[target] for r in sample
                )

                a, b = models[target]

                if target == "T_castle":

                    actual_improvement = (
                        best[target] - baseline
                    )

                    predicted_improvement = (
                        a * delta_score
                    )

                else:

                    actual_improvement = (
                        baseline - best[target]
                    )

                    predicted_improvement = (
                        -a * delta_score
                    )

                actual[target].append(
                    actual_improvement
                )

                predicted[target].append(
                    predicted_improvement
                )

        print(f"\nN = {N}, repeats = {repeats}")

        print(
            "Mean Score improvement:",
            round(mean(score_improvements), 4)
        )

        for target in targets:

            actual_mean = mean(actual[target])

            predicted_mean = mean(predicted[target])

            error = predicted_mean - actual_mean

            print(f"\n{target}:")

            print(
                f"  Actual improvement:    "
                f"{actual_mean:+.4f}"
            )

            print(
                f"  Predicted improvement: "
                f"{predicted_mean:+.4f}"
            )

            print(
                f"  Prediction error:      "
                f"{error:+.4f}"
            )

def main():

    parser = argparse.ArgumentParser()

    parser.add_argument(
        "--logs_dir",
        default="logs/logs_algo"
    )

    args = parser.parse_args()

    source = resolve_logs_dir(args.logs_dir)

    rows = []
    incomplete_games = []
    
    for name, text in read_logs(source):

        status = extract_field(text, "Status")

        if status == "INCOMPLETE":
            incomplete_games.append(name)
            print(f"{name}: INCOMPLETE")
            continue

        if status != "OK":
            raise ValueError(f"{name}: Unknown status {status}")

        result = parse_game(text)
        history = parse_history(text)

        full_map = parse_map(text)
        green_map = parse_green_map(text, full_map)

        expected_length = result["green_finished_time"] + 1

        if len(history) != expected_length:
            raise ValueError(
                f"{name}: Incorrect history length"
            )

        observation_times = calculate_observation_times(
            full_map,
            green_map,
            history
        )

        T_gold = calculate_gold_time(
            full_map,
            history,
            observation_times
        )

        T_castle = result["T_castle"]

        Q = T_gold - T_castle

        rows.append({
            "file": name,
            "green_score": result["green_score"],
            "red_score": result["red_score"],
            "T_gold": T_gold,
            "T_castle": T_castle,
            "Q": Q
        })

        print(
            name,
            "Green score:", round(result["green_score"], 4),
            "T_gold:", round(T_gold, 2),
            "T_castle:", T_castle,
            "Q:", round(Q, 2)
        )

    print("\nTotal games:", len(rows) + len(incomplete_games))
    print("Processed games:", len(rows))
    print("Incomplete games:", len(incomplete_games))

    if not rows:
        print("No completed games available")
        return

    print(
        "Mean T_gold:",
        round(mean(r["T_gold"] for r in rows), 2)
    )

    print(
        "Mean T_castle:",
        round(mean(r["T_castle"] for r in rows), 2)
    )

    print(
        "Mean Q:",
        round(mean(r["Q"] for r in rows), 2)
    )

    if len(rows) >= 2:

        analyze_correlations(rows)

        analyze_regression(rows)

        analyze_sampling(rows)

    else:
        print("Not enough completed games for statistical analysis")

if __name__ == "__main__":
    main()