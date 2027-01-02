"""Makes the source folders for older versions from newer ones by renaming what changed.

  v263  -> v1210 -> v1218 -> v1215      (shared code)
  e1211 -> e1210 -> e1218 -> e1215 -> e1214   (the kiss wheel screen and small helpers)

1.21.11 renamed ResourceLocation to Identifier and moved PlayerModel. 1.21.9 brought Avatar*, key
categories and input events. 1.21.6 moved the GUI to 2D matrices and made ServerPlayer.level() a
ServerLevel. 1.21.5 gave DynamicTexture a name. Run again after changing the originals.
"""
import os
import re
import shutil

ROOT = os.path.abspath(os.path.dirname(__file__) + "/..")


def rl(t, name):
    t = t.replace("net.minecraft.resources.Identifier", "net.minecraft.resources.ResourceLocation")
    t = t.replace("net.minecraft.client.model.player.PlayerModel", "net.minecraft.client.model.PlayerModel")
    return re.sub(r"\bIdentifier\b", "ResourceLocation", t)


def before_avatars(t, name):
    # players before 1.21.9: PlayerRenderer, PlayerRenderState, AbstractClientPlayer
    t = t.replace("net.minecraft.client.renderer.entity.player.AvatarRenderer", "net.minecraft.client.renderer.entity.player.PlayerRenderer")
    t = t.replace("Lnet/minecraft/world/entity/Avatar;", "Lnet/minecraft/client/player/AbstractClientPlayer;")
    t = t.replace("import net.minecraft.world.entity.Avatar;", "import net.minecraft.client.player.AbstractClientPlayer;")
    t = re.sub(r"\bAvatarRenderState\b", "PlayerRenderState", t)
    t = re.sub(r"\bAvatarRenderer\b", "PlayerRenderer", t)
    t = t.replace("AvatarRendererMixin", "PlayerRendererMixin")
    t = re.sub(r"\(Avatar entity", "(AbstractClientPlayer entity", t)
    # key categories were plain strings
    t = t.replace("create(KeyMapping.Category category, InputConstants.Type keyboard)", "create(String category, InputConstants.Type keyboard)")
    return t


def old_input(t, name):
    t = t.replace("import net.minecraft.client.input.KeyEvent;\n", "").replace("import net.minecraft.client.input.MouseButtonEvent;\n", "")
    t = t.replace("import net.minecraft.network.chat.FontDescription;\n", "")
    t = t.replace("public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick)", "public boolean mouseClicked(double mouseX, double mouseY, int button)")
    t = t.replace("public boolean mouseReleased(MouseButtonEvent event)", "public boolean mouseReleased(double mouseX, double mouseY, int button)")
    t = t.replace("super.mouseReleased(event)", "super.mouseReleased(mouseX, mouseY, button)")
    t = t.replace("public boolean keyReleased(KeyEvent event)", "public boolean keyReleased(int keyCode, int scanCode, int modifiers)")
    t = t.replace("super.keyReleased(event)", "super.keyReleased(keyCode, scanCode, modifiers)")
    t = t.replace("event.button()", "button").replace("event.key()", "keyCode")
    t = t.replace("window.handle()", "window.getWindow()").replace("InputConstants.isKeyDown(window, ", "InputConstants.isKeyDown(window.getWindow(), ")
    t = t.replace("st.withFont(new FontDescription.Resource(ResourceLocation.withDefaultNamespace(\"uniform\")))",
                  "st.withFont(ResourceLocation.withDefaultNamespace(\"uniform\"))")
    return t


def server_level(t, name):
    if name == "KissHandler.java":
        t = re.sub(r"\b(player|target|p)\.level\(\)", r"\1.serverLevel()", t)
    return t


def pose_stack_gui(t, name):
    # before 1.21.6 the GUI used a PoseStack and RenderTypes
    t = t.replace("g.pose().pushMatrix();", "g.pose().pushPose();").replace("g.pose().popMatrix();", "g.pose().popPose();")
    t = re.sub(r"g\.pose\(\)\.translate\(([^;]*?), ([^;]*?)\);", r"g.pose().translate(\1, \2, 0);", t)
    t = re.sub(r"g\.pose\(\)\.scale\(([^;]*?), ([^;]*?)\);", r"g.pose().scale(\1, \2, 1f);", t)
    t = t.replace("g.blit(baseTex, -h, -h, h, h, 0f, 1f, 0f, 1f);",
                  "g.blit(RenderType::guiTextured, baseTex, -h, -h, 0f, 0f, 2 * h, 2 * h, 2 * h, 2 * h);")
    t = t.replace("g.blit(hotTex[hovered], l.x - h, l.y - h, l.x - h + l.w, l.y - h + l.h, 0f, 1f, 0f, 1f);",
                  "g.blit(RenderType::guiTextured, hotTex[hovered], l.x - h, l.y - h, 0f, 0f, l.w, l.h, l.w, l.h);")
    # the game doesn't draw the background for us yet
    t = t.replace("public void render(GuiGraphics g, int mx, int my, float partial) {\n",
                  "public void render(GuiGraphics g, int mx, int my, float partial) {\n        renderBackground(g, mx, my, partial);\n")
    t = t.replace("import net.minecraft.client.renderer.texture.DynamicTexture;",
                  "import net.minecraft.client.renderer.RenderType;\nimport net.minecraft.client.renderer.texture.DynamicTexture;")
    return t


def unnamed_texture(t, name):
    return t.replace('new DynamicTexture(() -> "smooch_animated wheel " + name, image(l))', "new DynamicTexture(image(l))")


JOBS = [
    ("v263", "v1210", [rl]), ("e1211", "e1210", [rl]),
    ("v1210", "v1218", [before_avatars]), ("e1210", "e1218", [old_input]),
    ("v1218", "v1215", [server_level]), ("e1218", "e1215", [pose_stack_gui]),
    ("e1215", "e1214", [unnamed_texture]),
]


def main():
    for src, dst, steps in JOBS:
        s, d = f"{ROOT}/common/{src}", f"{ROOT}/common/{dst}"
        shutil.rmtree(d, ignore_errors=True)
        for base, _, files in os.walk(s):
            for f in files:
                text = open(os.path.join(base, f)).read()
                for step in steps:
                    text = step(text, f)
                out_name = f.replace("AvatarRendererMixin", "PlayerRendererMixin") if before_avatars in steps else f
                out = os.path.join(d, os.path.relpath(base, s), out_name)
                os.makedirs(os.path.dirname(out), exist_ok=True)
                open(out, "w").write(text)
        print(src, "->", dst)


if __name__ == "__main__":
    main()
