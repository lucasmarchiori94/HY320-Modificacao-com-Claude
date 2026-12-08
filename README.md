# HY320 (variante HTC): tela inicial própria e ajustes pelo ADB

Tudo o que foi feito para deixar um projetor **HY320** (Allwinner H713, Android 11, firmware da HTC) mais rápido e mais fácil de usar com o controle remoto, sem trocar o sistema e sem root. O trabalho foi feito pelo Wi-Fi, com ADB a partir de um PC com Windows.

O destaque é uma **tela inicial própria** (`tela-inicial/`), leve (cerca de 40 a 55 MB de RAM), no estilo Android TV, com categorias editáveis, temas e atalho para o ajuste de imagem por cima do vídeo.

| Tema Claro | Tema Vidro |
|---|---|
| ![Tela inicial no tema Claro](docs/img/tela-inicial-clara.png) | ![Tela inicial no tema Vidro](docs/img/tela-inicial-vidro.png) |

![Painel de categorias](docs/img/painel-categorias.png)

## Índice

- [Aparelho](#aparelho)
- [Tela inicial própria](#tela-inicial-própria)
- [Como montar e instalar a tela inicial](#como-montar-e-instalar-a-tela-inicial)
- [Ajustes feitos no projetor](#ajustes-feitos-no-projetor)
- [Apps instalados](#apps-instalados)
- [IP fixo](#ip-fixo)
- [Descobertas sobre o firmware](#descobertas-sobre-o-firmware)
- [Como desfazer](#como-desfazer)
- [Limitações conhecidas](#limitações-conhecidas)
- [Arquivos](#arquivos)
- [Créditos](#créditos)

## Aparelho

| Item | Valor |
|---|---|
| Modelo | HY320 (o sistema se identifica como `adt3`; o nome HY320 fica em `persist.sys.modelName`) |
| Chip | Allwinner H713 (`ro.hardware=sun50iw12p1`) |
| Sistema | Android 11 (API 30), só 32 bits (`armeabi-v7a`) |
| Firmware | `UI_Veng.projector.20241226`, variante **HTC** (pacotes `com.htc.*`, `com.hotack.*`) |
| Tela | 1920×1080, 320 dpi |
| Google | Play Store presente, mas o aparelho **não é certificado** pelo Google |

Existem outras variantes do HY320 (ChipTrip, Fungo) com pacotes diferentes. O que está aqui foi testado só na variante HTC.

## Tela inicial própria

Pacote `com.hy320.telainicial`, código em [`tela-inicial/`](tela-inicial/). Feita em Java puro, sem bibliotecas e sem Gradle.

### O que ela tem

- **Fileiras no estilo Android TV.** Cada fileira é uma categoria. As categorias iniciais são *Apps favoritos*, *Entradas e sistema*, *Games e transmissão* e *Lojas*.
- **Categorias editáveis.** O botão de categorias no topo (triângulo, círculo e quadrado) abre um painel onde dá para:
  - criar, renomear e apagar categorias;
  - mudar a ordem das fileiras;
  - escolher quais apps ficam em cada categoria (um app pode estar em mais de uma).
- **Segurar OK num app** abre as opções: mover para a esquerda ou para a direita, escolher as categorias do app ou tirá-lo da fileira. Em *Todos os apps*, segurar OK escolhe as categorias.
- **App novo instalado:** ao voltar para a tela inicial, ela pergunta em qual categoria colocar o app (ou "agora não").
- **Cartões cheios.** Apps sem banner de TV ganham uma arte que ocupa o cartão inteiro:
  - ícone adaptativo: a camada de fundo cobre o cartão e o desenho da frente fica grande no meio;
  - ícone comum: o cartão ganha a cor da borda do ícone (ou a cor média dele).
- **Temas:** Claro, Vidro (fundo colorido com cartões translúcidos) e Escuro, com 7 cores de destaque. No tema Vidro os textos têm sombra para ficarem legíveis.
- **Botão Imagem:** abre um **painel de imagem em português** (`ImagemActivity`) na lateral direita, sem escurecer o que está atrás. Tem modo de imagem, luz de fundo, brilho, contraste, cor, matiz, nitidez, **gama**, temperatura de cor e, em *Avançado*, luz de fundo dinâmica, contraste dinâmico, realce do preto e redução de ruído. As setas ◀ ▶ mudam o valor na hora; *Voltar ao padrão* pede OK duas vezes. No fim há um atalho para o painel original (inglês). Se o serviço de imagem não responder, o botão abre o painel original.
- **Botão de configuração do controle durante um vídeo:** o sistema sempre abre o menu azul da HTC. O serviço `Vigia` da tela inicial percebe isso, volta na hora para o app que estava aberto (o vídeo, a HDMI) e abre o painel de imagem por cima dele, com o vídeo atrás. Na tela inicial o botão continua abrindo o menu da HTC.
- **Destaque sem cortes:** o cartão ou botão em foco cresce um pouco e aparece sempre inteiro, inclusive na beirada da tela (fim das fileiras, bordas de *Todos os apps*, engrenagem do topo). No último cartão de uma fileira, a seta para o lado não faz nada, em vez de pular para outra fileira.
- **Foco no mesmo lugar:** ao sair de um painel (Imagem, Categorias, Temas, engrenagem) com Voltar, o foco volta para o botão ou app onde estava.
- **Engrenagem:** abre o menu antigo de configurações da HTC (rede, Bluetooth, projeção, keystone, áudio etc.).
- **HDMI:** cartão que abre a entrada HDMI do fabricante (`com.softwinner.awsource`).
- **Kick:** o cartão abre o app oficial de TV se ele estiver instalado; se não estiver, abre o site no navegador TV Bro.
- **Todos os apps** roda num processo separado (`:todos`), que é encerrado ao sair, para não prender memória.

### Uso pelo controle

| Ação | Resultado |
|---|---|
| OK | Abre o app |
| Segurar OK | Opções do app (mover, categorias, tirar) |
| Início, depois o botão Imagem | Painel de imagem por cima da tela inicial |
| Botão de configuração, com um app ou vídeo aberto | Painel de imagem por cima do vídeo |
| Botão de configuração, na tela inicial | Menu antigo da HTC |

### Onde ficam os dados

Tudo fica em `SharedPreferences` (`tela`) do app:

| Chave | Conteúdo |
|---|---|
| `categorias` | JSON com a lista de `{nome, apps}` |
| `apps_conhecidos` | Apps já vistos, para detectar instalações novas |
| `tema`, `cor` | Tema e cor de destaque |

### Código

| Arquivo | Papel |
|---|---|
| `MainActivity.java` | Tela inicial: barra do topo e fileiras montadas a partir das categorias |
| `Categorias.java` | Modelo das categorias (JSON), migração da versão antiga, detecção de apps novos |
| `Dialogos.java` | Janelas de escolha: categorias do app, apps da categoria, app novo, digitar nome |
| `Painel.java` | Base dos painéis laterais escuros |
| `CategoriasActivity.java` | Painel de categorias |
| `TemasActivity.java` | Painel de temas |
| `TodosAppsActivity.java` | Grade com todos os apps instalados |
| `ImagemActivity.java` | Painel de imagem em português |
| `Qualidade.java` | Conversa com o serviço de imagem do projetor (HIDL `ITvServer`) |
| `Vigia.java` | Serviço que troca o menu da HTC pelo painel de imagem quando há um app aberto |
| `Atalhos.java` | Atalhos especiais (HDMI, Kick, Configurações, Imagem), como abrir cada item, banners e ícones |
| `Bloco.java` | O cartão 16:9: banner, arte cheia a partir do ícone, foco e rótulo |
| `Grade.java` | Monta fileiras e grades de cartões |
| `Tema.java` | Cores e fundos de cada tema |

## Como montar e instalar a tela inicial

### Requisitos no PC (Windows)

- **ADB** (Android Platform Tools). Pelo winget: `winget install Google.PlatformTools`.
- **JDK 17** da Microsoft (`winget install Microsoft.OpenJDK.17`).
- **Android SDK** em `%LOCALAPPDATA%\Android\Sdk` com `build-tools;34.0.0` e `platforms;android-30`.

As ferramentas do Android não aceitam acentos no caminho. Por isso o script monta tudo em `%LOCALAPPDATA%\tela-inicial-build` e só copia o APK final de volta.

### No projetor

1. Ative as **Opções do desenvolvedor** e a **Depuração USB** (depuração pela rede).
2. Descubra o IP do projetor (em Configurações > Rede, ou no roteador).

### Montar e instalar

```powershell
cd tela-inicial
.\montar.ps1                          # só gera TelaInicial.apk
.\montar.ps1 -Instalar 192.168.0.50   # gera, instala e define como tela inicial
```

Com `-Instalar`, o script:

1. confere se o aparelho é mesmo o projetor (`ro.hardware=sun50iw12p1`) antes de mexer em qualquer coisa;
2. instala o APK;
3. compila o app em modo `speed`;
4. define a tela como inicial (`cmd package set-home-activity`).

Na primeira montagem o script cria uma chave de assinatura própria em `tela-inicial/chave/`. **Guarde essa chave e não publique:** sem ela não dá para atualizar o app instalado sem desinstalar antes.

## Ajustes feitos no projetor

Todos os ajustes são reversíveis. Apps de sistema foram só **desativados** (`pm disable-user`), nunca apagados.

### Otimização base

Aplicada com o [mini otimizador](projetor-hy320-mini-otimizador-main/) (veja [Créditos](#créditos)):

- apps compilados para código nativo;
- animações mais curtas;
- serviços desnecessários do fabricante desativados, entre eles a loja e o atualizador da HTC (`com.htc.storeos`, `com.htc.htcotaupdate`) e os atualizadores `android.rockchip.update.service` e `com.softwinner.update`.

### Controle travando

| Ajuste | Como |
|---|---|
| Keystone automático desligado | Menu antigo > Projeção > Correção de Keystone > "Tempo automático" OFF |
| Sons de clique desligados | `settings put system sound_effects_enabled 0` |
| HDMI-CEC desligado | `settings put global hdmi_control_enabled 0` |
| Pendrive reconhecido | `setprop persist.sys.usb0device 0` e reiniciar |
| Apps que ficavam rodando escondidos | `cmd appops set <pacote> RUN_ANY_IN_BACKGROUND ignore` (Aptoide TV, Globoplay) |
| Tela inicial da HTC | Desativada (substituída pela tela própria) |

### Apps removidos ou desativados

- **Desinstalados:** TV Launcher, Projectivy, Eppi Cinema, +SBT, GTV e o Prime Video versão celular (`com.amazon.avod.thirdpartyclient`). O Prime Video de TV (`com.amazon.amazonvideo.livingroom`) continua.
- **Só desativados** (são do sistema): Calculadora, Música, OfficeSuite.

## Apps instalados

| App | Pacote | Origem | Observação |
|---|---|---|---|
| Moonlight | `com.limelight` | F-Droid | Streaming de jogos do PC |
| Kick (Android TV) | `com.kick.mobile` | APKMirror | Não aparece na Play Store deste aparelho |

### Apps que vieram do APKMirror

**Netflix de TV não funciona neste projetor.** A versão 13.x recusa o aparelho na abertura (`RASP threat detected (ROOT)` no registro, porque o SELinux do firmware vem permissivo de fábrica). A 8.3.11 (linha `arm-v7a`, Android 5.1+) abre, mas a Netflix responde com o erro **-13**, "esta versão não é compatível com o seu aparelho" ([ajuda da Netflix](https://help.netflix.com/en/node/100226)): o projetor não é certificado e só tem Widevine L3 (`liboemcrypto.so` ausente). Por isso fica só a **Netflix de celular** (`com.netflix.mediaclient` 8.121.2), que funciona. Se a de TV for removida, a tela inicial devolve a de celular ao lugar dela e a chama só de "Netflix".

O Kick não aparece na Play Store porque o aparelho não é certificado. Eles vêm como **pacote dividido** (`.apkm`, que é um zip com `base.apk` e os "splits"). Antes de instalar, confira:

1. **O hash do arquivo baixado** com o SHA-256 que o site mostra.
2. **A assinatura dos APKs:** `apksigner verify --print-certs base.apk`. O certificado precisa ser o da empresa (na Netflix, `O=Netflix, Inc.`).

Este aparelho é só 32 bits, então instale apenas o split `armeabi_v7a` (e o de densidade `xhdpi`, se houver):

```powershell
adb -s <ip>:5555 install-multiple base.apk split_config.armeabi_v7a.apk split_config.xhdpi.apk
```

Os APKs de terceiros (Kick, Netflix) são de propriedade das empresas e **não podem ser redistribuídos**. Por isso não estão neste repositório.


## IP fixo

O IP do projetor mudava a cada conexão (DHCP), o que atrapalhava o ADB. Para fixar:

1. Abra o menu de rede **padrão do Android**:

   ```powershell
   adb shell am start -n com.android.tv.settings/.connectivity.NetworkActivity
   ```

   O menu de Wi-Fi da HTC (o azul) não tem essa opção.

2. Entre na rede conectada > **Configurações de IP** > **Estático**.
3. Preencha:
   - **Endereço IP:** o IP que ele já usa;
   - **Gateway:** o endereço do roteador;
   - **Prefixo:** `24`;
   - **DNS 1:** o roteador;
   - **DNS 2:** `8.8.4.4`.

Isso vale só para aquela rede Wi-Fi. Para evitar conflito, vale reservar o mesmo IP no roteador (reserva de DHCP pelo endereço MAC do projetor).

## Descobertas sobre o firmware

Coisas que não estão documentadas e custaram tempo para descobrir:

- **Não use serviço de acessibilidade.** O fabricante alterou o `services.jar` (`DisplayContent.enableNfxAccessibility`): a cada troca de janela em foco, o sistema apaga a lista de serviços de acessibilidade, exceto o da Netflix (`com.android.nfx`). Religar um serviço faz a janela perder o foco e o controle trava. Por isso não existe atalho global de tecla para o painel de imagem.
- **Botão Menu (82) e Settings (176):** o próprio sistema (`PhoneWindowManager.interceptMenuKeyDown`) intercepta e abre `com.htc.htcsettings/com.htc.activity.HomeActivity` (o componente está fixo no código; com `persist.sys.settings_all=1`, que é o padrão aqui, abre sempre). Nenhum app recebe essa tecla.
  - Contorno usado pela tela inicial: um serviço lê os eventos de uso (`UsageStatsManager`, ~a cada 400 ms) e, quando o menu da HTC abre por cima de outro app, reabre o app e o painel de imagem. Precisa de `appops set com.hy320.telainicial GET_USAGE_STATS allow` e `SYSTEM_ALERT_WINDOW allow` (sem a segunda, o Android 11 bloqueia abrir telas a partir do serviço: "Abort background activity starts").
- **Teclas 10010 e 10011:** o `TvWindowManager` trata essas teclas (gerenciador de arquivos e `com.android.tv.launcher/...AppsActivity`), mas nenhum mapa de teclas do controle (`/vendor/usr/keylayout/*.kl`) gera esses códigos.
- **Valores de imagem por código:** o painel do sistema usa o serviço HIDL `vendor.aw.homlet.tvsystem.tvserver@1.0::ITvServer` (classe `com.softwinner.PQControl`). Chamadas: `setPQValue(índice, valor)` = 97, `getPQValue(índice)` = 98, `setPictureModeByName` = 99, `getPictureModeName` = 100, `getPictureModeList` = 102, `resetAllSettings` = 103. Índices: 1 brilho, 2 contraste, 3 cor, 4 matiz, 5 nitidez, 6 luz de fundo (0 a 100); 7 TNR, 8 SNR, 9 DCI, 10 extensão de preto (0 desligado a 3 alto); 11 gama (0 a 4 = 1.8, 2.0, 2.1, 2.2, 2.4); 12 temperatura de cor (0 padrão, 1 fria, 2 quente, 3 usuário); 13 luz de fundo dinâmica (0/1). Um app comum consegue chamar pelo `HwBinder` (por reflexão), porque o SELinux está permissivo.
- **Painel de imagem:** `com.android.tv.settings/.device.displaysound.aw_displaysound.PictureSettingsActivity` é exportado e abre como painel lateral por cima de qualquer app. Tem brilho (backlight), contraste, brilho, nitidez, cor, matiz e modo de imagem. No fim fica **Advance Settings** (`PictureAdvanceSettingsActivity`, não exportada), com gama, temperatura de cor, DCI, TNR/SNR e luz de fundo dinâmica.
  - Os valores vão para o serviço HIDL `vendor.aw.homlet.tvsystem.tvserver@1.0::ITvServer` (classe `com.softwinner.PQControl`, gama = índice 11). Um app comum não tem acesso a ele, por isso o ajuste é feito pelo painel do sistema.
  - Para abrir por cima de outro app: abra o app primeiro e chame o painel uns 900 ms depois. Iniciar os dois juntos (`startActivities`) deixa o painel escondido atrás.
- **Entrada HDMI:** `com.softwinner.awsource/.MainActivity`.
- **Gerenciador de arquivos:** `com.softwinner.TvdFileManager/.MainUI`.
- **Receptor Miracast:** `com.softwinner.miracastReceiver/.Miracast`.
- **ADB pela rede:** a porta 5555 só abre depois de reiniciar o projetor com a Depuração USB ligada.
- **Simular o controle de verdade:** `sendevent` em `/dev/input/event6` (`sunxi-ir-uinput`). Teclas injetadas com `input keyevent` não passam pelos mesmos filtros. Evite `input tap`, que coloca o sistema em modo de toque.
- **Atualização:** o atualizador da HTC (servidor `ota.triplesai.com`) respondeu "sem atualização" para `UI_Veng.projector.20241226`.

## Como desfazer

| O quê | Comando |
|---|---|
| Voltar a tela inicial da HTC | `adb shell pm enable com.htc.htclauncherhighenglishd08` e escolher a tela inicial de novo |
| Tirar as permissões do atalho de imagem | `adb shell appops set com.hy320.telainicial GET_USAGE_STATS default` e o mesmo com `SYSTEM_ALERT_WINDOW` |
| Remover a tela própria | `adb shell pm uninstall com.hy320.telainicial` |
| Reativar um app desativado | `adb shell pm enable <pacote>` |
| Remover o Kick de TV | `adb shell pm uninstall com.kick.mobile` |
| Voltar o IP automático | Menu de rede padrão > rede > Configurações de IP > DHCP |
| Otimização base | `restaurar-hy320.ps1` do mini otimizador |

Ao terminar, desligue a **Depuração USB** no projetor.

## Limitações conhecidas

- **Atalho de imagem pelo controle:** o menu azul da HTC aparece por menos de um segundo antes do painel. Com um app aberto, o menu da HTC só é alcançado pela engrenagem da tela inicial.
- **A entrada HDMI** não mostrou imagem nos testes; não se sabe se funcionava antes das mudanças.
- **O painel de imagem do sistema** continua em inglês (não aceita tradução por overlay); a tela inicial usa o próprio painel em português no lugar dele.
- **A tela inicial** foi testada só neste aparelho e firmware.

## Arquivos

| Caminho | Conteúdo |
|---|---|
| `tela-inicial/` | Código da tela inicial e o script `montar.ps1` |
| `tela-inicial/res/` | Manifesto, ícones vetoriais e estilos |
| `docs/img/` | Capturas de tela |
| `projetor-hy320-mini-otimizador-main/` | Mini otimizador usado na otimização base (projeto de terceiros, licença MIT) |

Ficam **fora** do repositório (veja `.gitignore`):

- `apks-guardados/`: APKs de terceiros;
- `tela-inicial/chave/`: chave de assinatura;
- `tela-inicial/build/` e o APK montado;
- `backup/`: identificadores do aparelho e nomes de rede.

## Créditos

- **Mini otimizador do HY320:** licença MIT, © 2026 cavaleiro-ai. Incluído em `projetor-hy320-mini-otimizador-main/` com a licença original.
- **Correções do controle travando:** vieram de [ClaudioSeguraCorreia/hy320-launcher](https://github.com/ClaudioSeguraCorreia/hy320-launcher).
- **[TV Bro](https://github.com/truefedex/tv-bro):** navegador usado como reserva do Kick.
- **[Moonlight](https://moonlight-stream.org/):** streaming de jogos do PC.
