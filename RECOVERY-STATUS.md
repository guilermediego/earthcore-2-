# Estado da recuperação

## Compilação: NÃO verificada
`gradle build --no-daemon` (Gradle 8.14.3, JDK 21) falhou ao resolver o plugin
`net.neoforged.moddev:2.0.141`: o ambiente usado não acessa maven.neoforged.net.
O compilador ainda não analisou o código contra Minecraft/NeoForge.

## Descompilados do JAR (Vineflower 1.11.1), novos
CoreRefineryBlock, CoreRefineryBlockEntity, CoreRefineryMenu, CoreRefineryRecipe, CoreRefineryScreen,
ModRecipes, OreCatalog, jei/{CoreRefineryCategory, EarthCoreJeiPlugin, GuideCategory, GuideEntries, GuidePage}

## Substituídos pela versão do JAR (anteriores em original-src/)
ClientSetup, EarthCore, ModBlockEntities, ModBlocks, ModItems, ModMenus, OreSynthesizerBlock,
OreSynthesizerBlockEntity, OreSynthesizerMenu, OreSynthesizerScreen, e os lang e tags que diferiam.

## Outras mudanças
Recursos do JAR copiados para src/main/resources; dependência JEI (compileOnly) no build.gradle e gradle.properties.

## A conferir
As demais classes mantêm o .java original; a equivalência delas com o JAR não foi comprovada.
`recovery-from-jar/` continua sendo a referência. Descompilação perde comentários e alguns nomes originais.
