# Copie des sources Forge vers le port Ornithe, en adaptant les seuls points qui divergent :
# le logger (Artemis -> ArtemisOrnithe) et la classe reseau (ApolloNetwork -> ApolloBridge).
# Usage : python port.py  (depuis Artemis/ornithe ; idempotent, ecrase les copies)
import io
import os

FORGE = os.path.join("..", "src", "main", "java", "fr", "natsu", "artemis")
HERE = os.path.join("src", "main", "java", "fr", "natsu", "artemis")

# Fichiers sans dependance Minecraft, copies tels quels (adaptation logger/reseau comprise).
FILES = [
    "module/glow/GlowModule.java",
    "module/glow/GlowState.java",
    "module/waypoint/WaypointModule.java",
    "module/waypoint/WaypointState.java",
    "module/nametag/NametagModule.java",
    "module/nametag/NametagState.java",
    "module/nametag/AdventureText.java",
    "module/hologram/HologramModule.java",
    "module/hologram/HologramState.java",
    "module/beam/BeamModule.java",
    "module/beam/BeamState.java",
    "module/border/BorderModule.java",
    "module/border/BorderState.java",
]

REPLACEMENTS = [
    ("import fr.natsu.artemis.Artemis;", "import fr.natsu.artemis.ArtemisOrnithe;"),
    ("Artemis.LOGGER", "ArtemisOrnithe.LOGGER"),
    ("import fr.natsu.artemis.net.ApolloNetwork;", "import fr.natsu.artemis.net.ApolloBridge;"),
    ("ApolloNetwork", "ApolloBridge"),
]


def port(rel):
    src = os.path.join(FORGE, rel.replace("/", os.sep))
    dst = os.path.join(HERE, rel.replace("/", os.sep))
    text = io.open(src, encoding="utf-8").read()
    for old, new in REPLACEMENTS:
        text = text.replace(old, new)
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    io.open(dst, "w", encoding="utf-8", newline="\n").write(text)
    print("porte:", rel)


if __name__ == "__main__":
    for rel in FILES:
        port(rel)
    print(len(FILES), "fichier(s)")
