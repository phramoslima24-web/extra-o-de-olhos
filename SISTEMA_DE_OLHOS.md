# Extração de Olhos — sistema de extração e transplante de olhos (Dojutsus)

Integrado ao addon Edo Tensei (`com.edotensei.eyes`, versão 1.4.1). Requer o Narutoto 0.4.x (Forge 1.20.1). O addon **Mangekyou (2.9.0)** é opcional: com ele instalado, os olhos extraídos concedem as habilidades dele (seção abaixo).

## Como usar
| Ação | Como |
|---|---|
| Extrair olho de um cadáver | **SHIFT + botão direito** no corpo (sem a seringa na mão). Cada clique extrai UM olho; o corpo guarda quais já foram extraídos. |
| Coletar sangue | Igual a antes: seringa vazia no corpo (não foi alterado). |
| Retirar o olho esquerdo | **P** (procedimento de ~3 s, metade esquerda da tela escurece) |
| Retirar o olho direito | **SHIFT + P** (metade direita da tela escurece) |
| Instalar / substituir | Botão direito com o item de olho na mão → interface com os dois olhos → *Instalar* ou *Substituir* |
| Administração / testes | `/olhos status [jogador]` e `/olhos definir <jogador> <esquerdo\|direito> <normal\|removido\|byakugan\|sharingan\|mangekyo\|eternal> [dono]` (permissão 2) |

A tecla P pode ser alterada em *Controles → Edo Tensei*.

## Itens
`human_eye`, `byakugan_eye`, `sharingan_eye`, `mangekyo_eye` (NBT `Owner`), `eternal_eye`, `rinnegan_eye`.
Um olho substituído ou retirado volta ao inventário como item (nada é perdido). Olho humano comum também vira item e, instalado, restaura a visão.

## De onde vêm os olhos (`EyeSources`)
Uchiha NPC 1/2/3 → Sharingan; Itachi, Sasuke → Mangekyou; Kakashi → Sharingan (só olho esquerdo); Hyuga NPC, Neji → Byakugan;
Madara e Shisui (Edo Tensei, quando mortos e não convocados) → Mangekyou. Pain (`pain_npc`) → **Rinnegan** (os dois olhos). Qualquer corpo fora da tabela não permite extração.
Para adicionar um clã/Dojutsu: uma linha em `EyeSources`, um valor em `EyeType`, um item em `ModRegistry` e a textura em `client/EyeLayer`.

## Mangekyou Eterno (regra do addon)
* **Uchiha / Hyuga de nascença:** o despertar ORIGINAL do Narutoto continua igual (ex.: Uchiha com pouca vida e atributo de dojutsu alto ganha o Sharingan sozinho). Quando o Narutoto concede a conquista, os olhos comuns viram Sharingan/Byakugan (os dois olhos para quem é do clã). O Mangekyou continua pela tecla de upgrade. O addon nunca revoga conquistas nativas — só as que ele mesmo concedeu. Só o **Eterno** passa pelo sistema do mod.
* **Eterno:** o caminho original do Narutoto (ícone do Eterno / botão do painel / olho do Itachi do Narutoto) **não desperta mais** o Eterno: a conquista é revogada na hora, com aviso.
* **Como despertar, em 2 etapas:**
  1. **Liberar o Eterno (uma vez):** ter possuído o Mangekyou do **Sasuke** (nativo, ou o olho extraído do corpo dele) e instalar os **dois olhos Mangekyou do Itachi** nos DOIS olhos. Os dois viram Eternos (Itachi) e o Eterno fica **liberado para sempre** (guardado em `eternalUnlocked`, sobrevive à morte e a retirar os olhos). Antes disso, o par de Shisui/Madara/Sasuke **não** vira Eterno (aviso no chat).
  2. **Depois de liberado:** instalar nos DOIS olhos o Mangekyou do **mesmo personagem** (**Itachi, Shisui, Madara ou Sasuke**) vira **Mangekyou Eterno desse personagem** (textura Eterna própria). Quem já tinha olhos Eternos de antes conta como liberado.
  A tecla de upgrade do Narutoto leva ao Eterno, como antes.
* Olhos de personagens diferentes (ex.: um do Itachi e um do Madara) continuam como Mangekyou comum, um de cada; o Eterno só desperta com o par do mesmo dono. O item `eternal_eye` guarda o dono (NBT `Owner`) e, ao ser instalado, o olho continua Eterno daquele personagem.

## Rinnegan (olhos do Pain)
* Extraia o Rinnegan do corpo do Pain (SHIFT + botão direito). O item `rinnegan_eye` é instalado como qualquer outro olho.
* **Rinnegan sem Sharingan:** com os DOIS olhos Rinnegan (e nenhum olho Sharingan), apertar **B** abre o Rinnegan direto, sem precisar do Sharingan nem do Eterno. B de novo fecha (comportamento original do Narutoto). O addon libera as conquistas necessárias (`learn_sharingan` … `learn_rinnegan`) e as retira se os olhos saírem.
* Com um olho Rinnegan e outro Sharingan, B abre a forma Sharingan do Narutoto (o Narutoto só tem uma forma ativa por vez); para os poderes do Rinnegan, os dois olhos precisam ser Rinnegan.
* Quem chega ao Rinnegan pelo caminho original do Narutoto (Eterno + conquista do Rinnegan) continua igual: os olhos Eternos viram Rinnegan.

## Arquitetura
* **Cadáveres**: reaproveita o `CorpseEntity` (campo novo `extractedEyes`, salvo em NBT) e o `HokageEntity` morto (NBT persistente). A interação fica em `ForgeEvents.onEntityInteract` (ramo SHIFT, depois do ramo da seringa).
* **Dados**: `PlayerEyes` nos dados persistentes do jogador (`edotensei_eyes`): tipo/dono do olho esquerdo e direito. Copiado em `PlayerEvent.Clone` (sobrevive à morte), salvo com o jogador (sobrevive a sair/entrar e reiniciar o servidor).
* **Servidor autoritativo** (`EyeManager`): extração, retirada, instalação e substituição são validadas no servidor (alcance, estado do olho, item na mão, máscara do cadáver). O item é consumido antes de devolver o olho antigo.
* **Rede** (`ModNetwork`, protocolo "2"): `EyesSyncPacket` (servidor→cliente, para o dono e quem o vê), `EyeProcedurePacket` (efeito de tela), `RemoveEyePacket` e `InstallEyePacket` (cliente→servidor).
* **Poderes**: o Narutoto continua executando os poderes originais. O addon (via reflexão em `NarutotoModVariables.PlayerVariables`, `NarutoBridge`) concede/retira as conquistas `learn_byakugan`, `learn_sharingan`, `learn_mangekyo_sasuke`, `learn_eternal_sasuke` conforme os olhos instalados e desliga `if_byakugan` / `if_sharigan` quando não há olho que os suporte. Byakugan e Sharingan podem ficar ativos ao mesmo tempo, um em cada olho.
* **Compatibilidade**: o transplante original (itens `*_eyeball`, flags `*_transplant`) é absorvido: o olho vira um olho de verdade no primeiro lado livre. Jogadores já Uchiha/Hyuga recebem olhos equivalentes na primeira vez.
* **Renderização** (`client/EyeLayer`): mesma geometria e mesmas texturas do Narutoto, mas desenhando cada METADADE da textura separadamente. As camadas `ByakuganRenderProcedure`, `SharinganRenderProcedure`, `MangekyoRenderProcedure` e `EternalRenderProcedure` do Narutoto são trocadas por esta (as demais, como Rinnegan e Sage, ficam intactas). Olho removido usa `textures/entity/eye_socket.png`.

## Compatibilidade com o addon Mangekyou (narutoto_mangekyou 2.8.0) — opcional
Sem o Mangekyou instalado nada disso faz nada (tudo é por reflexão, sem dependência de compilação).

**Olhos extraídos = implantes do Mangekyou (habilidades).** Instalar um olho `mangekyo_eye` cujo dono é **Itachi, Shisui, Madara ou Sasuke** concede, no mesmo instante, o implante correspondente do Mangekyou e todas as habilidades dele (barra do Narutoto / teclas do Mangekyou):
| Olho (dono) | Habilidades concedidas (valem também para o Eterno do mesmo personagem) |
|---|---|
| Itachi | Novo Amaterasu, Tsukuyomi, Yata no Kagami, Yasaka no Magatama (joia), Izanagi e Izanami (um por olho) |
| Shisui | Novo Amaterasu, Kotoamatsukami, Tsukumo, Lança-broca, Izanagi e Izanami |
| Madara | Rewind, Time Stop, Yasaka no Magatama, Clones de Susanoo, Izanagi e Izanami |
| Sasuke | Novo Amaterasu (+ Susanoo original do Narutoto) |
* O Mangekyou Eterno de um personagem concede o implante desse mesmo personagem (Eterno do Shisui = implante do Shisui, etc.).
* **Instalar um olho o torna o implante ATIVO** (Susanoo e aparência passam a ser do personagem do olho recém-instalado, como no implante por item). Os implantes anteriores e suas habilidades continuam; `Shift + tecla "trocar"` do Mangekyou alterna o ativo.
* **Poderes permanentes:** instalou um olho Mangekyou uma vez e o implante (com todas as habilidades) fica para sempre, mesmo retirando o olho depois.
* **Mas só FUNCIONAM com o Mangekyou Sharingan:** sem nenhum olho Mangekyou/Eterno instalado (ou sem a forma Mangekyou ativa) o addon Mangekyou recusa o uso (`need_mangekyou`). Instalou de novo um olho Mangekyou e ativou a forma (tecla de upgrade), tudo volta a funcionar.
* **Rinne Sharingan vermelho:** quando você já tiver instalado alguma vez os 4 Mangekyous (Itachi, Shisui, Madara, Sasuke) e o Rinnegan, o addon libera o implante Rinne Sharingan do Mangekyou (Mugen Tsukuyomi, Raízes do Shinju, Amenominaka). **O Byakugan não é necessário** (pode ter, não muda nada) e o Mangekyou do Obito também não. Acontece uma vez, com aviso no chat.
* Nenhuma mensagem de "você já possui..." aparece: os implantes são concedidos em silêncio.
* **Cegueira do Izanagi/Izanami:** instalar o olho extraído do **mesmo personagem** que causou a cegueira devolve a visão (mesma regra dos itens do Mangekyou). Enquanto cego, o Mangekyou não aceita implantes novos.
* Para usar as habilidades continua valendo a regra do Mangekyou: a forma Mangekyou precisa estar ativa (tecla de upgrade do Narutoto).

**Renderização.** A camada do Mangekyou (que desenhava os dois olhos de uma vez) é substituída pela camada por olho deste addon, usando as mesmas texturas do Mangekyou (comum, Eterna e "cega"). Assim, um olho Mangekyou do Itachi + um olho comum aparece como metade Mangekyou e metade normal.

**Edo Tensei.**
* Madara e Shisui revividos (ou selvagens) ganham habilidades do Mangekyou quando o addon está instalado: **Madara** — *Rewind* (volta ao lugar e à vida de ~5 s atrás quando está quase morrendo) e *Time Stop* (congela o alvo por 3 s); **Shisui** — *Novo Amaterasu* (fogo preto que segue o alvo por 10 s).
* **Nenhum Mangekyou cai mais de ninguém:** o addon Mangekyou 2.9.0 não larga mais o olho do Itachi/Sasuke e este addon remove o `itachi_eyeball` que o Narutoto original larga do Itachi NPC. Os olhos só se conseguem **extraindo** do cadáver.
* Ninjas **revividos** (e os sacrificados no ritual) **não largam** olhos do Mangekyou, e o corpo de um ninja que estava revivido **não permite extrair olhos** (não dá para multiplicar Dojutsus revivendo o Itachi).

## Compilação
`.github/workflows/build.yml` — roda em push para `main`/`master`, em pull request e manualmente (*Actions → Build mod → Run workflow*). Usa Java 17, Gradle 8.8 (`gradle/actions/setup-gradle`) e publica `build/libs/*.jar` como artefato `edotensei-addon`.
O projeto original não tem `gradlew`; por isso o workflow chama `gradle build` (igual ao workflow que já existia).
