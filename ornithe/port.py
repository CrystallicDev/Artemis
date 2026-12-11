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
    "module/cooldown/CooldownModule.java",
    "module/cooldown/CooldownState.java",
    "module/team/TeamModule.java",
    "module/team/TeamState.java",
    "module/marker/MarkerModule.java",
    "module/marker/MarkerState.java",
    "module/notification/NotificationModule.java",
    "module/notification/NotificationState.java",
    "module/coloredfire/ColoredFireModule.java",
    "module/coloredfire/ColoredFireState.java",
    "module/limb/LimbModule.java",
    "module/limb/LimbState.java",
    "module/vignette/VignetteModule.java",
    "module/vignette/VignetteState.java",
    "module/lightning/ArtemisLightning.java",
    "module/lightning/LightningState.java",
    "module/model/JemAnimation.java",
    "module/model/AnimationLoader.java",
    "module/model/ModelAnimator.java",
    "module/model/JemBox.java",
    "module/model/JemParser.java",
    "module/model/JemModel.java",
    "module/model/JemPart.java",
]

REPLACEMENTS = [
    ("import fr.natsu.artemis.Artemis;", "import fr.natsu.artemis.ArtemisOrnithe;"),
    ("Artemis.LOGGER", "ArtemisOrnithe.LOGGER"),
    ("import fr.natsu.artemis.net.ApolloNetwork;", "import fr.natsu.artemis.net.ApolloBridge;"),
    ("ApolloNetwork", "ApolloBridge"),
    # API Feather : memes FQN pour Item/ItemStack, seuls les lookups et les identifiants changent.
    ("Item.getByNameOrId(", "Item.byKey("),
    ("Item.getItemById(", "Item.byId("),
    ("import net.minecraft.util.ResourceLocation;", "import net.minecraft.resource.Identifier;"),
    ("ResourceLocation", "Identifier"),
    ("import net.minecraft.client.renderer.GlStateManager;", "import net.minecraft.client.render.platform.GlStateManager;"),
    ("GlStateManager.color(", "GlStateManager.color4f("),
    ("Minecraft.getMinecraft()", "Minecraft.getInstance()"),
    (".bindTexture(", ".bind("),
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
