#!/usr/bin/env python3
"""Lets two players join a real server with the finished jar, and play together: they share a scoop, merge starters, carve
a loaf and bring a Dough Blob home. Run ./build-all.sh first.

    python3 tools/test_multiplayer.py --accept-eula [--only 26.4]

The players are real games without a screen, see RemotePlayer in common/src/playtest. Their logs and pictures are in
<loader>/runs/<version>-<name>. Every version uses another mod loader, so each kind of networking gets its turn.
"""
import argparse
import os
import re
import shutil
import signal
import subprocess
import sys
import time
from pathlib import Path

from test_jars import (BLOB, BUILD, CONFIG, DAY, JAR, LOAF, RAW, ROOT, Checks, Server, World, Y, clean, difference, free_port, install, java, number, prepare, properties)

PORT = free_port()
GAMES = {"1.20.1": "forge", "1.21.1": "neoforge", "newest": "fabric"}


class Player:
    """A game that is steered through a file."""

    def __init__(self, name, loader, target):
        self.name = name
        self.folder = ROOT / loader / "runs" / f"{target}-{name}"
        shutil.rmtree(self.folder, ignore_errors=True)
        self.folder.mkdir(parents=True)
        (self.folder / "options.txt").write_text("pauseOnLostFocus:false\nonboardAccessibility:false\ntutorialStep:none\nskipMultiplayerWarning:true\njoinedFirstServer:true\n")
        self.log = self.folder / "playtest.log"
        self.asked = 0
        command = ["xvfb-run", "-a", "-s", "-screen 0 1280x720x24", "./gradlew", f":{loader}:runClient", f"-Pmc={target}", "-Pplaytest", f"-Pplaytest_player={name}",
                   f"-Pplaytest_server=127.0.0.1:{PORT}", "--project-cache-dir", f".gradle/{target}-{name}", "--console=plain"]
        environment = {**os.environ, "JAVA_HOME": str(Path(java(25)).parent.parent), "LIBGL_ALWAYS_SOFTWARE": "1", "SDL_VIDEO_FORCE_EGL": "1", "SDL_VIDEODRIVER": "x11"}
        self.process = subprocess.Popen(command, cwd=ROOT, stdout=open(self.log, "w"), stderr=subprocess.STDOUT, env=environment, start_new_session=True)

    def ask(self, command, seconds=60):
        with open(self.folder / "commands.txt", "a", encoding="utf-8") as file:
            file.write(command + "\n")
        deadline = time.time() + seconds
        while time.time() < deadline:
            answer = re.search(rf"ANSWER {self.asked} (.*)", self.log.read_text(errors="replace"))
            if answer:
                self.asked += 1
                if answer[1].startswith("ERROR"):
                    raise RuntimeError(f"{self.name}: {command}: {answer[1]}")
                return answer[1].strip()
            if self.process.poll() is not None:
                break
            time.sleep(0.2)
        raise RuntimeError(f"{self.name} does not answer to {command!r}, see {self.log}")

    def end(self):
        if self.process.poll() is None:
            os.killpg(self.process.pid, signal.SIGTERM)

    def complaints(self):
        return [line for line in self.log.read_text(errors="replace").splitlines()
                if re.search(r"\b(WARN|ERROR|FATAL)\b", line) and re.search(r"startersdelight|Starter's Delight", line) and "playtest" not in line]


def play(checks, world, alice, bob):
    server = world.server
    server.do("forceload add 0 0 15 15")
    checks.wait("the world loads", lambda: server.test(f"if loaded 8 {Y} 8"))

    def hold(player, item):
        server.run(f"clear {player.name}")
        if item:
            server.do(f"item replace entity {player.name} hotbar.0 with {item}")
        time.sleep(1)  # until the player's own game knows

    def held(player):
        return server.data(f"entity {player.name} SelectedItem") or {}

    def contents(x, z=4):
        return (server.data(f"block {x} {Y} {z}") or {}).get("contents", {})

    def starter(name, strain, days):
        return {"contents": {"stage": "starter", "culture": {"strain": strain, "age": days * DAY, "name": name}, "fill": 4}}

    world.set(2, Y, 4, JAR, starter("Bubbles", "meadow", 10))
    world.set(4, Y, 4, JAR, {"contents": {**starter("Cinder", "ember", 20)["contents"], "fill": 2}})
    world.set(6, Y, 4, JAR, {"contents": {"stage": "batter", "fill": 2, "keeper": "Bob"}})
    world.set(8, Y, 4, f"{RAW}[facing=north,rise=2]", {"loaf": {**LOAF, "pattern": 0}})
    server.do(f"tp Alice 3.5 {Y} 2.5 0 40")
    server.do(f"tp Bob 5.5 {Y} 2.5 0 40")
    checks.wait("both players see the same jars", lambda: all(player.ask(f"mood {x} {Y} 4") == mood for player in (alice, bob)
                                                             for x, mood in [(2, "happy"), (4, "happy"), (6, "batter")]))

    def give_scoop():
        hold(alice, "minecraft:bowl")
        hold(bob, None)
        alice.ask(f"use 2 {Y} 4")
        checks.wait("Alice takes a scoop", lambda: world.remembered(held(alice)).get("scooped_by") == "Alice")
        alice.ask("drop")
        server.do(f"tp Bob 3.5 {Y} 2.5 0 40")
        # Straight to Bob, before Alice takes it back
        checks.wait("it lies on the ground", lambda: server.test("if entity @e[type=item]"))
        server.do(f"tp Alice 12.5 {Y} 2.5")
        server.run(f"execute as @e[type=item] run data merge entity @s {{PickupDelay:0s}}")
        server.run("execute as @e[type=item] run tp @s Bob")
        checks.wait("Bob picks it up", lambda: held(bob).get("id") == "startersdelight:starter_bowl")
        server.do(f"tp Alice 3.5 {Y} 2.5 0 40")
        server.do(f"tp Bob 5.5 {Y} 2.5 0 40")
        time.sleep(1)

    give_scoop()
    bob.ask(f"use 6 {Y} 4")
    checks.wait("a gift remembers who gave it", lambda: contents(6).get("culture", {}).get("gift_from") == "Alice")
    gift = contents(6)["culture"]
    checks.check("a gift keeps its name and age", gift["name"] == "Bubbles" and 10 * DAY <= gift["age"] < 10 * DAY + 2000, str(gift))
    give_scoop()
    bob.ask(f"use 4 {Y} 4")
    time.sleep(1)
    checks.check("merging asks first", "second_strain" not in contents(4)["culture"], str(contents(4)))
    bob.ask(f"use 4 {Y} 4")
    checks.wait("two starters become one", lambda: not difference(contents(4), {"culture": {
        "strain": "ember", "second_strain": "meadow", "name": "Cinder", "parents": [{"name": "Cinder", "strain": "ember"}, {"name": "Bubbles", "strain": "meadow"}]}}))
    checks.check("with the average age", 15 * DAY <= contents(4)["culture"]["age"] < 16 * DAY, str(contents(4)))

    # Both want to carve the same loaf, but only one can
    server.do(f"tp Alice 7.5 {Y} 2.5 0 40")
    server.do(f"tp Bob 9.5 {Y} 2.5 0 40")
    for player in (alice, bob):
        hold(player, "minecraft:shears")
        player.ask(f"use 8 {Y} 4")
        checks.wait(f"{player.name} can draw a pattern", lambda: player.ask("screen") == "ScoringScreen", 20)
    alice.ask("press screen.startersdelight.preset")
    for _ in range(2):
        bob.ask("press screen.startersdelight.preset")
    time.sleep(1)  # the button to carve wakes up a moment later
    alice.ask("press screen.startersdelight.carve")
    checks.wait("Alice carves the loaf", lambda: server.data(f"block 8 {Y} 4").get("loaf", {}).get("pattern", 0) != 0)
    pattern = server.data(f"block 8 {Y} 4")["loaf"]["pattern"]
    bob.ask("press screen.startersdelight.carve")
    time.sleep(2)
    checks.check("nobody can carve it again", server.data(f"block 8 {Y} 4")["loaf"]["pattern"] == pattern)
    worn = [str(held(player)) for player in (alice, bob)]
    checks.check("only her shears got used", all(bool(re.search("[dD]amage': [1-9]", tool)) == used for tool, used in zip(worn, (True, False))), str(worn))
    for player in (alice, bob):
        player.ask("screenshot together")

    server.do(f"summon {BLOB} 12.5 {Y} 4.5 {{NoAI:1b,culture:{{strain:\"bog\",name:\"Swampy\",age:{30 * DAY}L}},size:1,meals:0}}")
    server.do(f"tp Alice 11.5 {Y} 2.5 0 40")
    server.do(f"tp Bob 13.5 {Y} 2.5 0 40")
    hold(bob, "startersdelight:flour 4")
    hold(alice, "startersdelight:starter_jar")
    blob = f"entity @e[type={BLOB},limit=1]"
    alice.ask("interact")
    time.sleep(1)
    checks.check("a wild Dough Blob stays out of the jar", server.data(blob) is not None)
    for meal in range(1, 4):
        bob.ask("interact")
        checks.wait(f"Bob feeds it meal {meal}", lambda: server.data(blob).get("meals") == meal, 20)
    alice.ask("interact")
    checks.wait("Alice catches it", lambda: server.data(blob) is None)
    caught = held(alice)
    checks.check("it is still the same starter", not difference(world.remembered(caught), {"jar": {"stage": "starter", "fill": 4, "culture": {"strain": "bog", "name": "Swampy", "age": 30 * DAY}}}), str(caught))
    alice.ask(f"use 12 {Y - 1} 4")
    checks.wait("it is home again", lambda: contents(12).get("culture", {}).get("name") == "Swampy")
    checks.wait("Bob sees that", lambda: bob.ask(f"mood 12 {Y} 4") == "happy")

    # The server says they get hungry after one day. The players' own files still say three.
    hold(alice, None)
    server.do(f"loot give Alice mine 12 {Y} 4")
    checks.wait("Alice picks up the jar", lambda: held(alice).get("id") == JAR)
    world.pass_days(1.2)
    tooltip = []
    checks.wait("tooltips follow the settings of the server", lambda: tooltip.append(alice.ask("tooltip 0")) or "Hungry" in tooltip[-1], 30)
    print(f"{checks.name}: {tooltip[-1]}", flush=True)


def test(checks, loader, target, minecraft, jar):
    folder, start, mods, version = install(loader, minecraft)
    clean(folder)
    prepare(folder, PORT, [*mods, jar])
    (folder / "config").mkdir()
    (folder / CONFIG).write_text("hungryAfterDays = 1.0\nmutationChance = 0.0\n")
    players = []
    server = Server(minecraft, folder, start)
    try:
        server.wait_until_started()
        for name in ("Alice", "Bob"):
            players.append(Player(name, loader, target))
            joined = time.time() + 600
            while f"{name} joined the game" not in "\n".join(server.log):
                if time.time() > joined or players[-1].process.poll() is not None:
                    raise RuntimeError(f"{name} did not join, see {players[-1].log}")
                time.sleep(1)
            players[-1].ask("hello", 120)
        play(checks, World(server), *players)
        for player in players:
            player.ask("quit")
        for player in players:
            player.process.wait(120)
        server.stop()
    finally:
        for player in players:
            player.end()
        if server.process.poll() is None:
            server.process.kill()
    for who, complaints in [("the server", server.complaints()), *((player.name, player.complaints()) for player in players)]:
        checks.check(f"a quiet log for {who}", not complaints, "\n".join(complaints[:10]))
    print(f"{'FAILED' if checks.failures else 'OK'}: {checks.name} ({version}): {checks.passed} checks passed, {len(checks.failures)} failures", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--accept-eula", action="store_true", required=True)
    parser.add_argument("--only", metavar="VERSION")
    options = parser.parse_args()
    mod_version = properties((ROOT / "gradle.properties").read_text())["mod_version"]
    newest = max((file.stem for file in (ROOT / "versions").glob("*.properties")), key=number)
    failures = []
    for target, loader in GAMES.items():
        target = newest if target == "newest" else target
        if options.only and options.only != target:
            continue
        values = properties((ROOT / f"versions/{target}.properties").read_text())
        checks = Checks(f"two players on {loader} {target}")
        try:
            test(checks, loader, target, values["minecraft_version"], BUILD / "release" / f"starters-delight-{loader}-{values['minecraft_label']}-{mod_version}.jar")
        except Exception as problem:
            print(f"FAILED: {checks.name}: {problem}", flush=True)
            checks.failures.append(str(problem))
        failures += checks.failures
    print("\n".join(failures) or "OK")
    sys.exit(bool(failures))


if __name__ == "__main__":
    main()
