# Earth Core — recuperação combinada

Esta pasta preserva o conteúdo do arquivo `earthcore-main.zip` e adiciona, sem sobrescrever os originais, os arquivos extraídos de `earthcore-1.0.0.jar` em `recovery-from-jar/`.

## Conteúdo
- Projeto original: código-fonte Java, recursos e arquivos Gradle.
- `recovery-from-jar/`: classes `.class` compiladas e recursos presentes no JAR.

## Atenção
As classes `.class` ainda precisam ser decompiladas para reconstruir os `.java` ausentes. Esta pasta combinada ainda não foi compilada nem testada. Não copie `recovery-from-jar/` para `src/main/java`; mantenha-a como referência de recuperação.
