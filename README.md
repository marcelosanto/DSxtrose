# DSxtrose

Emulador de Nintendo DS para Android, da Capixaba Apps & Games.

> **Versão em desenvolvimento (0.1.1):** o core **DSperate** real já está integrado
> (JIT AArch64, FreeBIOS embutida — nenhum dump de BIOS é necessário).
> É a primeira versão jogável: vídeo nas duas telas, touch/stylus,
> áudio, savestates, battery save e cheats Action Replay. Ainda é uma
> versão inicial — espere arestas e reporte o que encontrar.

## O que já funciona

- Biblioteca de jogos: escolha uma pasta de ROMs (`.nds`/`.zip`) pelo
  seletor de arquivos do Android e o app sincroniza títulos, capas e
  favoritos.
- Tela de detalhes do jogo, com cheats (importação de `usrcheat.dat`).
- Controles na tela com skins e editor de layout, além de suporte a
  controle Bluetooth/USB com mapeamento.
- Ajustes de layout das duas telas, filtros e preferências salvas.
- Gerenciador de BIOS/firmware, com verificação dos arquivos importados
  (opcional: a FreeBIOS embutida já roda os jogos sem nenhum dump).
- Savestates em slots, battery save automático com backup, cheats
  Action Replay ligáveis durante o jogo e áudio do console.

## Requisitos

- Android 8.0 (API 26) ou mais novo.
- Aparelho **arm64-v8a** (a grande maioria dos celulares atuais).
- ROMs dos seus próprios jogos, em arquivos `.nds` (ou `.zip` contendo
  um `.nds`). O DSxtrose não vem com nenhum jogo nem BIOS da Nintendo.

## Instalação

1. No GitHub, abra **Actions → Android CI**, selecione uma execução bem-sucedida e baixe **DSxtrose-debug-arm64** em **Artifacts**. Extraia o APK do ZIP.
2. Abra o arquivo no celular e permita a instalação de apps de fontes
   desconhecidas, se o Android pedir.
3. Abra o DSxtrose, toque em **Abrir pasta de ROMs** e escolha a pasta
   onde estão seus jogos.

## Builds automáticas

O workflow `.github/workflows/android.yml` roda os testes unitários e gera o APK debug em pushes de branches, pull requests, tags `v*` e execuções manuais. Para iniciar manualmente, use **Actions → Android CI → Run workflow**.

Nas branches principais, nas tags `v*` e nas execuções manuais, o CI gera **DSxtrose-release-arm64** quando os segredos de assinatura estão configurados. O pacote contém APK, AAB e SHA256SUMS. Sem a chave, o push de branch mantém o debug e o envio de tags ou a execução manual informa o erro. O CI guarda os artefatos por 30 dias para release e 14 dias para debug. Nas tags estáveis, dois jobs independentes publicam os arquivos no GitHub Releases e enviam o AAB para um rascunho interno da Play Console.

### Assinatura do DSxtrose

O projeto usa JDK 17, SDK 36, NDK 26.3.11579264 e CMake 3.22.1. A chave PKCS12 de envio usa o alias `dsxtrose-upload`. Guarde uma cópia protegida da pasta local `keystores/dsxtrose` fora do checkout antes de limpar ou mover o projeto. Não envie seu conteúdo para o Git.

Para compilar localmente com `upload.p12` e `password` nessa pasta, execute:

```bash
./gradlew --no-configuration-cache :app:testDebugUnitTest :app:assembleRelease :app:bundleRelease
bash scripts/validar-release.sh
```

Use `dist/DSxtrose-release.aab` na Play Console e `dist/DSxtrose-release.apk` para instalação direta. Confira se a assinatura instalada permite atualizar sem perder os dados. A chave de envio pode diferir da chave de distribuição do Google Play.

Para configurar o GitHub Actions uma vez, autentique o GitHub CLI e execute `bash scripts/configurar-segredos.sh`. Ele configura `ANDROID_KEYSTORE_BASE64` e `ANDROID_KEYSTORE_PASSWORD` no repositório marcelosanto/DSxtrose. A senha da chave e do arquivo é a mesma. O validador confere o certificado esperado em ambos os pacotes.

Textos de divulgação em [DESCRICOES.md](DESCRICOES.md).

## Uso

- **Biblioteca:** toque num jogo para ver detalhes ou iniciar.
- **Durante o jogo:** os botões na tela imitam o portátil; dá para
  trocar de skin, inverter as telas e ajustar o layout no menu.
- **Controle físico:** conecte um controle Bluetooth/USB e ajuste o
  mapeamento na aba **Controles**.
- **BIOS:** não precisa de nenhum arquivo — a FreeBIOS embutida cuida
  da inicialização. O gerenciador de BIOS é opcional.

## Desempenho

**Modo leve** reduz a frequência de apresentação para aproximadamente 30 quadros por segundo em jogos que rodam a 60 FPS e usa o filtro Pixel Nítido. Desativá-lo restaura o filtro escolhido. O indicador de FPS do app conta quadros emulados. A tela única copia apenas o LCD exibido e aceita a caneta quando o LCD inferior está visível. Miniaturas de estados continuam incluindo os dois LCDs.

O JNI grava diretamente nos bitmaps Android de um conjunto de três pares. A interface recebe o par mais recente a cada sincronização de tela. O log inclui consultas e acertos no detector de laços ociosos (`idleChecks`, `idleHits`), blocos traduzidos e invalidados (`jitBlocks`, `jitInvalidated`), instruções que recorreram ao interpretador (`jitFallback`) e acelerações da espera da BIOS ARM7 (`arm7Wait`). Esses valores são diferenças por janela de medição.

Para comparar builds use a mesma cena, temperatura e configuração. O padrão de release é O3 com ThinLTO. Para variar um fator de cada vez, use `-Pdsxtrose.thinLto=OFF` e depois acrescente `-Pdsxtrose.opt=2`. Use o mesmo APK de referência para controlar o efeito do modo leve.

Treino opcional em Linux com Android ARM64 conectado por ADB, JIT autorizado no aparelho e ROMs próprias. O script transfere um arquivo por vez para uma pasta temporária no aparelho e remove essa pasta ao sair. O treinador roda fora do app com entrada fixa por 3.600 quadros por ROM. O perfil LLVM fica em `build/pgo` e só entra no build que indicar seu caminho. Refaça o treino para cada revisão do core e NDK.

```bash
bash scripts/treinar-pgo.sh /caminho/jogo1.nds /caminho/jogo2.nds
./gradlew :app:assembleRelease -Pdsxtrose.profile=build/pgo/core.profdata
```

O JIT precisa estar permitido nas configurações gerais e no jogo. Reabra o jogo para aplicar a mudança. O menu de pausa indica se o DSperate conseguiu ativá-lo ou se usou o interpretador.

Nos detalhes do jogo, **Global** segue a preferência geral e **Auto** força o modo automático. O antigo valor padrão por jogo (-1) passa a seguir a preferência geral. Se você tinha escolhido Auto para uma ROM e usa um valor fixo global, selecione Auto novamente nessa ROM.

O frameskip **Auto** pede ao DSperate para omitir um desenho quando o emulador acumula mais de meio quadro de atraso. Depois de cada pedido, solicita um quadro desenhado. Use **0** para desativar o salto em velocidade normal. O turbo prioriza o último quadro do lote. O core pode recusar saltos para proteger a captura de vídeo do jogo.

Para comparar duas builds no mesmo aparelho, use a mesma cena, configurações e velocidade. Com o Android conectado por ADB, habilite o diagnóstico antes de abrir o jogo.

```sh
adb shell setprop log.tag.DSxtrosePerf DEBUG
adb logcat -s DSxtrosePerf:D
```

A cada 300 lotes, compare `emuFPS` (quadros emulados), `publishedFPS` (pares de bitmaps atualizados na interface) e `p95BatchUs` (percentil 95 do lote, incluindo fila, sem espera do limitador ou da apresentação assíncrona). A 1×, cada lote equivale a um quadro. A publicação não mede a taxa física da tela.

As médias em microssegundos por quadro emulado separam `coreUs` (run_frame), `bridgeUs` (restante da chamada JNI de execução, incluindo entrada e decisão de salto), `audioUs` (drenagem, reamostragem e envio à fila) e `copyJniUsPerFrame` (cópia dos LCDs, incluindo zeros nos saltos). `presentUs` é a média por par publicado na UI. A escrita no AudioTrack roda em outra thread. `audioQueuedFrames` mede a fila de software em pares estéreo. Compare a variação dos contadores cumulativos `audioDroppedFrames` e `underruns` durante a mesma cena. Para desligar, execute `adb shell setprop log.tag.DSxtrosePerf INFO` e reabra o jogo.

## Créditos

- **DSperate**, de **beebono** — o core de emulação de Nintendo DS do
  DSxtrose (código-fonte vendorizado em `app/src/main/cpp/dsperate/`,
  base v4.6.0; patches Android marcados com "Patch DSxtrose").
- **FreeBIOS** — a BIOS livre de Nintendo DS usada como alternativa aos
  arquivos originais.
- Interface em Kotlin/Jetpack Compose.

Nintendo DS é marca da Nintendo. Este projeto não é afiliado à Nintendo
e não distribui jogos, BIOS nem firmware proprietários.

## Licença

O DSxtrose é software livre, distribuído sob a
[GNU General Public License v3.0](LICENSE) (GPLv3), por incorporar o
core DSperate. Veja o arquivo `LICENSE` para o texto completo.

## Entrega por tag

### Configuração inicial

Autentique o GitHub CLI e a CLI do Google Cloud com acesso administrativo aos recursos necessários. Use o projeto Google Cloud da Capixaba. Revise os scripts antes de executá-los.

```bash
gh auth login
gcloud auth login
bash scripts/configurar-segredos.sh
bash scripts/configurar-play.sh ID_DO_PROJETO_GOOGLE_CLOUD
```

O primeiro script usa a chave local e interrompe se os segredos já existirem. O segundo habilita as APIs, cria uma conta de serviço dedicada e configura [Workload Identity Federation](https://github.com/google-github-actions/auth#workload-identity-federation-through-a-service-account) com o GitHub. Salva `PLAY_WIF_PROVIDER` e `PLAY_SERVICE_ACCOUNT` no ambiente `play-interno`. Não é necessário armazenar chave JSON da conta de serviço no GitHub.

Na Play Console, conceda à conta indicada acesso somente ao DSxtrose para visualizar o app e gerenciar versões de teste. Restrinja o ambiente e a criação de tags no GitHub aos responsáveis pela distribuição. As permissões de produção ficam fora deste fluxo.

### Criar a próxima versão

Atualize `.github/play/pt-BR.txt` com as novidades, faça commit e envie a branch. Marque o commit validado pelo CI com uma tag estável crescente. Exemplo para a primeira atualização:

```bash
git tag -a v0.1.1 -m "DSxtrose 0.1.1"
git push origin v0.1.1
```

O workflow aceita `vMAJOR.MINOR.PATCH`, com até três dígitos em MINOR e PATCH. Calcula o código como `major × 1000000 + minor × 1000 + patch − 999`. Assim, v0.1.1 usa código 2 e v0.1.2 usa 3. Não reutilize tags ou códigos para binários diferentes.

- **GitHub Releases** recebe APK, AAB e SHA256SUMS após testes e validação da assinatura, JNI e alinhamento. Um release existente com hashes diferentes gera erro.
- **Play Console** recebe o AAB em teste interno como rascunho, com notas em português. A versão nova atualiza o rascunho anterior da faixa, inclusive o 0.1.0. O fluxo preserva versões concluídas e interrompe diante de um lançamento em andamento, suspenso ou com vários pacotes pendentes. Não inicia distribuição.
- **Falha de acesso ao Play** não bloqueia o GitHub Release. Após corrigir permissões, reexecute apenas os jobs com falha para reutilizar o mesmo artefato. A opção manual na branch padrão usa a versão local do Gradle.

### Benchmark em Android

O HUD mostra FPS emulado / publicado e a velocidade relativa a 59,8261 Hz. Por exemplo, 60/30 FPS a 100% é esperado no modo leve. A segunda taxa conta trocas de bitmaps pela interface.

Com o celular autorizado por USB, antes de abrir a ROM, execute no computador:

```sh
python3 scripts/benchmark.py teste-A > /tmp/dsx-A.csv
```

Abra o jogo e mantenha a mesma cena e os mesmos ajustes nas duas builds. Registre modelo, Android, JIT e cena. Descarte os primeiros cinco minutos de aquecimento e colete por mais 30 minutos. Encerre com Ctrl+C. Repita com outro nome e arquivo para a segunda build. O ID da ROM é local à biblioteca. Para converter um log salvo, acrescente `--log arquivo.log`.

Compare janelas de 300 lotes em 1×. Observe p95BatchUs, memória nativa em KiB e variação dos contadores acumulados de underruns e descartes por sessão. A cada 30 segundos o script tenta registrar temperatura da bateria em décimos de °C, nível da bateria e estado térmico do Android. Campos vazios indicam dados indisponíveis ou sem nova leitura. A bateria não mede a temperatura da CPU. Evite inferir consumo com o aparelho carregando.

### Recuperação de save

Se o arquivo de bateria estiver vazio ou só restar o backup, a abertura é interrompida. Com o app fechado, preserve cópias dos dois arquivos. Se tiver acesso ao diretório privado do aplicativo, copie o backup válido de `battery/<saveKey>.sav.bak` para `battery/<saveKey>.sav` mantendo o original. Confira o progresso sem restaurar um estado antigo. Não limpe os dados do aplicativo.
