# BT Remote (Android ↔ Android) — Controle de Multimídia via Bluetooth
Criado por **AlphaDevs**

Um app Android para controlar **multimídias/Android Auto head units/tablets Android** usando **outro Android como controle remoto**, via **Bluetooth (RFCOMM/SPP)**.

Ele também inclui um **Player local (USB/Pasta)** usando **ExoPlayer (Media3)**.

---

## ✨ Funcionalidades

### ✅ 1) Receptor (Multimídia)
Roda no dispositivo que **vai receber os comandos** (ex: multimídia Android no carro).

- Fica aguardando conexão Bluetooth (RFCOMM/SPP)
- Recebe comandos simples (texto, 1 linha por comando)
- Executa ações de mídia:
  - Volume + / -
  - Play/Pause
  - Próxima / Anterior
  - Avançar / Voltar (seek) por teclas de mídia

> O receptor roda como **Foreground Service** para não ser morto facilmente pelo Android.

### ✅ 2) Transmissor (Celular Controle)
Roda no celular que **vai enviar os comandos**.

- Lista dispositivos **pareados**
- Conecta ao receptor via UUID fixo
- Envia comandos por botão (texto com `\n`)

### ✅ 3) Player (USB / Pasta)
Um player simples para tocar músicas de uma pasta escolhida pelo usuário.

- Seleciona uma pasta via seletor do Android (Storage Access Framework)
- Lista arquivos de áudio e reproduz com ExoPlayer
- Controles: Play/Pause, Next/Prev, Seek ±10s

### ✅ 4) Configurações
- Alternar **Modo Claro/Escuro** (persistido em SharedPreferences)

---

## 🧠 Como funciona (visão rápida)

- Comunicação Bluetooth: **RFCOMM (SPP-like)** usando um **UUID fixo** compartilhado entre Transmissor e Receptor.
- Protocolo: **mensagens em texto** (uma por linha).
- O receptor traduz comandos em:
  - `AudioManager.adjustStreamVolume(...)`
  - `AudioManager.dispatchMediaKeyEvent(...)`

---

## 🎮 Comandos suportados (protocolo)

O transmissor envia exatamente estas strings (com `\n` no final):

- `VOL_UP`
- `VOL_DOWN`
- `PLAY_PAUSE`
- `NEXT`
- `PREV`
- `SEEK_FWD`
- `SEEK_BACK`

> Se você quiser adicionar novos botões, basta criar um novo comando e tratar no `ReceiverService.onCommand()`.

---

## 📱 Controlando Spotify / YouTube Music / Outros apps
O BT Remote **não “toca Spotify dentro do app”**.

Ele envia **teclas de mídia do Android** (Play/Pause/Next/Prev etc). Então:

1. Abra o app de música na multimídia (Spotify/YouTube Music/etc)
2. Dê Play
3. Use o Transmissor — os comandos controlarão o app que estiver em reprodução.

> Para tocar Spotify “dentro” do app, seria necessário usar integração oficial (ex.: Spotify SDK + login).

---

## 🔐 Permissões (Android 12+)
O app usa permissões de Bluetooth compatíveis com Android 12+:

- `BLUETOOTH_CONNECT`
- `BLUETOOTH_SCAN`

E, para Android 11 ou menor:

- `BLUETOOTH`
- `BLUETOOTH_ADMIN`

Além disso:

- `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_CONNECTED_DEVICE`
- `MODIFY_AUDIO_SETTINGS`

> No Android 12+ é obrigatório conceder `BLUETOOTH_CONNECT` para listar e conectar.

---

## ✅ Requisitos
- **Android Studio** (recomendado: versão recente)
- **JDK 17**
- `minSdk 24` (Android 7.0+)
- `targetSdk 34`

Dependências principais:
- AndroidX AppCompat / Material
- AndroidX Preference
- AndroidX DocumentFile
- Media3 ExoPlayer

---

## 🚀 Como rodar (teste rápido)

### 1) Clonar e abrir
- Clone o repositório
- Abra no Android Studio (Gradle Sync)

### 2) Rodar em 2 dispositivos
Você precisa de **2 Androids**:

- **Dispositivo A (Multimídia)** → Receptor
- **Dispositivo B (Celular)** → Transmissor

### 3) Parear via Bluetooth
No Android, vá em **Configurações → Bluetooth** e pareie os dois dispositivos (isso é obrigatório para aparecer na lista).

### 4) Iniciar o Receptor
No dispositivo A:
- Abra o app
- Toque em **Receptor**
- O app inicia o serviço em foreground

### 5) Conectar e controlar
No dispositivo B:
- Abra o app
- Toque em **Transmissor**
- Selecione o dispositivo A na lista
- Clique em **Conectar**
- Use os botões (Volume / Mídia / Seek)

---

## 🧩 Build / APK

### Debug APK (Android Studio)
`Build → Build Bundle(s) / APK(s) → Build APK(s)`

Saída padrão:
`app/build/outputs/apk/debug/app-debug.apk`

### Via terminal
```bash
./gradlew assembleDebug
