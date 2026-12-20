<!-- Creado: 2026-12-19 00:38 -->
<div align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" alt="P3 Calendar" width="120" />
  <h1>P3R Calendar — Android</h1>
  <p>Aplicación nativa de Android para gestionar calendario, horario, materias, pendientes y semestre, sincronizada con la versión web y de escritorio.</p>

  <p>
    <a href="https://github.com/CesarConisllaLavado/P3-Calendar-Android/releases/latest" target="_blank">
      <img src="https://img.shields.io/badge/Android_(.apk)-Descargar_APK-0642F4?style=for-the-badge" alt="Descargar APK" height="40" />
    </a>
    &nbsp;
    <a href="https://calendario-p3r.vercel.app" target="_blank">
      <img src="https://img.shields.io/badge/Versi%C3%B3n_Web-Abrir_aplicaci%C3%B3n-080343?style=for-the-badge" alt="Abrir versión web" height="40" />
    </a>
  </p>
</div>

---

## Acceso y descarga

- **Aplicación Android (`.apk`):** entra a [Última versión (Releases)](https://github.com/CesarConisllaLavado/P3-Calendar-Android/releases/latest) y descarga el archivo **`app-debug.apk`** ubicado en *Assets*.
- **Versión web y escritorio:** [calendario-p3r.vercel.app](https://calendario-p3r.vercel.app) y [Calendario-P3R](https://github.com/CesarConisllaLavado/Calendario-P3R/releases/latest).

> [!NOTE]
> Para recibir avisos puntuales con la app cerrada, acepta el permiso de notificaciones y activa **Alarmas exactas** en **Cuenta y Ajustes**.

## Características principales

- Calendario mensual y semanal con capas (`Eventos`, `Horario` y `Todo`).
- Horario vertical 24 h (`3D` deslizable / `7D`) con edición en dos toques e indicador de hora actual.
- Gestión de materias, pendientes y progreso del semestre.
- Notificaciones locales exactas y sincronización en la nube con Google o Magic Link.

<details>
<summary>Desarrollo local</summary>

Stack: Kotlin 2.0, Jetpack Compose, Material 3, DataStore, OkHttp, `kotlinx.serialization` y `AlarmManager` (`minSdk 26`, `compileSdk 35`).

```bash
gradle assembleDebug
```

</details>
