# Extração de Olhos (Forge 1.20.1)

Antes "Narutoto - Edo Tensei Addon". O id do mod continua `edotensei`, então mundos e jogadores existentes não são afetados. O sistema de extração de olhos está em `SISTEMA_DE_OLHOS.md`.

Addon para o mod **Narutoto 0.4.1** (Forge 1.20.1). Nao precisa do jar do Narutoto para compilar:
ele so e necessario para **rodar** (dependencia obrigatoria no `mods.toml`).

## Compilar pelo GitHub
1. Crie um repositorio e envie todo o conteudo desta pasta (`git add . && git commit && git push`).
2. Va na aba **Actions** -> workflow **Build mod** -> baixe o artefato `edotensei-addon` (o `.jar`).
3. Coloque o jar em `mods/` junto com o `narutoto` (e as dependencias dele: GeckoLib, etc).

(Se o build reclamar da versao do Gradle, troque `gradle-version: 8.8` por `8.1.1` em `.github/workflows/build.yml`.)

## O que tem
- **Jutsus Proibidos**: botao no canto superior direito das telas `JutsuBoard`/`OtherBoard` do Narutoto
  (ou use o comando `/jutsusproibidos`). Contem **Shiki Fujin** (40 niveis de XP) e **Edo Tensei** (30 niveis).
- **Shiki Fujin**: clique direito mata o alvo na mira (ate 12 blocos). Custo: vida cai para 2 coracoes, fraqueza/lentidao/fome, recarga de 5 min.
- **Edo Tensei**: aprender entrega o **Pergaminho do Edo Tensei**.
- **Edo Tensei em qualquer mob do Narutoto**: ao morrer, apenas os NPCs/ninjas/bandidos humanoides do Narutoto deixam o corpo no chão (jutsus, bijuus como o Kurama, invocações como o Gamabunta, dummies, clones e projéteis NÃO deixam corpo) (desenhado deitado, 10 min). Ao morrer, o ninja **cai de bruços ou de costas** (sorteado) e fica deitado no chão; só ninjas fazem isso, os outros mobs morrem normalmente. A seringa coleta o sangue dele, e o ritual traz esse mob de volta obedecendo você.
- **Hokages 1, 2 e 3** (Hashirama, Tobirama, Hiruzen): nascem vivos pelo mundo (spawn raro, em qualquer bioma, como os NPCs do Narutoto)
  e tambem tem ovos de spawn. Ao morrer deixam o **corpo no chao por 10 minutos**.
- **Seringa** (craftavel: pepita de ferro / vidraca / barra de ferro na vertical): clique direito no corpo de um Hokage = **seringa com sangue**.
- **Papel do Edo Tensei** (craftavel: papel + saco de tinta + redstone -> 2 papeis).
- **Selar um mob**: kunai do Narutoto numa mao + papel na outra, clique direito no mob -> ele fica imobilizado (e brilha).
- **Pergaminho** (bloco no chao): ele aponta para a direcao em que voce olhava ao colocar.
  Clique direito com a seringa de sangue = guarda o sangue.
  **Shift + clique direito com as duas maos vazias** com o mob selado na frente do pergaminho (ate 12 blocos) = o mob morre e o Hokage aparece no lugar,
  **obedece e protege** quem invocou. Precisa ter aprendido o Edo Tensei.

## Habilidades dos Hokages (novo)
- **Hashirama**: Mokuton (raizes prendem e ferem o alvo, onda de madeira em volta), regeneracao com pouca vida e **cura o invocador** que estiver por perto.
- **Tobirama**: Hiraishin (aparece atras do alvo atacando) e Suiton (onda de agua que arremessa e deixa lento).
- **Hiruzen**: Katon (leque de bolas de fogo) e Kawarimi (com pouca vida troca de lugar e evita o golpe).

## Hokages ensinam jutsus do Narutoto (novo)
Clique direito num Hokage vivo: ele fala e mostra no chat botoes clicaveis `[ Aprender ... ]` (sem custo). Funciona so quando voce esta perto dele (ate 8 blocos).
- **Hashirama** (1o): **Mokuton** (elemento madeira). Ao morrer larga **Celulas de Hashirama** (`narutoto:hashirama_needle`) com 100% de chance.
- **Tobirama** (2o): **Hiraishin no Jutsu** (o mesmo do Minato) e **Suiton** (elemento agua). Ao morrer larga a **Kunai do Hiraishin** (`narutoto:hiraishin_kunai_weapon`).
- **Hiruzen** (3o): **Raiton** (elemento raio). Nao larga nada.

Os drops so acontecem com Hokages que nasceram no mundo; os revividos pelo Edo Tensei nao largam item (evita farm infinito).
Aprender = conceder o advancement do Narutoto (`nature_wood`, `learn_hiraishin`, `nature_water`, `nature_lightning`). Para equipar o Hiraishin, abra a tela de jutsus do Narutoto como de costume.
O comando usado pelos botoes e `/edotensei_aprender <mokuton|hiraishin|suiton|raiton>`.

## Compatibilidade com o addon Mangekyou 2.8.0 (opcional)
- Olhos Mangekyou extraidos (Itachi, Shisui, Madara, Sasuke) concedem os **implantes e habilidades** do Mangekyou ao serem instalados. **Os poderes sao permanentes** (retirar o olho nao tira as habilidades), mas **so funcionam com o Mangekyou Sharingan ativo**.
- **Mangekyou Eterno:** 1o, tendo possuido o Mangekyou do Sasuke, instale os dois olhos do Itachi (libera o Eterno). Depois disso, o par de olhos do mesmo personagem (Itachi, Shisui, Madara ou Sasuke) vira o Eterno dele.
- **Rinne Sharingan vermelho:** liberado ao instalar uma vez os 4 Mangekyous + o Rinnegan (Byakugan e Obito opcionais).
- Instalar o olho do mesmo personagem que causou a cegueira (Izanagi/Izanami) devolve a visao.
- **Madara** revivido: Rewind e Time Stop. **Shisui** revivido: Novo Amaterasu. Revividos nao largam olhos do Mangekyou e o corpo deles nao permite extracao.
- Nenhum Mangekyou cai mais de NPC: so por extracao (o `itachi_eyeball` original do Narutoto tambem foi removido do drop do Itachi).
Detalhes em `SISTEMA_DE_OLHOS.md`.

## Observacoes
- Os Hokages usam o modelo humanoide padrao do Minecraft e skins dos Hokages em `assets/edotensei/textures/entity/` (hashirama, tobirama, hiruzen).
- `data/forge/tags/entity_types/konoha_ninja.json` adiciona os Hokages a tag de ninjas de Konoha do Narutoto; apague o arquivo se nao quiser.
- Hokages so nascem em chunks **novos** (como animais).
