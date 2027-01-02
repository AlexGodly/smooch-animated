"""Visual test: a dedicated server with two Carpet fake players kissing, and a real client watching and taking screenshots."""
import json, os, shutil, subprocess, sys, threading, time, urllib.request

MC = sys.argv[1]
ROOT = os.path.abspath(os.path.dirname(__file__) + "/../..")
UA = {"User-Agent": "AlexGodly/smooch-animated-test"}
def get(u, d=None):
    data = urllib.request.urlopen(urllib.request.Request(u, headers=UA), timeout=120).read()
    if d: open(d, "wb").write(data)
    return data
j = lambda u: json.loads(get(u))
def mr(slug):
    return j(f'https://api.modrinth.com/v2/project/{slug}/version?game_versions=%5B%22{MC}%22%5D&loaders=%5B%22fabric%22%5D')[0]

s = os.path.join(ROOT, "srv"); shutil.rmtree(s, ignore_errors=True); os.makedirs(s + "/mods"); os.makedirs(s + "/config")
open(s + "/eula.txt", "w").write("eula=true\n")
open(s + "/server.properties", "w").write("online-mode=false\nlevel-type=minecraft\\:flat\ngenerate-structures=false\nview-distance=4\nsimulation-distance=4\nspawn-protection=0\nspawn-monsters=false\nspawn-animals=false\n")
open(s + "/config/smooch_animated.json", "w").write(json.dumps({"animationSeconds": 9.0, "cooldownEnabled": False}))
l = j("https://meta.fabricmc.net/v2/versions/loader")[0]["version"]; i = j("https://meta.fabricmc.net/v2/versions/installer")[0]["version"]
get(f"https://meta.fabricmc.net/v2/versions/loader/{MC}/{l}/{i}/server/jar", s + "/server.jar")
get(mr("fabric-api")["files"][0]["url"], s + "/mods/fabric-api.jar")
get(mr("carpet")["files"][0]["url"], s + "/mods/carpet.jar")
jar = [f for f in os.listdir(f"{ROOT}/fabric-{MC}/build/libs") if f.endswith(".jar") and "sources" not in f][0]
shutil.copy(f"{ROOT}/fabric-{MC}/build/libs/{jar}", s + "/mods/smooch.jar")

if len(sys.argv) > 2 and sys.argv[2] == "menu":
    # client only: the wheel over the title screen, and the log tells if the player animations hooked in
    run = f"{ROOT}/fabric-{MC}/run"; os.makedirs(run, exist_ok=True)
    open(run + "/options.txt", "w").write("pauseOnLostFocus:false\nonboardAccessibility:false\nguiScale:2\nskipMultiplayerWarning:true\ntutorialStep:none\n")
    env = dict(os.environ, LIBGL_ALWAYS_SOFTWARE="1", SMOOCH_MENU_TEST="1")
    cli = subprocess.Popen(["xvfb-run", "-a", "-s", "-screen 0 1280x720x24 +extension GLX +render -noreset", "./gradlew", "runClient", "-PwithShots", "--no-daemon",
                            "--args=--username Watcher --width 1280 --height 720"],
                           cwd=f"{ROOT}/fabric-{MC}", env=env, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, bufsize=1)
    lines = []
    threading.Thread(target=lambda: [lines.append(x) or sys.stdout.write("[cli] " + x) for x in cli.stdout], daemon=True).start()
    t = time.time()
    while time.time() - t < 1200 and not any("SHOT saved menu_wheel_2" in x for x in lines):
        time.sleep(2)
    time.sleep(8)
    cli.terminate()
    bad = [x for x in lines if "Mixin" in x and ("rror" in x or "failed" in x.lower())]
    print("MIXIN PROBLEMS", bad if bad else "none")
    sys.exit(0 if not bad and any("SHOT saved menu_wheel_2" in x for x in lines) else 1)

srv = subprocess.Popen(["java", "-Xmx2G", "-jar", "server.jar", "nogui"], cwd=s, stdin=subprocess.PIPE,
                       stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, bufsize=1)
out = []
threading.Thread(target=lambda: [out.append(x) or sys.stdout.write("[srv] " + x) for x in srv.stdout], daemon=True).start()
def wait_for(text, secs):
    t = time.time()
    while time.time() - t < secs:
        if any(text in x for x in out): return True
        time.sleep(1)
    return False
def cmd(c, pause=0.5):
    srv.stdin.write(c + "\n"); srv.stdin.flush(); time.sleep(pause)
if not wait_for("Done (", 400): sys.exit("server did not start")
for c in ["gamerule doDaylightCycle false", "time set 6000", "weather clear 100000", "gamerule doMobSpawning false",
          "gamerule sendCommandFeedback false"]:
    cmd(c)

run = f"{ROOT}/fabric-{MC}/run"; os.makedirs(run, exist_ok=True)
open(run + "/options.txt", "w").write("pauseOnLostFocus:false\nonboardAccessibility:false\nrenderDistance:4\nguiScale:2\nfov:0.0\nskipMultiplayerWarning:true\njoinedFirstServer:true\ntutorialStep:none\n")
env = dict(os.environ, LIBGL_ALWAYS_SOFTWARE="1")
cli = subprocess.Popen(["xvfb-run", "-a", "-s", "-screen 0 1280x720x24 +extension GLX +render -noreset", "./gradlew", "runClient", "-PwithShots", "--no-daemon",
                        "--args=--quickPlayMultiplayer 127.0.0.1:25565 --username Watcher --width 1280 --height 720"],
                       cwd=f"{ROOT}/fabric-{MC}", env=env, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True, bufsize=1)
threading.Thread(target=lambda: [sys.stdout.write("[cli] " + x) for x in cli.stdout], daemon=True).start()
if not wait_for("Watcher joined the game", 900): sys.exit("client did not join")
time.sleep(10)
cmd("gamemode spectator Watcher")
A, B = (0.0, -60.0, 0.0), (1.6, -60.0, 0.0)
def pair(dist=1.6):
    cmd(f"player Alice spawn at 0 -60 0 facing -90 0", 2)
    cmd(f"player Bob spawn at {dist} -60 0 facing 90 0", 2)
pair()
mid = 0.8
views = {"profile": f"{mid} -59.8 2.7 180 3", "behind_alice": "-2.0 -59.8 0.35 -90 3", "behind_bob": "3.6 -59.8 -0.35 90 3",
         "close": f"{mid} -59.75 1.7 180 0", "top": f"{mid} -57.4 1.3 180 55", "far": f"{mid} -59.4 6 180 4"}
def shot(name):
    cmd("tellraw Watcher {\"text\":\"[SHOT] " + name + "\"}", 2.5)
# every kiss in every version, settled into it, from the side
for style in ["sweet", "hug", "cheek", "dip", "face_hold", "forehead"]:
    cmd(f"tp Watcher {views['profile']}", 2)
    for v in (1, 2, 3):
        cmd(f"execute as Alice run kiss Bob {style} {v}", 1.5)
        shot(f"{style}_v{v}")
        time.sleep(7.5)
# kissing at the same time
cmd(f"tp Watcher {views['profile']}", 3)
cmd("execute as Alice run kiss Bob", 0.1)
cmd("execute as Bob run kiss Alice", 0.4)
shot("together_1_burst")
time.sleep(1.5)
shot("together_2_profile")
cmd(f"tp Watcher {views['far']}", 2)
shot("together_3_far")
time.sleep(10)
# blown kiss from a distance, caught at each step: hand to lips, mwah, throw, open hand, hearts arriving
cmd("tp Bob 8 -60 0 90 0", 1)
cmd(f"tp Watcher 1.6 -59.6 3.4 150 2", 3)
for name, wait in [("blow_1_lips", 0.25), ("blow_2_mwah", 0.5), ("blow_3_throw", 0.7), ("blow_4_open", 0.95), ("blow_5_hearts", 1.4)]:
    cmd("execute as Alice run blowkiss Bob", wait)
    cmd("tellraw Watcher {\"text\":\"[SHOT] " + name + "\"}", 0.1)
    time.sleep(3)
# pressing the kiss keys like a player would, aim a little off, a bit apart
cmd("gamemode survival Watcher"); cmd("tp Alice 0 -60 8 0 0", 1); cmd("tp Bob 2.6 -60 0.4 90 0", 1)
for n, style in enumerate(["sweet", "hug", "cheek", "dip", "face_hold", "forehead"]):
    cmd("tp Watcher 0 -60 0 -75 12", 2)
    cmd("tellraw Watcher {\"text\":\"[KEY] " + str(n) + "\"}", 1.8)
    shot(f"key_{style}")
    time.sleep(8)
# first person: the watcher kisses Bob, and Bob kisses the watcher
cmd("gamemode creative Watcher"); cmd("tp Bob 1.6 -60 0 90 0", 1); cmd("tp Alice 0 -60 8 0 0", 1)
for style in ["sweet", "hug", "dip", "face_hold"]:
    cmd("tp Watcher 0 -60 0 -90 0", 3)
    cmd(f"execute as Watcher run kiss Bob {style} 1", 2.0)
    shot(f"pov_{style}_mine")
    time.sleep(8)
    cmd("tp Watcher 0 -60 0 -90 0", 2)
    cmd(f"execute as Bob run kiss Watcher {style} 1", 2.0)
    shot(f"pov_{style}_theirs")
    time.sleep(8)
# the kiss wheel, pointing at a few slices
cmd("tp Watcher 0 -60 0 -90 0", 2)
for n in (0, 1, 6, 7):
    cmd("tellraw Watcher {\"text\":\"[WHEEL] " + str(n) + "\"}", 1.2)
    shot(f"wheel_{n}")
cmd("tellraw Watcher {\"text\":\"[CLOSE]\"}", 1)
cli.terminate(); cmd("stop", 5); srv.wait(60)
shots = f"{run}/screenshots"
print("SHOTS", sorted(os.listdir(shots)) if os.path.isdir(shots) else "none")
