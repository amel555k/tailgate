# Tailgate

**Tailgate** is a monorepo for remotely managing a **Linux** machine from an **Android** app: system info and distro-themed UI, resource monitoring, power actions (suspend / shutdown / reboot), file browsing and download, and a restricted terminal over WebSockets. The backend is a **Ktor** (Netty) HTTP + WebSocket server; the client is **Jetpack Compose** with **Retrofit** (REST) and **Ktor client** (WebSockets).

## Screenshots

| Landing | Home |
|:---:|:---:|
| ![Landing](screenshots/slika1.png) | ![Home](screenshots/slika2.png) |

| Monitor | Terminal |
|:---:|:---:|
| ![Monitor](screenshots/slika3.png) | ![Terminal](screenshots/slika4.png) |

## Repository structure

| Path | Description |
|------|-------------|
| `server/` | Ktor JVM server: Kotlin 1.9.23, JDK 21, Ktor 2.3.10. Listens on **0.0.0.0:8080** by default (`server/src/main/kotlin/main.kt`). |
| `server/src/main/kotlin/` | Application wiring (`Application.kt`), routes, models, config. |
| `android/` | Android app (`com.amko.tailgate`), minSdk 26, Jetpack Compose, Retrofit, OkHttp, Ktor WebSocket client. |
| `android/app/src/main/java/com/amko/tailgate/` | UI (`ui/screens`, `ui/theme`), ViewModels, `network/`, `storage/` (saved servers and theme). |

```
Android (Compose)          Ktor server :8080
       │                          │
       ├── Retrofit ──────────────┼── POST /auth/login
       │                          ├── (JWT + X-API-Key) /system/*
       ├── Ktor WebSocket ────────┼── /terminal/stream
       └──                        └── /files, /files/download
```

## Prerequisites

- **Server:** JDK **21**, Git.
- **Android:** **Android Studio** (or Android SDK) with tooling compatible with the versions in `android/gradle/libs.versions.toml` (e.g. AGP 9.1.1, Kotlin 2.2.10).

## Server: clone, configure, run

### Clone

```bash
git clone <your-repo-url> tailgate
cd tailgate
```

### Configuration

Create **`server/config/server.properties`** (paths are relative to the working directory when you start the server—running `./gradlew run` from `server/` is typical):

```properties
USERNAME=admin
PASSWORD=your-secure-password
API_KEY=your-long-random-api-key
JWT_SECRET=your-secret-at-least-32-characters-long
ROOT_PATH=/
ALLOWED_COMMANDS=ls,df -h,free -h
```

| Property | Purpose |
|----------|---------|
| `USERNAME` / `PASSWORD` | Login for `POST /auth/login`; server returns a JWT. |
| `API_KEY` | Required header **`X-API-Key`** on all routes except `/auth/*`. |
| `JWT_SECRET` | HMAC secret for JWT signing and verification. |
| `ALLOWED_COMMANDS` | Comma-separated whitelist for **sudo** commands on the WebSocket terminal. |
| `ROOT_PATH` | Loaded from config (reserved for future use; file routes use the `path` query as provided). |

If the file is missing, insecure defaults apply—**do not expose that to the internet**.

### Run

```bash
cd server
./gradlew run
```

You should see the application start and listen on **http://0.0.0.0:8080**.

### Linux / systemd

Power actions use **`systemctl`** (suspend, poweroff, reboot). Stats use **`/proc/meminfo`**, **`top`**, and disk usage on **`/`**.

## Android app: open, build, connect

1. Open the **`android/`** folder in Android Studio.
2. Run on a device or emulator, or build: `./gradlew assembleDebug` from `android/`.
3. On the **landing** screen, add a server: **IP**, **API key** (must match server), **username** / **password** (must match server). The app calls **`http://<ip>:8080/`** (cleartext HTTP is enabled in the manifest for local/LAN use).
4. **Emulator:** use **`10.0.2.2`** to reach a server running on your development machine.

Optional reference: `android/app/src/main/java/com/amko/tailgate/network/AppConfig.example.kt` (example constants; the app stores real values per server in preferences).

## API summary

| Area | Authentication |
|------|----------------|
| `POST /auth/login` | None (JSON body: username, password). |
| `/system/*`, `/files`, `/files/download`, WebSocket `/terminal/stream` | **`Authorization: Bearer <jwt>`** and **`X-API-Key`**. |

