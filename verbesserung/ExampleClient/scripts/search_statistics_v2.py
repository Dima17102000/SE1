#!/usr/bin/env python3
"""SE1. Статистика игрока 1. Python 3.10+, только стандартная библиотека.

Запуск из ExampleClient:
  python3 scripts/search_statistics_v2.py --logs_dir logs/logs_heuristic_v2_vs_tetromino
  python3 scripts/search_statistics_v2.py --logs_dir logs/logs_algo_treasure_search_v0

Одна папка или ZIP = одна серия одного формата. Файлы не изменяются.
"""
import argparse
import random
import re
from collections import Counter
from dataclasses import dataclass
from pathlib import Path
from statistics import mean
from zipfile import BadZipFile, ZipFile

MAP_HEADER = "📜 Aktuelle Spielkarte:"
TAU = 60             # горизонт RMST, число собственных ходов
SEED = 42            # только для эксперимента на полных логах
# None — определить по всей серии. Для известных форматов можно задать:
# False — старый симулятор, True — дополнительная карта ПОСЛЕ игры.
EXTRA_FINAL_MAP = None


def resolve_logs_dir(logs_dir):
    path = Path(logs_dir).expanduser()
    if path.is_absolute():
        return path
    here = Path(__file__).resolve().parent
    for root in (here.parent, Path.cwd(), here):
        if (root / path).exists():
            return root / path
    return here.parent / path


def read_logs(source):
    """Тот же порядок имён в папке и ZIP, чтобы повторять эксперимент с seed."""
    if source.is_dir():
        for path in sorted(source.glob("*.txt")):
            if path.name.startswith("."):
                continue
            try:
                yield path.name, path.read_text(encoding="utf-8-sig")
            except (OSError, UnicodeError) as error:
                yield path.name, error
    else:
        with ZipFile(source) as archive:
            for name in sorted(archive.namelist()):
                path = Path(name)
                if path.suffix != ".txt" or "__MACOSX" in path.parts or path.name.startswith("."):
                    continue
                try:
                    yield name, archive.read(name).decode("utf-8-sig")
                except (OSError, UnicodeError, BadZipFile) as error:
                    yield name, error


def km_rmst(observations, tau):
    """Площадь под ступенчатой кривой Каплана — Майера до tau.

    Каждая пара (time, event) — время наблюдения и признак достижения цели.
    При совпадении времён сначала считаем события, затем выбывания.
    Возвращаем None, если наблюдений не хватает для всего горизонта.
    """
    if tau < 0:
        raise ValueError("Negative horizon")
    totals, events = Counter(), Counter()
    for time, event in observations:
        if time < 0:
            raise ValueError("Negative duration")
        totals[time] += 1
        if event:
            events[time] += 1

    at_risk = sum(totals.values())
    if not at_risk:
        return None
    survival, area, previous = 1.0, 0.0, 0
    for time in sorted(totals):
        area += survival * (min(time, tau) - previous)
        if time >= tau:
            return area
        survival *= 1 - events[time] / at_risk
        at_risk -= totals[time]
        previous = time
    return area if survival == 0 else None


def censoring_demo(times, tau=TAU, seed=SEED):
    """Контрольный опыт на полных временах. Предел наблюдения независим от T."""
    rng = random.Random(seed)
    observations = []
    for time in times:
        limit = rng.choice((20, 40, 60))
        observations.append((min(time, limit), time <= limit))
    hits = [t for t, found in observations if found]
    return {
        "complete": len(times),
        "events": len(hits),
        "censored": len(times) - len(hits),
        "full_mean": mean(times) if times else None,
        "success_only": mean(hits) if hits else None,
        "true_rmst": mean(min(t, tau) for t in times) if times else None,
        "km_rmst": km_rmst(observations, tau),
    }


@dataclass
class Game:
    frames: int
    won: bool
    gold: int | None          # ход первого входа на установленную клетку золота
    yellow: int | None        # для сравнения со старым скриптом
    hidden_since: int | None  # самый ранний возможный сбор без видимого маркера
    fort_seen: bool
    final_frame_hint: bool | None


def parse_game(text):
    """Одна завершённая игра multiPlayer. Кадр 0 показывает стартовую позицию."""
    last = text.strip().splitlines()[-1] if text.strip() else ""
    won = "Player 1 WON!" in last
    if won == ("Player 2 WON!" in last) or text.count(" WON!") != 1:
        raise ValueError("unrecognized result or multiple games")

    positions, occupants = [], []
    gold_cells = set()
    yellow, width = None, None
    fort_seen = False
    for t, block in enumerate(text.split(MAP_HEADER)[1:]):
        rows = block.strip().replace("\ufe0f", "").splitlines()
        if not rows:
            raise ValueError("empty map")
        if width is None:
            width = len(rows[0])
        if width not in (10, 20):
            raise ValueError("unexpected map width")
        height = 100 // width
        if len(rows) < height or any(len(row) != width for row in rows[:height]):
            raise ValueError("incomplete map")
        grid = "".join(rows[:height])
        if grid.count("🙂") + grid.count("⚔") != 1 or grid.count("😈") + grid.count("⚔") != 1:
            raise ValueError("ambiguous player position")
        p1 = grid.index("🙂") if "🙂" in grid else grid.index("⚔")
        p2 = grid.index("😈") if "😈" in grid else grid.index("⚔")
        positions.append(p1)
        occupants.append((p1, p2))
        if grid.count("💰") + grid.count("🟡") > 1:
            raise ValueError("multiple treasure icons")
        for marker in ("💰", "🟡"):
            if marker in grid:
                gold_cells.add(grid.index(marker))
        if yellow is None and "🟡" in grid:
            yellow = t
        fort_seen |= "🏯" in grid

    if not positions or len(gold_cells) > 1:
        raise ValueError("missing maps or inconsistent treasure locations")

    # Значок игрока перекрывает предмет. Координата из любого кадра позволяет
    # восстановить ход первого входа. Одно появление 💰 ещё не означает сбор.
    cell = next(iter(gold_cells), None)
    gold = positions.index(cell) if cell in positions else None
    if gold == 0 or (yellow is not None and (gold is None or yellow < gold)):
        raise ValueError("inconsistent pickup sequence")

    # Если маркеров не было, место уже взятого золота могло остаться скрытым
    # только под игроками во всех последующих кадрах. Это даёт нижнюю границу,
    # но не доказывает, что игрок собрал золото.
    hidden_since = None
    if cell is None:
        candidates = []
        for pos in set(occupants[-1]):
            if pos == positions[0] or pos not in positions:
                continue
            first = positions.index(pos)
            if all(pos in pair for pair in occupants[first:]):
                candidates.append(first)
        hidden_since = min(candidates, default=None)

    # Эвристика формата, только для обычных захватов. В старом формате
    # победный шаг скрыт. В новом победитель уже на чужом замке.
    hint = None
    if won and len(positions) >= 2:
        hint = positions[-1] != positions[-2]
    elif not won and len(positions) >= 10:  # начальные координаты врага скрыты
        hint = occupants[-1][1] == positions[0]
    return Game(len(positions), won, gold, yellow, hidden_since, fort_seen, hint)


def final_frame_mode(games):
    if EXTRA_FINAL_MAP is not None:
        return EXTRA_FINAL_MAP
    hints = {g.final_frame_hint for g in games if g.final_frame_hint is not None}
    if len(hints) != 1:
        raise ValueError("Cannot infer final frame. Separate different simulator versions "
                         "or set EXTRA_FINAL_MAP for a known, uniform series.")
    return hints.pop()


def num(x):
    return "N/A" if x is None else f"{x:.4f}"


def avg(values):
    return num(mean(values) if values else None)


def report_multiplayer(games):
    extra = final_frame_mode(games)
    print("Mode: multiPlayer | Extra final map:", extra,
          "(inferred)" if EXTRA_FINAL_MAP is None else "(configured)")
    n = len(games)
    yellow = [g for g in games if g.yellow is not None]
    known = [g for g in games if g.gold is not None]
    print(f"Games: {n} | P1 wins: {sum(g.won for g in games)}")
    print(f"Losses with a visible enemy fort: {sum(g.fort_seen and not g.won for g in games)}")
    print(f"Old yellow marker: {len(yellow)} | victories with marker: {sum(g.won for g in yellow)}")
    print("Mean first yellow frame:", avg([g.yellow for g in yellow]))

    gold_low, gold_high, post_gold = [], [], []
    for game in games:
        end = game.frames - int(extra)
        if end <= 0:
            raise ValueError("Invalid end time. Check EXTRA_FINAL_MAP.")
        if game.gold is not None:
            gold_low.append(game.gold)
            gold_high.append(game.gold)
            post_gold.append((end - game.gold, game.won))
        else:
            gold_low.append(game.hidden_since if game.hidden_since is not None else end)
            gold_high.append(end)

    print("\nGold pickup")
    print(f"Reconstructed: {len(known)} | unknown: {n - len(known)}")
    print("P1 wins with unknown pickup time:", sum(g.won and g.gold is None for g in games))
    print("Mean pickup turn, reconstructed only:", avg([g.gold for g in known]))
    print("Mean time spent before pickup or game end, all games:")
    print(f"  [{avg(gold_low)}, {avg(gold_high)}] turns (bounds, not a confidence interval)")
    # Ограничиваем РЕАЛЬНО потраченное время общим горизонтом.
    # Проигрыш завершает наблюдаемый этап, продолжение игры не моделируется.
    low_tau = avg([min(t, TAU) for t in gold_low])
    high_tau = avg([min(t, TAU) for t in gold_high])
    print(f"Mean spent on gold, capped at {TAU}: [{low_tau}, {high_tau}]")

    # Поражение реально завершает соревновательную игру. Считаем его
    # отдельным исходом. Не добавляем нули за неизвестное начало этапа.
    wins = [t for t, won in post_gold if won]
    print("\nFort phase after reconstructed pickup (P1 win = proxy for capture)")
    print(f"Starts: {len(post_gold)} | wins: {len(wins)} | losses: {len(post_gold)-len(wins)}")
    print("Mean turns to victory, wins only:", avg(wins))
    print("Mean turns until game end, both outcomes:", avg([t for t, _ in post_gold]))
    print(f"Mean time after pickup, capped at {TAU}:", avg([min(t, TAU) for t, _ in post_gold]))
    if post_gold:
        by_tau = sum(t <= TAU for t in wins)
        print(f"Victory within {TAU} turns of pickup: {by_tau}/{len(post_gold)} = {by_tau/len(post_gold):.2%}")
    print("Loss stops play. No assumption of independent censoring for PvP.")


def report_complete(times):
    demo = censoring_demo(times)
    print("Mode: treasureSearch | complete pickup times")
    print("Games:", demo["complete"])
    print("Full mean:", num(demo["full_mean"]))
    print(f"\nIndependent censoring demo | limits 20/40/60 | seed {SEED}")
    print(f"Events: {demo['events']} | censored: {demo['censored']}")
    print("Success-only mean:", num(demo["success_only"]))
    print(f"Reference RMST at {TAU}:", num(demo["true_rmst"]))
    print(f"Kaplan-Meier RMST at {TAU}:", num(demo["km_rmst"]))


def parse_logs(source):
    games, times = [], []
    skipped = 0
    for name, text in read_logs(source):
        try:
            if isinstance(text, Exception):
                raise ValueError(str(text))
            if "Found treasure in:" in text and " WON!" not in text:
                hits = re.findall(r"Found treasure in:\s*(\d+)\s*$", text, re.MULTILINE)
                if len(hits) != 1 or text.count("Found treasure in:") != 1:
                    raise ValueError("ambiguous treasure time")
                times.append(int(hits[0]))
            else:
                games.append(parse_game(text))
        except ValueError as error:
            skipped += 1
            if skipped <= 5:
                print(f"Skipping {name}: {error}")
    print("Unreadable/incomplete logs excluded:", skipped)
    if times and games:
        raise ValueError("Mixed treasureSearch and multiPlayer logs. Use one series per folder.")
    if not times and not games:
        raise ValueError("No usable logs. Select the directory containing the TXT files or its ZIP.")
    if times:
        report_complete(times)
    else:
        report_multiplayer(games)


def main():
    parser = argparse.ArgumentParser(description="Player 1 search statistics. One experiment per run.")
    parser.add_argument("--logs_dir", default="logs/logs_algo", help="Folder of .txt game logs or ZIP")
    source = resolve_logs_dir(parser.parse_args().logs_dir)
    if not (source.is_dir() or (source.is_file() and source.suffix.lower() == ".zip")):
        parser.error(f"Cannot find log directory or ZIP: {source}")
    print("Source:", source)
    try:
        parse_logs(source)
    except (ValueError, OSError, BadZipFile) as error:
        parser.error(str(error))


if __name__ == "__main__":
    main()
