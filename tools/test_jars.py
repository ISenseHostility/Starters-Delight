#!/usr/bin/env python3
"""Puts the finished jars on real servers and checks through the console that the mod does what the README says.

    ./build-all.sh && python3 tools/test_jars.py --accept-eula
    python3 tools/test_jars.py --accept-eula --only forge-1.20.1 --only fabric-26.4

--only takes <loader>-<version>, with a file from versions/ or one exact Minecraft version. Every jar runs on every
Minecraft version it is for, with the newest mod loader. A world made with the last release (see releases.json) has to
survive the update. Servers, worlds and logs are in build/servers. --accept-eula: https://aka.ms/MinecraftEULA
"""
import argparse
import json
import os
import queue
import re
import shutil
import socket
import subprocess
import sys
import threading
import time
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
BUILD = ROOT / "build"
SERVERS = BUILD / "servers"
DOWNLOADS = BUILD / "downloads"
DAY = 24000
CATCH, HUNGRY, SOUR, ESCAPE, RISE = 2, 3, 6, 9, 0.5  # days, the defaults from the README
PATIENCE = 180  # seconds to wait for something that takes a few
Y = -60  # on top of the grass of a flat world
OLDEST = ("0.2.1", "acb1592")  # the last version from before releases.json, only for NeoForge 1.21.1
OLD_FRIEND = "farmers-delight:XTVZDOol"  # 0.2.1 could not run without Farmer's Delight
NEOFORGE_1201 = "47.1.106"
git_lock = threading.Lock()
locks = {}  # one for every server folder and every old world, so that nobody else uses it
worlds_made = set()


# ---------------------------------------------------------------- downloads and installations

def fetch(url):
    for attempt in range(5):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "mod-test"}), timeout=60) as answer:
                return answer.read()
        except OSError:
            if attempt == 4:
                raise
            time.sleep(15 * (attempt + 1))


def download(url, name=None):
    path = DOWNLOADS / (name or url.rsplit("/", 1)[1])
    if not path.exists():
        DOWNLOADS.mkdir(parents=True, exist_ok=True)
        part = path.with_name(f"{path.name}.{threading.get_ident()}.part")
        part.write_bytes(fetch(url))
        part.rename(path)
    return path


def modrinth(coordinate):
    """The jar of a mod, from <project>:<version id>."""
    version = coordinate.split(":")[1]
    return download(json.loads(fetch(f"https://api.modrinth.com/v2/version/{version}"))["files"][0]["url"], f"{version}.jar")


def number(version):
    return [int(part) for part in re.findall(r"\d+", version)]


def newest(metadata, matches):
    versions = [v for v in re.findall(r"<version>([^<]+)", fetch(metadata).decode()) if matches(v)]
    return max(versions, key=number)


def free_port():
    with socket.socket() as probe:
        probe.bind(("127.0.0.1", 0))
        return probe.getsockname()[1]


def java(release):
    for folder in [Path(os.environ.get("JAVA_HOME", "/nowhere")), *sorted(Path("/usr/lib/jvm").glob("*"))]:
        info = folder / "release"
        if info.exists() and re.search(rf'JAVA_VERSION="{release}[."]', info.read_text()):
            return str(folder / "bin/java")
    sys.exit(f"Java {release} is missing")


def java_for(minecraft):
    return java(17 if minecraft == "1.20.1" else 21 if minecraft.startswith("1.") else 25)


def install(loader, minecraft):
    """Installs a server once. Returns its folder, the arguments that start it, the mods it needs and its version."""
    with lock(f"install {loader} {minecraft}"):
        return install_alone(loader, minecraft)


def install_alone(loader, minecraft):
    mods = []
    if loader == "fabric":
        meta = "https://meta.fabricmc.net/v2/versions"
        version = next(v["version"] for v in json.loads(fetch(f"{meta}/loader")) if v["stable"])
        installer = next(v["version"] for v in json.loads(fetch(f"{meta}/installer")) if v["stable"])
        maven = "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api"
        api = newest(f"{maven}/maven-metadata.xml", lambda v: v.endswith(f"+{minecraft}"))
        mods.append(download(f"{maven}/{api}/fabric-api-{api}.jar"))
        folder = SERVERS / f"fabric-{minecraft}-{version}"
        folder.mkdir(parents=True, exist_ok=True)
        jar = download(f"{meta}/loader/{minecraft}/{version}/{installer}/server/jar", f"fabric-server-{minecraft}-{version}.jar")
        return folder, ["-jar", str(jar)], mods, f"{version}, Fabric API {api}"
    if loader == "forge" or minecraft == "1.20.1":
        group = "minecraftforge" if loader == "forge" else "neoforged"
        site = "https://maven.minecraftforge.net" if loader == "forge" else "https://maven.neoforged.net/releases"
        maven = f"{site}/net/{group}/forge"
        version = f"1.20.1-{NEOFORGE_1201}" if loader == "neoforge" else newest(f"{maven}/maven-metadata.xml", lambda v: v.startswith(f"{minecraft}-"))
        installer = f"{maven}/{version}/forge-{version}-installer.jar"
    else:
        maven = "https://maven.neoforged.net/releases/net/neoforged/neoforge"
        numbers = number(minecraft)
        line = ".".join(map(str, numbers[1:] if numbers[0] == 1 else (numbers + [0])[:3])) + "."
        version = newest(f"{maven}/maven-metadata.xml", lambda v: v.startswith(line) and "alpha" not in v and "+" not in v)
        installer = f"{maven}/{version}/neoforge-{version}-installer.jar"
    folder = SERVERS / f"{loader}-{minecraft}-{version}"
    done = folder / "installed"
    if not done.exists():
        folder.mkdir(parents=True, exist_ok=True)
        jar = download(installer)
        for attempt in range(5):
            result = subprocess.run([java_for(minecraft), "-jar", str(jar), "--installServer"], cwd=folder, capture_output=True, text=True)
            if result.returncode == 0:
                break
            if attempt == 4:
                raise RuntimeError(f"Cannot install {loader} {version}: {result.stdout[-2000:]}")
            time.sleep(60)
        done.touch()
    arguments = [path for path in folder.rglob("unix_args.txt")]
    if arguments:
        start = [f"@{arguments[0].relative_to(folder)}"]
    else:
        start = ["-jar", next(folder.glob("*shim.jar")).name]
    return folder, start, mods, version


def released_jars(version, commit, target):
    """Builds the jars of an earlier release again from its commit."""
    folder = BUILD / "old-jars" / version
    with git_lock:
        done = folder / f"{target}.done"
        if not done.exists():
            source = BUILD / "old-source" / version
            if not source.exists():
                subprocess.run(["git", "worktree", "prune"], cwd=ROOT, check=True)
                subprocess.run(["git", "worktree", "add", "--force", "--detach", str(source), commit], cwd=ROOT, check=True, capture_output=True)
            print(f"building {version} for {target}", flush=True)
            wanted = [":assemble"] if version == OLDEST[0] else ["assemble", f"-Pmc={target}"]
            home = Path(java(21 if version == OLDEST[0] else 25)).parent.parent
            subprocess.run(["./gradlew", *wanted, "--console=plain", "-q"], cwd=source, check=True, stdout=subprocess.DEVNULL, env={**os.environ, "JAVA_HOME": str(home)})
            folder.mkdir(parents=True, exist_ok=True)
            for jar in source.glob("build/libs/*.jar" if version == OLDEST[0] else f"*/build/{target}/libs/*.jar"):
                if "sources" not in jar.name and jar.name.startswith("starters-delight-"):
                    shutil.copy(jar, folder)
            done.touch()
    return folder


# ---------------------------------------------------------------- the text format of Minecraft's data

def snbt(text):
    """Turns the answer of a /data command into Python values. Numbers lose their type."""
    position = 0

    def skip():
        nonlocal position
        while position < len(text) and text[position] in " ,;\n":
            position += 1

    def word():
        nonlocal position
        if text[position] in "\"'":
            quote, result = text[position], ""
            position += 1
            while text[position] != quote:
                position += text[position] == "\\"
                result += text[position]
                position += 1
            position += 1
            return result
        start = position
        while position < len(text) and text[position] not in " ,;:{}[]\n":
            position += 1
        return text[start:position]

    def value():
        nonlocal position
        skip()
        if text[position] == "{":
            position += 1
            result = {}
            while skip() or text[position] != "}":
                key = word()
                skip()
                position += 1  # the colon
                result[key] = value()
            position += 1
            return result
        if text[position] == "[":
            position += 1
            if re.match(r"[BIL];", text[position:]):
                position += 2
            result = []
            while skip() or text[position] != "]":
                result.append(value())
            position += 1
            return result
        quoted = text[position] in "\"'"
        plain = word()
        if quoted:
            return plain
        if plain in ("true", "false"):
            return int(plain == "true")
        if re.fullmatch(r"-?[\d.]+(E-?\d+)?[bslfdBSLFD]?", plain):
            digits = plain.rstrip("bslfdBSLFD")
            return int(digits) if re.fullmatch(r"-?\d+", digits) else float(digits)
        return plain

    return value()


def write_snbt(value):
    if isinstance(value, dict):
        return "{" + ",".join(f"{json.dumps(key)}:{write_snbt(entry)}" for key, entry in value.items()) + "}"
    if isinstance(value, list):
        return "[" + ",".join(map(write_snbt, value)) + "]"
    if isinstance(value, str):
        return json.dumps(value)
    if isinstance(value, bool):
        return "1b" if value else "0b"
    return f"{value}L" if isinstance(value, int) and abs(value) > 2 ** 31 - 1 else str(value)


def difference(actual, expected, path=""):
    """What is missing or different in the actual data. More than expected is fine."""
    if isinstance(expected, dict) and isinstance(actual, dict):
        found = [difference(actual.get(key), value, f"{path}.{key}") for key, value in expected.items()]
        return "; ".join(filter(None, found))
    if isinstance(expected, list) and isinstance(actual, list) and len(expected) == len(actual):
        return "; ".join(filter(None, (difference(a, b, f"{path}[{i}]") for i, (a, b) in enumerate(zip(actual, expected)))))
    if isinstance(expected, float) and isinstance(actual, (int, float)):
        return "" if abs(actual - expected) < 0.01 else f"{path} is {actual} instead of {expected}"
    return "" if actual == expected else f"{path} is {actual!r} instead of {expected!r}"


# ---------------------------------------------------------------- a running server

class Server:
    """A real server that takes commands through its console."""

    def __init__(self, minecraft, folder, start, memory="1536M"):
        self.minecraft = minecraft
        self.folder = folder
        self.lines = queue.Queue()
        self.log = []
        self.marks = 0
        self.process = subprocess.Popen([java_for(minecraft), f"-Xmx{memory}", *start, "nogui"], cwd=folder, text=True, errors="replace",
                                        stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, bufsize=1)
        threading.Thread(target=self.listen, daemon=True).start()

    def listen(self):
        with open(self.folder / "console.log", "a", encoding="utf-8") as file:
            for line in self.process.stdout:
                file.write(line)
                file.flush()
                self.log.append(line.rstrip())
                self.lines.put(line.rstrip())
        self.lines.put(None)

    def expect(self, pattern, seconds):
        """Reads the log up to a line that matches, and returns everything before it."""
        deadline = time.time() + seconds
        before = []
        while True:
            try:
                line = self.lines.get(timeout=max(0.01, deadline - time.time()))
            except queue.Empty:
                raise RuntimeError(f"Waited {seconds} seconds for {pattern!r}. Last lines: " + "\n".join(self.log[-15:])) from None
            if line is None:
                raise RuntimeError("The server stopped: " + "\n".join(self.log[-40:]))
            if re.search(pattern, line):
                return before
            before.append(line)

    def wait_until_started(self):
        self.expect(r"Done \([\d.,]+s\)!", 900)
        return self

    def run(self, command):
        """Runs a command and returns what the server says about it."""
        self.marks += 1
        self.process.stdin.write(f"{command}\nsay mark-{self.marks}-\n")
        self.process.stdin.flush()
        return "\n".join(self.expect(rf"mark-{self.marks}-", 120))

    def do(self, command):
        """Runs a command that has to work."""
        answer = self.run(command)
        if re.search(r"<--\[HERE\]|Unknown|Incorrect|Invalid|No entity|not loaded|Could not|Unable", answer):
            raise RuntimeError(f"{command}\n{answer}")
        return answer

    def test(self, condition):
        answer = self.run(f"execute {condition}")
        if "Test passed" in answer:
            return True
        if "Test failed" in answer:
            return False
        raise RuntimeError(f"{condition}\n{answer}")

    def data(self, target, prefix=""):
        """The data of 'block x y z' or 'entity @e[...]', or None."""
        found = re.search(r"has the following (?:block|entity) data: (.*)", self.run(f"{prefix}data get {target}"))
        return snbt(found[1]) if found else None

    def stop(self):
        self.process.stdin.write("stop\n")
        self.process.stdin.flush()
        try:
            self.process.wait(120)
        except subprocess.TimeoutExpired:
            self.process.kill()
            raise RuntimeError("The server did not stop") from None

    def complaints(self):
        """Warnings and errors about this mod."""
        found = []
        error = False
        for line in self.log:
            starts = re.search(r"\b(INFO|DEBUG|WARN|ERROR|FATAL)\b", line)
            if starts:
                error = starts[1] in ("WARN", "ERROR", "FATAL")
            # NeoForge lists every mod that was updated since the world was last open
            if re.search(r"startersdelight \(version \S+ -> \S+\)", line):
                continue
            if error and re.search(r"startersdelight|Starter's Delight|starters-delight", line):
                found.append(line)
        return found


# ---------------------------------------------------------------- things to put into the world

BUBBLES = {"strain": "ember", "second_strain": "frost", "mutation": "hardy", "age": 40 * DAY + 5, "name": "Bubbles", "caught_by": "Steve",
           "origin": "minecraft:nether_wastes", "gift_from": "Alex", "parents": [{"name": "Cinder", "strain": "ember"}, {"strain": "frost"}]}
SCOOP = {**BUBBLES, "age": 40 * DAY}
LOAF = {"strain": "bog", "second_strain": "meadow", "mutation": "potent", "maturity": "heirloom", "starter_name": "Swampy", "pattern": 1746410390481618072}
STENCIL = 7378697629483820646
JAR, RAW, BAKED = "startersdelight:starter_jar", "startersdelight:raw_sourdough_loaf", "startersdelight:sourdough_loaf"
BLOB = "startersdelight:dough_blob"


class World:
    """Commands that look different in every Minecraft version."""

    def __init__(self, server):
        self.server = server
        self.old = server.minecraft == "1.20.1"

    def item(self, name, count=1, slot=None, **remembers):
        stack = {"id": f"startersdelight:{name}" if ":" not in name else name}
        text = "{" + (f"Slot:{slot}b," if slot is not None else "") + f'id:"{stack["id"]}",' + (f"Count:{count}b" if self.old else f"count:{count}")
        if remembers and self.old:
            text += ",tag:" + write_snbt({"startersdelight": remembers})
        elif remembers:
            text += ",components:" + write_snbt({f"startersdelight:{key}": value for key, value in remembers.items()})
        return text + "}"

    def put(self, spot, slot, name, count=1, **remembers):
        """Puts an item into a container the way a player does. Furnaces need that to start cooking."""
        name = f"startersdelight:{name}"
        if self.old:
            text = name + (write_snbt({"startersdelight": remembers}) if remembers else "")
        else:
            text = name + "[" + ",".join(f"startersdelight:{key}={write_snbt(value)}" for key, value in remembers.items()) + "]"
        self.server.do(f"item replace block {spot} container.{slot} with {text} {count}")

    def remembered(self, stack):
        """What an item remembers, in the same form for every version."""
        if self.old:
            return stack.get("tag", {}).get("startersdelight", {})
        return {key.split(":")[1]: value for key, value in stack.get("components", {}).items() if key.startswith("startersdelight:")}

    def slots(self, x, y, z):
        data = self.server.data(f"block {x} {y} {z}") or {}
        return {stack["Slot"]: stack for stack in data.get("Items", [])}

    def set(self, x, y, z, block, data=None, dimension=None):
        where = f"execute in {dimension} run " if dimension else ""
        self.server.run(f"{where}setblock {x} {y} {z} air")
        self.server.do(f"{where}setblock {x} {y} {z} {block}{write_snbt(data) if data else ''}")

    def mood(self, x, y, z, mood, dimension="minecraft:overworld"):
        return self.server.test(f"in {dimension} if block {x} {y} {z} {JAR}[mood={mood}]")

    def pass_days(self, days):
        self.server.do(f"time add {round(days * DAY)}")
        time.sleep(0.2)


class Checks:
    def __init__(self, name):
        self.name = name
        self.passed = 0
        self.failures = []

    def check(self, what, good, details=""):
        if good:
            self.passed += 1
        else:
            self.failures.append(f"{what} {details}".strip())
            print(f"FAILED: {self.name}: {what} {details}", flush=True)

    def wait(self, what, condition, seconds=PATIENCE):
        """Passes as soon as the condition is true."""
        deadline = time.time() + seconds
        while True:
            result = condition()
            if result or time.time() > deadline:
                self.check(what, result)
                return result
            time.sleep(0.5)


# ---------------------------------------------------------------- what has to survive a restart and an update

def place_keepsakes(world, z, new=False):
    """One of everything, some of it in a chest. new: also what 0.2.1 did not have."""
    server = world.server
    now = {"stage": "starter", "culture": BUBBLES, "clock": 3000, "fill": 3}
    world.set(0, Y, z, JAR, {"contents": now})
    world.set(2, Y, z, JAR, {"contents": {"stage": "water", "fill": 2}})
    world.set(4, Y, z, JAR, {"contents": {"stage": "batter", "fill": 2, "keeper": "Steve"}})
    world.set(6, Y, z, f"{RAW}[facing=west,rise=0]", {"loaf": LOAF, "risen_ticks": 1000.0})
    world.set(8, Y, z, f"{RAW}[facing=east,rise=2]", {"loaf": LOAF})
    world.set(10, Y, z, f"{BAKED}[facing=south,eaten=1]", {"loaf": LOAF})
    items = [world.item("starter_jar", slot=0, jar=now), world.item("starter_bowl", 2, 1, culture=SCOOP, scooped_by="Steve"),
             world.item("raw_sourdough_loaf", 3, 2, loaf=LOAF), world.item("raw_sourdough_loaf", 1, 3, loaf=LOAF, risen={}),
             world.item("sourdough_loaf", 5, 4, loaf=LOAF), world.item("sourdough_slice", 7, 5, loaf={**LOAF, "pattern": 0}),
             world.item("scoring_stencil", 1, 6, stencil=STENCIL), world.item("starter_jar", 4, 7)]
    if new:
        items.append(world.item("sourdough_pancakes", 3, 8, loaf={**LOAF, "pattern": 0}))
    world.set(12, Y, z, "minecraft:chest")
    server.do(f"data merge block 12 {Y} {z} {{Items:[{','.join(items)}]}}")
    server.do(f"summon {BLOB} 14.5 {Y} {z}.5 {{NoAI:1b,Tags:[\"keepsake\"],culture:{write_snbt(BUBBLES)},size:3,meals:2}}")
    time.sleep(2)  # so that every clock has started


def check_keepsakes(checks, world, z, when, new=False):
    server = world.server
    young = {key: value for key, value in BUBBLES.items() if key != "age"}

    def block(x, what, block, expected):
        data = server.data(f"block {x} {Y} {z}")
        problem = difference(data, expected) if data else "it is gone"
        checks.check(f"{when}: {what}", not problem and server.test(f"if block {x} {Y} {z} {block}"), problem)
        return data or {}

    jar = block(0, "the jar", f"{JAR}[mood=happy,fill=3]", {"contents": {"stage": "starter", "fill": 3, "culture": young}})
    contents = jar.get("contents", {})
    age, clock = contents.get("culture", {}).get("age", 0), contents.get("clock", 0)
    # Both only moved on with the world, by the same amount
    checks.check(f"{when}: the age of the jar", BUBBLES["age"] <= age < BUBBLES["age"] + DAY and age - BUBBLES["age"] == clock - 3000, f"age {age}, clock {clock}")
    block(2, "the jar of water", f"{JAR}[mood=water]", {"contents": {"stage": "water"}})
    block(4, "the batter", f"{JAR}[mood=batter]", {"contents": {"stage": "batter", "keeper": "Steve"}})
    raw = block(6, "the rising loaf", f"{RAW}[facing=west]", {"loaf": LOAF})
    checks.check(f"{when}: how far the loaf has risen", 1000 <= raw.get("risen_ticks", 0) < 1000 + DAY / 2, str(raw))
    block(8, "the risen loaf", f"{RAW}[facing=east,rise=2]", {"loaf": LOAF})
    block(10, "the bread", f"{BAKED}[facing=south,eaten=1]", {"loaf": LOAF})
    chest = world.slots(12, Y, z)
    count = "Count" if world.old else "count"
    for slot, name, amount, expected in [
            (0, "starter_jar", 1, {"jar": {"stage": "starter", "fill": 3, "clock": 3000, "culture": BUBBLES}}), (1, "starter_bowl", 2, {"culture": SCOOP, "scooped_by": "Steve"}),
            (2, "raw_sourdough_loaf", 3, {"loaf": LOAF}), (3, "raw_sourdough_loaf", 1, {"loaf": LOAF, "risen": {}}), (4, "sourdough_loaf", 5, {"loaf": LOAF}),
            (5, "sourdough_slice", 7, {"loaf": {key: value for key, value in LOAF.items() if key != "pattern"}}), (6, "scoring_stencil", 1, {"stencil": STENCIL}),
            (7, "starter_jar", 4, {}), *([(8, "sourdough_pancakes", 3, {"loaf": {key: value for key, value in LOAF.items() if key != "pattern"}})] if new else [])]:
        stack = chest.get(slot, {})
        problem = difference(world.remembered(stack), expected)
        good = stack.get("id") == f"startersdelight:{name}" and stack.get(count, 1) == amount and not problem
        checks.check(f"{when}: {name} in the chest", good, problem or str(stack))
    blob = server.data(f"entity @e[type={BLOB},tag=keepsake,x=14,y={Y},z={z},distance=..4,limit=1]")
    problem = difference(blob, {"culture": BUBBLES, "size": 3, "meals": 2}) if blob else "it is gone"
    checks.check(f"{when}: the Dough Blob", not problem, problem)


# ---------------------------------------------------------------- the life of a starter

def check_life(checks, world):
    server = world.server
    nether = "minecraft:the_nether"
    places = {"meadow": (40, Y, 8, "minecraft:overworld"), "frost": (72, Y, 8, "minecraft:overworld"),
              "bog": (104, Y, 8, "minecraft:overworld"), "ember": (8, 100, 8, nether)}
    server.do("forceload add 32 0 127 31")
    server.do(f"execute in {nether} run forceload add 0 0 15 15")
    checks.wait("the Nether loads", lambda: server.test(f"in {nether} if loaded 8 100 8"))
    server.do(f"execute in {nether} run fill 3 98 3 13 105 13 glass hollow")  # or the Dough Blob falls into the depths
    server.do(f"fillbiome 64 {Y - 4} 0 79 {Y + 7} 15 minecraft:snowy_plains")
    server.do(f"fillbiome 96 {Y - 4} 0 111 {Y + 7} 15 minecraft:swamp")
    # Next to the one in the meadow
    world.set(39, Y - 1, 8, "stone")
    world.set(39, Y, 8, "comparator[facing=east]")
    for x, y, z, dimension in places.values():
        world.set(x, y - 1, z, "stone", dimension=dimension)
        world.set(x, y, z, JAR, {"contents": {"stage": "batter", "fill": 2, "keeper": "Steve"}}, dimension)

    def all_moods(mood):
        return lambda: all(world.mood(x, y, z, mood, dimension) for x, y, z, dimension in places.values())

    def later(days, mood, what):
        world.pass_days(days)
        time.sleep(2.5)  # they look at the clock once per second
        checks.wait(what, all_moods(mood))
        expected = {"batter": 2, "happy": 4, "hungry": 10, "sour": 15, "empty": 0}[mood]
        checks.wait(f"a comparator reads {expected} from a jar that is {mood}", lambda: server.data(f"block 39 {Y} 8")["OutputSignal"] == expected, 20)

    checks.wait("jars take water and flour", all_moods("batter"))
    time.sleep(2)
    later(CATCH - 0.2, "batter", "it takes two days to catch wild yeast")
    later(0.25, "happy", "wild yeast moves in after two days")
    for strain, (x, y, z, dimension) in places.items():
        data = server.data(f"block {x} {y} {z}", f"execute in {dimension} run ")
        checks.check(f"the biome gives {strain}", not difference(data, {"contents": {"culture": {"strain": strain, "caught_by": "Steve"}}}), str(data))

    # Two that cannot get out: one behind stone, one next to ice
    starter = {"contents": {"stage": "starter", "culture": BUBBLES | {"mutation": "potent"}, "fill": 2}}
    server.do(f"fill 47 {Y - 1} 7 49 {Y + 1} 9 stone")
    world.set(48, Y, 8, JAR, starter)
    world.set(52, Y, 9, "packed_ice")
    world.set(52, Y, 8, JAR, starter)
    checks.wait("ice puts it to sleep", lambda: world.mood(52, Y, 8, "asleep"))

    later(HUNGRY - 0.2, "happy", "it is happy for three days")
    later(0.25, "hungry", "it gets hungry after three days")
    later(SOUR - HUNGRY - 0.2, "hungry", "it stays hungry until day six")
    later(0.2, "sour", "it turns sour after six days")
    later(ESCAPE - SOUR - 0.25, "sour", "it stays in the jar until day nine")
    x, y, z, _ = places["meadow"]
    age = server.data(f"block {x} {y} {z}")["contents"]["culture"]["age"]
    checks.check("a sour starter does not age", SOUR * DAY - 100 <= age <= SOUR * DAY, f"age {age}")
    later(0.3, "empty", "it climbs out after nine days")
    for strain, (x, y, z, dimension) in places.items():
        blob = server.data(f"entity @e[type={BLOB},distance=..24,limit=1]", f"execute in {dimension} positioned {x} {y} {z} run ")
        checks.check(f"the {strain} starter is a Dough Blob now", blob is not None and blob["culture"]["strain"] == strain, str(blob))
    checks.check("stone keeps it in", world.mood(48, Y, 8, "sour"))
    iced = server.data(f"block 52 {Y} 8")["contents"]
    checks.check("ice keeps it in and stops the clock", world.mood(52, Y, 8, "asleep") and iced["culture"]["age"] < BUBBLES["age"] + 200, str(iced))
    for dimension in ("minecraft:overworld", nether):
        server.run(f"execute in {dimension} run kill @e[type={BLOB},tag=!keepsake]")
        server.run(f"execute in {dimension} run kill @e[type=item]")


def check_blob(checks, world):
    server = world.server
    # In cages of two blocks, with the food in the far corner: paths end in the block before that, out of reach
    cages = {34: 1.8, 39: 1.85, 44: 1.9, 49: 1.95}
    for x, far in cages.items():
        server.do(f"fill {x} {Y - 1} 28 {x + 3} {Y + 2} 30 glass hollow")
        server.do(f"summon {BLOB} {x + 1.5} {Y} 29.5 {{Tags:[\"caged{x}\"],culture:{write_snbt(BUBBLES)},size:1,meals:0}}")
        server.do(f"summon item {x + 1 + far - 0.1} {Y} 29.5 {{Tags:[\"treat{x}\"],Item:{world.item('flour')}}}")

    def waiting():
        return [treat for treat in (server.data(f"entity @e[type=item,tag=treat{x},limit=1]") for x in cages) if treat]

    # The treats count the time, so that a slow machine gets as long as a fast one
    checks.wait("a Dough Blob does not stop right in front of its food", lambda: not waiting() or any(treat["Age"] > 400 for treat in waiting()))
    checks.check("they all ate", not waiting() and all(server.data(f"entity @e[type={BLOB},tag=caged{x},limit=1]")["size"] == 2 for x in cages), f"{len(waiting())} did not")
    server.run(f"kill @e[type={BLOB},x=34,y={Y - 1},z=28,dx=20,dy=3,dz=2]")
    server.run("kill @e[type=item]")

    server.do(f"fill 34 {Y - 1} 18 42 {Y + 2} 26 glass hollow")
    server.do(f"fill 35 {Y + 2} 19 41 {Y + 2} 25 air")
    server.do(f"summon {BLOB} 36.5 {Y} 20.5 {{Tags:[\"eater\"],culture:{write_snbt(BUBBLES)},size:1,meals:0}}")
    server.do(f"summon item 40.5 {Y} 24.5 {{Item:{world.item('flour', 3)}}}")
    eater = f"entity @e[type={BLOB},tag=eater,limit=1]"
    checks.wait("a Dough Blob eats food off the ground", lambda: not difference(server.data(eater), {"size": 4, "meals": 3}))
    checks.check("nothing is left of the food", not server.test(f"positioned 38 {Y} 22 if entity @e[type=item,distance=..8]"))
    server.do(f"kill @e[type={BLOB},tag=eater]")
    found = []

    def scoop():
        for index, line in enumerate(server.run(f"execute positioned 38 {Y} 22 as @e[type=item,distance=..8] run data get entity @s").splitlines()):
            match = re.search(r"entity data: (.*)", line)
            if match and "starter_bowl" in match[1]:
                found.append(snbt(match[1]))
        return found

    checks.wait("it leaves a scoop when it dies", scoop)
    if found:
        checks.check("the scoop is still the same starter", not difference(world.remembered(found[-1]["Item"]), {"culture": SCOOP}), str(found[-1]))
        checks.check("nothing destroys the scoop", found[-1].get("Invulnerable") or found[-1].get("PermanentlyInvulnerable") or found[-1].get("permanently_invulnerable"), str(found[-1]))
    server.run("kill @e[type=item]")


def check_bread(checks, world):
    server = world.server
    server.do(f"fill 34 {Y} 2 40 {Y + 2} 4 air")
    plain = {key: value for key, value in LOAF.items() if key != "mutation"}  # Meadow and Bog rise at normal speed
    world.set(34, Y, 3, f"{RAW}[facing=north,rise=0]", {"loaf": plain})
    world.set(38, Y - 1, 3, "magma_block")
    world.set(38, Y, 3, f"{RAW}[facing=north,rise=0]", {"loaf": plain})
    checks.wait("the loaves start to rise", lambda: all("updated" in server.data(f"block {x} {Y} 3") for x in (34, 38)))
    world.pass_days(RISE * 0.55)
    checks.wait("something hot makes it rise twice as fast", lambda: server.test(f"if block 38 {Y} 3 {RAW}[rise=2]"))
    checks.wait("the other one is half done", lambda: server.test(f"if block 34 {Y} 3 {RAW}[rise=1]"))
    world.pass_days(RISE * 0.3)
    time.sleep(2)
    checks.check("it takes all night", server.test(f"if block 34 {Y} 3 {RAW}[rise=1]"))
    world.pass_days(RISE * 0.2)
    checks.wait("it has risen in half a day", lambda: server.test(f"if block 34 {Y} 3 {RAW}[rise=2]"))

    world.set(36, Y, 4, "furnace[facing=south]")
    world.set(38, Y, 5, "furnace[facing=south]")
    server.do(f"loot replace block 36 {Y} 4 container.0 mine 34 {Y} 3")
    world.set(34, Y, 3, f"{RAW}[facing=north,rise=0]", {"loaf": plain})
    server.do(f"loot replace block 38 {Y} 5 container.0 mine 34 {Y} 3")
    for spot in (f"36 {Y} 4", f"38 {Y} 5"):
        server.do(f"item replace block {spot} container.1 with minecraft:coal")
    checks.wait("a furnace bakes it", lambda: 2 in world.slots(36, Y, 4))
    bread = world.slots(36, Y, 4).get(2, {})
    checks.check("bread keeps its name and pattern", bread.get("id") == BAKED and not difference(world.remembered(bread), {"loaf": plain}), str(bread))
    flat = world.slots(38, Y, 5)
    checks.check("a loaf that has not risen does not bake", 2 not in flat and flat.get(0, {}).get("id") == RAW, str(flat))

    # Leftover starter needs no rising. An heirloom scoop of Bubbles and a young one without a name.
    old, young = {**SCOOP, "age": 100 * DAY}, {"strain": "bog"}
    world.set(40, Y, 4, "smoker[facing=south]")
    world.put(f"40 {Y} 4", 0, "starter_bowl", 2, culture=old, scooped_by="Steve")
    server.do(f"item replace block 40 {Y} 4 container.1 with minecraft:coal")
    checks.wait("leftover starter becomes pancakes", lambda: world.slots(40, Y, 4).get(2, {}).get("Count" if world.old else "count") == 2)
    pancakes = world.slots(40, Y, 4).get(2, {})
    expected = {"loaf": {"strain": "ember", "second_strain": "frost", "mutation": "hardy", "maturity": "heirloom", "starter_name": "Bubbles"}}
    checks.check("pancakes remember their starter", pancakes.get("id") == "startersdelight:sourdough_pancakes" and not difference(world.remembered(pancakes), expected), str(pancakes))
    world.put(f"40 {Y} 4", 0, "starter_bowl", culture=young)
    time.sleep(8)
    mixed = world.slots(40, Y, 4)
    checks.check("pancakes of different starters do not mix", not difference(world.remembered(mixed.get(2, {})), expected) and mixed.get(0, {}).get("id") == "startersdelight:starter_bowl", str(mixed))

    world.set(36, Y - 1, 7, "stone")
    world.set(36, Y, 7, "comparator[facing=east]")
    for eaten, signal in [(0, 8), (1, 6), (2, 4), (3, 2)]:
        server.do(f"setblock 37 {Y} 7 {BAKED}[eaten={eaten}]")
        checks.wait(f"a comparator reads {signal} with {eaten} slices gone", lambda: server.data(f"block 36 {Y} 7").get("OutputSignal") == signal, 20)


def check_feeding(checks, world):
    """Hoppers, droppers and dispensers with flour. Everything stands in its own corner, with a jar or without one."""
    server = world.server
    server.run("kill @e[type=item]")

    def starter(days, fill):
        return {"contents": {"stage": "starter", "culture": {**BUBBLES, "mutation": "potent"}, "clock": round(days * DAY), "fill": fill}}

    def machine(x, y, z, block, *items):
        world.set(x, y, z, block)
        server.do(f"data merge block {x} {y} {z} {{Items:[{','.join(items)}]}}")

    def left(x, y, z):
        return sum(stack.get("Count", stack.get("count", 1)) for stack in world.slots(x, y, z).values())

    def contents(x, z):
        return (server.data(f"block {x} {Y} {z}") or {}).get("contents", {})

    def is_like(x, z, mood, fill):
        return server.test(f"if block {x} {Y} {z} {JAR}[mood={mood},fill={fill}]")

    # Hoppers
    world.set(56, Y, 10, JAR, starter(HUNGRY + 0.1, 2))
    machine(56, Y + 1, 10, "hopper[facing=down]", world.item("flour", 10, 0))
    checks.wait("a hopper feeds a hungry starter until it is full", lambda: is_like(56, 10, "happy", 4) and left(56, Y + 1, 10) == 8)
    world.set(58, Y, 10, JAR, starter(1, 2))
    machine(59, Y, 10, "hopper[facing=west]", world.item("minecraft:wheat", 3, 0), world.item("flour", 5, 1))
    checks.wait("a hopper next to it finds the flour", lambda: is_like(58, 10, "happy", 4) and left(59, Y, 10) == 6)
    world.set(62, Y, 10, JAR, starter(SOUR + 0.1, 2))
    machine(62, Y + 1, 10, "hopper[facing=down]", world.item("flour", 5, 0))
    world.set(56, Y, 13, JAR)
    machine(56, Y + 1, 13, "hopper[facing=down]", world.item("flour", 5, 0))
    world.set(58, Y, 13, JAR, {"contents": {"stage": "water", "fill": 2}})
    machine(58, Y + 1, 13, "hopper[facing=down]", world.item("flour", 5, 0))
    machine(60, Y - 1, 13, "hopper[facing=down]")
    world.set(60, Y, 13, JAR, starter(1, 4))
    time.sleep(3)
    checks.check("a hopper keeps the rest", left(56, Y + 1, 10) == 8 and left(59, Y, 10) == 6)
    checks.check("a hopper cannot save a sour starter", is_like(62, 10, "sour", 2) and left(62, Y + 1, 10) == 5)
    checks.check("a hopper only feeds starters", world.mood(56, Y, 13, "empty") and world.mood(58, Y, 13, "water") and left(56, Y + 1, 13) == left(58, Y + 1, 13) == 5)
    checks.check("a hopper takes nothing out", is_like(60, 13, "happy", 4) and left(60, Y - 1, 13) == 0)

    # Droppers and dispensers, which work once when they get power
    def power(x, z):
        world.set(x, Y + 1, z, "redstone_block")

    world.set(56, Y, 16, JAR, starter(1, 2))
    machine(57, Y, 16, "dropper[facing=west]", world.item("flour", 5, 0))
    power(57, 16)
    checks.wait("a dropper feeds it", lambda: is_like(56, 16, "happy", 3) and left(57, Y, 16) == 4, 30)
    for x, flour in [(60, 2), (64, 5)]:
        world.set(x, Y, 16, JAR, starter(SOUR + 0.1, 2))
        machine(x + 1, Y, 16, "dispenser[facing=west]", world.item("flour", flour, 0))
        power(x + 1, 16)
    checks.wait("a dispenser saves a sour starter with three flour", lambda: is_like(64, 16, "happy", 3) and left(65, Y, 16) == 2, 30)
    checks.check("two flour are not enough", is_like(60, 16, "sour", 2) and left(61, Y, 16) == 2)
    world.set(68, Y, 16, JAR, starter(1, 4))
    machine(69, Y, 16, "dispenser[facing=west]", world.item("flour", 5, 0))
    power(69, 16)
    time.sleep(2)
    checks.check("a dispenser keeps flour for later", left(69, Y, 16) == 5 and not server.test(f"positioned 60 {Y} 16 if entity @e[type=item,distance=..20]"))
    machine(73, Y, 16, "dispenser[facing=west]", world.item("flour", 5, 0))
    power(73, 16)
    checks.wait("without a jar, a dispenser drops flour", lambda: left(73, Y, 16) == 4 and server.test(f"positioned 72 {Y} 16 if entity @e[type=item,distance=..4]"), 30)
    server.run("kill @e[type=item]")

    # A jar that calls for food by itself: comparator, redstone, dispenser
    world.set(56, Y, 20, JAR, starter(1, 4))
    machine(57, Y, 20, "dispenser[facing=west]", world.item("flour", 5, 0))
    world.set(56, Y, 21, "comparator[facing=north]")
    for x, z in [(56, 22), (57, 22), (58, 22), (59, 22), (59, 21), (59, 20), (58, 20)]:
        world.set(x, Y, z, "redstone_wire")
    time.sleep(2)
    checks.check("the dispenser waits", left(57, Y, 20) == 5)
    for meal in (1, 2):
        world.pass_days(HUNGRY + 0.1 if meal == 2 else HUNGRY - 0.9)
        checks.wait(f"a comparator and a dispenser feed it, meal {meal}", lambda: is_like(56, 20, "happy", 4) and left(57, Y, 20) == 5 - meal)
    checks.wait("the first hopper went on as well", lambda: is_like(56, 10, "happy", 4) and left(56, Y + 1, 10) == 7)
    kept = {key: value for key, value in BUBBLES.items() if key not in ("age", "mutation")}
    checks.check("it is still the same starter", not difference(contents(56, 20), {"culture": kept}), str(contents(56, 20)))


def check_accidents(checks, world):
    """No explosion and no lava may cost a player their starter."""
    server = world.server
    starter = {"contents": {"stage": "starter", "culture": BUBBLES, "fill": 3}}
    server.run("kill @e[type=item]")

    # Lava and water next to a jar. On the other side they run over the grass, which shows that they had enough time.
    for x, liquid in [(84, "lava"), (100, "water")]:
        world.set(x, Y, 24, JAR, starter)
        world.set(x + 1, Y, 24, liquid)
    for x, liquid in [(84, "lava"), (100, "water")]:
        checks.wait(f"{liquid} runs", lambda: server.test(f"if block {x + 3} {Y} 24 {liquid}"))
        checks.check(f"{liquid} leaves the jar alone", server.test(f"if block {x} {Y} 24 {JAR}[fill=3]")
                     and not difference(server.data(f"block {x} {Y} 24"), {"contents": {"culture": {"name": "Bubbles"}}}))
        server.do(f"fill {x - 4} {Y} 16 {x + 7} {Y} 31 air")
    server.run("kill @e[type=item]")

    # Explosions of creepers destroy most of what they break. With this rule, those of TNT do the same.
    rules = [server.run(f"gamerule {name} true") for name in ("tntExplosionDropDecay", "tnt_explosion_drop_decay")]
    checks.check("TNT may destroy what it breaks", any("is now set to" in answer for answer in rules), str(rules))
    spots = [(x, z) for x in (117, 118, 119) for z in (23, 24, 25) if (x, z) != (118, 24)]
    for x, z in spots:
        world.set(x, Y, z, JAR, starter)
    server.do(f"summon minecraft:tnt 118.5 {Y} 24.5 {{Fuse:1,fuse:1}}")
    checks.wait("the jars are blown up", lambda: not any(server.test(f"if block {x} {Y} {z} {JAR}") for x, z in spots), 30)
    dropped = []
    for line in server.run(f"execute positioned 118 {Y} 24 as @e[type=item,distance=..16] run data get entity @s Item").splitlines():
        match = re.search(r"entity data: (.*)", line)
        if match:
            dropped.append(snbt(match[1]))
    jars = [stack for stack in dropped if stack["id"] == JAR]
    saved = sum(stack.get("Count", stack.get("count", 1)) for stack in jars)
    checks.check("every jar survives an explosion", saved == len(spots) and all(
        not difference(world.remembered(stack), {"jar": {"stage": "starter", "fill": 3, "culture": {"name": "Bubbles"}}}) for stack in jars), f"{saved} of {len(spots)}")
    server.run("kill @e[type=item]")


# ---------------------------------------------------------------- settings

CONFIG = "config/startersdelight-common.toml"


def read_config(path):
    return dict(line.split(" = ") for line in path.read_text().splitlines() if " = " in line and not line.startswith("#"))


def change_config(path, **values):
    text = path.read_text()
    for key, value in values.items():
        text, count = re.subn(rf"(?m)^{key} = .*$", f"{key} = {value}", text)
        assert count == 1, key
    path.write_text(text)


def check_settings(checks, world):
    """Runs with hungryAfterDays = 1.0, doughBlobs = false and nonsense for two others. doughBlobs was nonsense before."""
    log = "\n".join(world.server.log)
    checks.check("a wrong number is reported", re.search(r"WARN.*riseDays must be a number.*\"soon\"", log))
    checks.check("a number out of range is reported", re.search(r"WARN.*mutationChance must be a number.*\"7\.5\"", log))
    world.set(40, Y, 8, JAR, {"contents": {"stage": "starter", "culture": {"strain": "meadow"}, "fill": 2}})
    time.sleep(2)
    world.pass_days(1.1)
    checks.wait("a changed setting works", lambda: world.mood(40, Y, 8, "hungry"))
    world.pass_days(ESCAPE)
    time.sleep(3)
    checks.check("no Dough Blobs if they are turned off", world.mood(40, Y, 8, "sour"))


# ---------------------------------------------------------------- one jar on one server

class Job:
    def __init__(self, loader, target, minecraft, jar):
        self.loader, self.target, self.minecraft, self.jar = loader, target, minecraft, jar
        self.name = f"{loader}-{minecraft}"


def prepare(folder, port, mods):
    shutil.rmtree(folder / "mods", ignore_errors=True)
    (folder / "mods").mkdir()
    for mod in mods:
        shutil.copy(mod, folder / "mods")
    (folder / "eula.txt").write_text("eula=true\n")
    settings = {"level-type": "minecraft\\:flat", "online-mode": "false", "white-list": "false", "server-port": port, "server-ip": "127.0.0.1", "difficulty": "peaceful", "spawn-monsters": "false",
                "spawn-protection": 0, "view-distance": 4, "simulation-distance": 4, "pause-when-empty-seconds": -1, "max-tick-time": -1, "sync-chunk-writes": "false",
                "generate-structures": "false", "enable-command-block": "true"}
    (folder / "server.properties").write_text("".join(f"{key}={value}\n" for key, value in settings.items()))


def clean(folder):
    for name in ("world", "config", "logs", "crash-reports", "defaultconfigs", "mods"):
        shutil.rmtree(folder / name, ignore_errors=True)
    (folder / "console.log").unlink(missing_ok=True)


def session(checks, minecraft, folder, start, actions, expected=()):
    """Starts a server, does something and stops it. Then looks for problems in its log."""
    server = Server(minecraft, folder, start)
    try:
        server.wait_until_started()
        actions(World(server))
        server.stop()
    finally:
        if server.process.poll() is None:
            server.process.kill()
    complaints = [line for line in server.complaints() if not any(re.search(pattern, line) for pattern in expected)]
    checks.check("a quiet log", not complaints, "\n".join(complaints[:10]))


def lock(name):
    return locks.setdefault(str(name), threading.Lock())


def old_world(checks, version, jar, loader, minecraft, port, extra=()):
    """The folder with a world and the settings of an earlier release. Made once per run, some tests share it."""
    result = BUILD / "old-worlds" / f"{version}-{loader}-{minecraft}"
    with lock(result):
        if result not in worlds_made:
            folder, start, mods, _ = install(loader, minecraft)
            with lock(folder):
                make_old_world(checks, version, jar, folder, start, mods, minecraft, port, extra)
                shutil.rmtree(result, ignore_errors=True)
                shutil.copytree(folder / "world", result / "world")
                shutil.copytree(folder / "config", result / "config")
            worlds_made.add(result)
    return result


def make_old_world(checks, version, jar, folder, start, mods, minecraft, port, extra):
    clean(folder)
    prepare(folder, port, [*mods, *extra, jar])

    def actions(world):
        world.server.do("forceload add 0 0 15 47")
        checks.wait("the world loads", lambda: world.server.test(f"if loaded 8 {Y} 40"))
        place_keepsakes(world, 8, new=version != OLDEST[0])
        world.server.do("save-all flush")
    session(checks, minecraft, folder, start, actions, expected=[""])  # its warnings cannot be fixed any more
    config = folder / CONFIG
    if config.exists():
        change_config(config, mutationChance=0.25)


def visit_old_world(folder, old):
    clean(folder)
    shutil.copytree(old / "world", folder / "world")
    shutil.copytree(old / "config", folder / "config")


def test(job, port, last):
    checks = Checks(job.name)
    began = time.time()
    folder, start, mods, version = install(job.loader, job.minecraft)
    old = None
    if last:
        old_version, commit, old_target, old_minecraft = last
        jars = released_jars(old_version, commit, old_target)
        built_for = "forge" if (job.loader, old_minecraft) == ("neoforge", "1.20.1") else job.loader
        old = old_world(checks, old_version, next(jars.glob(f"starters-delight-{built_for}-{old_target}*.jar")), job.loader, old_minecraft, port)
    with lock(folder):
        test_new(checks, job, folder, start, mods, port, last, old)
    report(checks, version, began)
    return checks


def test_new(checks, job, folder, start, mods, port, last, old):
    old_settings = None
    if old:
        visit_old_world(folder, old)
        change_config(folder / CONFIG, doughBlobs="off")
        old_settings = read_config(folder / CONFIG)
    else:
        clean(folder)
    prepare(folder, port, [*mods, job.jar])

    def first_visit(world):
        world.server.do("forceload add 0 0 15 47")
        checks.wait("the world loads", lambda: world.server.test(f"if loaded 8 {Y} 40"))
        if last:
            checks.check("a wrong yes or no is reported", re.search(r"WARN.*doughBlobs must be true or false.*\"off\"", "\n".join(world.server.log)))
            check_keepsakes(checks, world, 8, f"after the update from {last[0]}", new=True)
            world.server.run(f"kill @e[type={BLOB},tag=keepsake]")
        check_life(checks, world)
        check_blob(checks, world)
        check_bread(checks, world)
        check_feeding(checks, world)
        check_accidents(checks, world)
        place_keepsakes(world, 40, new=True)
        world.server.do("save-all flush")
    session(checks, job.minecraft, folder, start, first_visit, expected=["doughBlobs must be"])
    if old_settings:
        settings = read_config(folder / CONFIG)
        checks.check("old settings keep their values", old_settings.items() <= settings.items() and settings["mutationChance"] == "0.25", str(settings))

    change_config(folder / CONFIG, hungryAfterDays=1.0, doughBlobs="false", riseDays='"soon"', mutationChance=7.5)

    def second_visit(world):
        check_keepsakes(checks, world, 40, "after a restart", new=True)
        check_settings(checks, world)
    session(checks, job.minecraft, folder, start, second_visit, expected=["must be"])


def test_oldest(jar, port):
    """A world from 0.2.1, which only existed for NeoForge 1.21.1."""
    version, commit = OLDEST
    checks = Checks(f"neoforge-1.21.1 with a world from {version}")
    began = time.time()
    friend = modrinth(OLD_FRIEND)
    old_jar = next(released_jars(version, commit, "1.21.1").glob("*.jar"))
    old = old_world(checks, version, old_jar, "neoforge", "1.21.1", port, [friend])
    folder, start, mods, loader = install("neoforge", "1.21.1")

    def actions(world):
        checks.wait("the world loads", lambda: world.server.test(f"if loaded 8 {Y} 40"))
        check_keepsakes(checks, world, 8, f"after the update from {version}")
    with lock(folder):
        visit_old_world(folder, old)
        prepare(folder, port, [*mods, friend, jar])
        session(checks, "1.21.1", folder, start, actions)
    report(checks, loader, began)
    return checks


def report(checks, version, began):
    print(f"{'FAILED' if checks.failures else 'OK'}: {checks.name} ({version}): {checks.passed} checks passed, {len(checks.failures)} failures, "
          f"{time.time() - began:.0f} seconds", flush=True)


# ---------------------------------------------------------------- everything

def properties(text):
    return dict(line.split("=", 1) for line in text.splitlines() if "=" in line and not line.startswith("#"))


def last_release():
    """Version, commit and the Minecraft versions of the newest finished release."""
    releases = json.loads((ROOT / "releases.json").read_text())
    version = max((v for v, release in releases.items() if release["status"] == "published"), key=number)
    commit = releases[version]["commit"]
    names = subprocess.run(["git", "ls-tree", "--name-only", commit, "versions/"], cwd=ROOT, check=True, capture_output=True, text=True).stdout.split()
    targets = {}
    for name in names:
        values = properties(subprocess.run(["git", "show", f"{commit}:{name}"], cwd=ROOT, check=True, capture_output=True, text=True).stdout)
        targets[Path(name).stem] = values["curseforge_versions"].split(",")
    return version, commit, targets


def world_from(last, minecraft):
    """Where a world of the last release comes from: the same Minecraft version, or the closest older one of 26.x."""
    version, commit, targets = last
    found = [(target, m) for target, versions in targets.items() for m in versions
             if m == minecraft or (not m.startswith("1.") and not minecraft.startswith("1.") and number(m) < number(minecraft))]
    target, closest = max(found, key=lambda entry: number(entry[1]))
    return version, commit, target, closest


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--accept-eula", action="store_true", required=True)
    parser.add_argument("--only", action="append", default=[], metavar="LOADER-VERSION")
    parser.add_argument("--jobs", type=int, default=2, help="servers at the same time")
    parser.add_argument("--jars", type=Path, default=BUILD / "release")
    options = parser.parse_args()

    mod_version = properties((ROOT / "gradle.properties").read_text())["mod_version"]
    jobs = []
    for file in sorted((ROOT / "versions").glob("*.properties"), key=lambda path: number(path.stem)):
        values = properties(file.read_text())
        for loader in ("fabric", "forge", "neoforge"):
            built_for = "forge" if (loader, file.stem) == ("neoforge", "1.20.1") else loader
            jar = options.jars / f"starters-delight-{built_for}-{values['minecraft_label']}-{mod_version}.jar"
            jobs += [Job(loader, file.stem, minecraft, jar) for minecraft in values["curseforge_versions"].split(",")]
    if options.only:
        jobs = [job for job in jobs if job.name in options.only or f"{job.loader}-{job.target}" in options.only]
    if not jobs:
        sys.exit("Nothing to test")
    missing = {str(job.jar) for job in jobs if not job.jar.exists()}
    if missing:
        sys.exit("Run ./build-all.sh first. Missing: " + ", ".join(sorted(missing)))

    last = last_release()
    tasks = [(job.name, lambda port, job=job: test(job, port, world_from(last, job.minecraft))) for job in jobs]
    for job in jobs:
        if (job.loader, job.minecraft) == ("neoforge", "1.21.1"):
            tasks.append((f"{job.name} from {OLDEST[0]}", lambda port, jar=job.jar: test_oldest(jar, port)))
    failed = []

    def work(task):
        name, action = task
        try:
            return name, action(free_port()).failures
        except Exception as problem:
            print(f"FAILED: {name}: {problem}", flush=True)
            return name, [str(problem)]

    with ThreadPoolExecutor(options.jobs) as pool:
        for name, failures in pool.map(work, tasks):
            failed += [f"{name}: {failure}" for failure in failures]
    print(f"\n{len(tasks)} servers tested")
    print("\n".join(failed) or "OK")
    sys.exit(bool(failed))


if __name__ == "__main__":
    main()
