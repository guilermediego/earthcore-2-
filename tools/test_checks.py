import json, pathlib, subprocess, sys, unittest
import check

HOOK = str(pathlib.Path(__file__).parent / "hooks.py")

def pre(tool, **inp):
    d = {"tool_name": tool, "tool_input": inp}
    return subprocess.run([sys.executable, HOOK, "pre"], input=json.dumps(d), capture_output=True, text=True)

class Regras(unittest.TestCase):
    def test_forge_e_versao(self):
        self.assertTrue(check.check_text("src/A.java", "import net.minecraftforge.X;"))
        self.assertTrue(check.check_text("gradle.properties", "minecraft_version=1.21.1\nneo_version=21.1.999"))
        self.assertTrue(check.check_text("src/a.json", "{,}"))
        self.assertEqual([], check.check_text("src/A.java", "import net.neoforged.X;"))

    def test_bloqueios(self):
        self.assertEqual(2, pre("Write", file_path="recovery-from-jar/a", content="x").returncode)
        self.assertEqual(2, pre("Write", file_path="src/A.java", content="new ResourceLocation(a)").returncode)
        self.assertEqual(2, pre("Bash", command="rm -rf original-src").returncode)
        self.assertEqual(2, pre("Bash", command="git push --force").returncode)

    def test_permitidos(self):
        self.assertEqual(0, pre("Bash", command="ls recovery-from-jar").returncode)
        r = pre("Write", file_path="build.gradle", content="JavaLanguageVersion.of(21)")
        self.assertIn('"ask"', r.stdout)

if __name__ == "__main__":
    unittest.main()
