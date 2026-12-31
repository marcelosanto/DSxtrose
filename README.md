# DSxtrose

Emulador de Nintendo DS para Android, da Capixaba Apps & Games.

> **Estado atual (0.1.0):** o core **DSperate** real já está integrado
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

Nas branches principais, nas tags `v*` e nas execuções manuais, o CI gera **DSxtrose-release-arm64** quando os segredos de assinatura estão configurados. O pacote contém APK, AAB e SHA256SUMS. Sem a chave, o push de branch mantém o debug e o envio de tags ou a execução manual informa o erro. O CI guarda os artefatos por 30 dias para release e 14 dias para debug. A publicação na loja é manual.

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

### Enviar do GitHub para o Google Play

Use o ambiente `play-interno` do GitHub e restrinja o acesso à branch padrão e às tags de confiança. No Google Cloud, ative a Google Play Android Developer API, crie uma conta de serviço e configure [Workload Identity Federation para o GitHub](https://github.com/google-github-actions/auth#workload-identity-federation-through-a-service-account). Restrinja o provedor ao repositório `marcelosanto/DSxtrose` e ao ambiente `play-interno`. Conceda à identidade federada a função Workload Identity User somente nessa conta. Na Play Console, dê à conta de serviço acesso apenas ao DSxtrose para visualizar o app e gerenciar versões de teste.

Em Settings → Environments → play-interno, adicione as variáveis `PLAY_WIF_PROVIDER` (identificador completo do provedor) e `PLAY_SERVICE_ACCOUNT` (e-mail da conta). Não é necessário guardar uma chave JSON do Google no GitHub.

1. Resolva a versão interna anterior na Play Console e incremente `versionCode` em `app/build.gradle.kts`. A versão 0.1.0 usa o código 1.
2. Envie a alteração à branch padrão. Em Actions → Android CI → Run workflow, marque a opção de enviar o rascunho de teste interno.
3. Para automatizar também nas tags `v*`, configure a variável **do repositório** `PLAY_DRAFT_ON_TAG=true`. Escolha um único envio por código de versão.
4. Confira a versão na Play Console, acrescente as notas e selecione os testadores. O workflow não inicia distribuição nem publica em produção.
