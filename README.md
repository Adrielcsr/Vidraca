# Vidraça

Mod visual de Minecraft 26.3 (Fabric e NeoForge). Vidros iguais encostados viram uma vidraça só: as bordas entre eles somem e sobra a moldura de fora.

- Vale para vidro normal, colorido, fosco e painéis
- Usa a textura que estiver carregada, então respeita resource packs
- Só no cliente: o servidor e os amigos não precisam ter
- Não adiciona bloco nem item; pode instalar e remover sem afetar o mundo

## Instalação
Coloque na pasta `mods` o jar do seu loader. No Fabric precisa também do [Fabric API](https://modrinth.com/mod/fabric-api).

## Configuração
Arquivo `config/vidraca.properties`, criado na primeira vez que o jogo abre. Depois de editar, aperte **F3+T**.

| Opção | O que faz |
|---|---|
| `vidros` | conecta os blocos de vidro |
| `paineis` | conecta os painéis |
| `remover_brilhos` | tira os risquinhos do meio dos vidros conectados |

## Compilar
Precisa do JDK 25. Entre em `fabric-26.3` ou `neoforge-26.3` e rode `./gradlew build` (no Windows, `gradlew.bat build`). O jar sai em `build/libs`.

## Estrutura
- `common`: toda a lógica. `Vizinhanca` descobre os vizinhos, `FaceConectada` recorta a face, `ModeloVidro` junta tudo
- `fabric-26.3` e `neoforge-26.3`: só a ligação com cada loader

Licença MIT. Feito por Mibson, [madi.dev](https://madi.dev).
