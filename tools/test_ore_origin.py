import pathlib, shutil, subprocess, tempfile, unittest

SRC = pathlib.Path(__file__).parent.parent / "src/main/java/com/example/earthcore/OreOrigin.java"
HARNESS = """
package com.example.earthcore;
import java.util.Set;
public class Harness {
    static void eq(boolean want, boolean got, String caso) { if (want != got) throw new AssertionError(caso); }
    public static void main(String[] args) {
        Set<String> no = Set.of();
        eq(false, OreOrigin.allowed("over", null, Set.of("end"), no), "gerado no End, maquina no Overworld");
        eq(true,  OreOrigin.allowed("end", null, Set.of("end"), no), "gerado no End, maquina no End");
        eq(false, OreOrigin.allowed("over", null, no, Set.of("end")), "so tag end_stone");
        eq(false, OreOrigin.allowed("nether", null, Set.of("over"), no), "Overworld no Nether");
        eq(true,  OreOrigin.allowed("over", null, Set.of("over", "end"), no), "gerado nas duas");
        eq(false, OreOrigin.allowed("over", "end", Set.of("over"), no), "tag de origem tem prioridade");
        eq(true,  OreOrigin.allowed("over", null, no, no), "sem informacao segue a tabela");
    }
}
"""

@unittest.skipUnless(shutil.which("javac"), "javac ausente")
class Origem(unittest.TestCase):
    def test_regras(self):
        with tempfile.TemporaryDirectory() as d:
            h = pathlib.Path(d) / "Harness.java"
            h.write_text(HARNESS)
            subprocess.run(["javac", "-d", d, str(SRC), str(h)], check=True)
            subprocess.run(["java", "-cp", d, "com.example.earthcore.Harness"], check=True)
