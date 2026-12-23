import pathlib, re, unittest

J = pathlib.Path(__file__).parent.parent / "src/main/java/com/example/earthcore"

class AbaCriativa(unittest.TestCase):
    def test_todos_os_itens(self):
        itens = set(re.findall(r"DeferredItem<\w+> (\w+) =", (J / "ModItems.java").read_text()))
        aba = re.findall(r"output\.accept\(ModItems\.(\w+)\.get\(\)\)", (J / "ModCreativeTabs.java").read_text())
        self.assertTrue(itens)
        self.assertEqual(itens, set(aba), "item registrado fora da aba (ou sobrando)")
        self.assertEqual(len(aba), len(set(aba)), "item repetido")
        self.assertIn("MeteoriteContent.ITEM", (J / "ModCreativeTabs.java").read_text())
