<!-- Creado: 2026-12-19 00:38 -->
# P3 Calendar — Android (Kotlin + Jetpack Compose)

Aplicación nativa Android para **P3 Calendar** con estética Persona 3 Reload, sincronización con el mismo backend (`https://p3-r-calendario-backend.vercel.app`) y notificaciones exactas en segundo plano mediante `AlarmManager`.

## Características incluidas

- **5 pestañas principales** en barra inferior P3R (icono minimalista + etiqueta corta con doble cinta inclinada blanca y carmesí):
  - `Cal.`: vista **Mes** y **Semana**, selector de capas (`Eventos | Horario | Todo`, reinicia a `Eventos` al volver a `Cal.`), anillo cian permanente en hoy, pulsación larga con aro amarillo de llenado (`Editar Día`), doble toque para crear, agenda integrada y tarjeta de próximo hito/semestre.
  - `Horario`: vista vertical **`3D` deslizable** por defecto + botón **`7D`** compacto, **24h (`00:00–23:00`)** con auto-scroll y resalte en vivo de la hora actual (línea + píldora amarilla `HH:mm`), etiquetas `HH:30` dinámicas solo donde haya eventos en media hora, packing automático de solapamientos, altura mínima completa para eventos puntuales, bloques micro compactos, doble toque para editar, modo edición en **2 toques** y ficha de detalle en solo lectura.
  - `Mat.`: catálogo CRUD de materias con códigos, horarios, barra de progreso y acceso rápido `+ Evento`.
  - `Tareas`: filtros (`Todos`, `Exám.`, `Entreg.`, `Listos`), alta rápida y marcado con tachado.
  - `Sem.`: 3 KPIs, mapa interactivo de semanas (`S1..SN` con salto directo al calendario) y lista de hitos.
- **Sheets nativos (`ModalBottomSheet`)**: crear/editar evento puntual (`Lugar / Detalle` opcional) o actividad recurrente con `slots[]` múltiples y vigencia (`Para siempre` / `Semestre` / `Fechas`), botón **Eliminar** dentro del modal de edición, gestor (`Día` / `Eventos` / `Horario`), detalle solo lectura (sin borrado accidental), confirmación de borrado con espera `1.5s`, formulario de materia, cuenta/ajustes y reinicio seguro.
- **Autenticación y sincronización**: Google OAuth (Chrome Custom Tabs) y Magic Link usando el deep link `p3calendar://auth/callback`, persistencia local con `DataStore` (offline-first) y `GET`/`PUT /api/state` con `recurring`.
- **Notificaciones en español natural** (`En 1 h`, `En 30 min`, `En 10 min`, `Ahora`):
  - Eventos puntuales: `60 min` antes.
  - Horario presencial: `60 min` y `30 min` antes.
  - Horario virtual: `60 min`, `10 min` y `0 min` (al empezar).
  - Reprogramación automática tras reinicio o cambio de hora/zona horaria (`BootReceiver`).

> **Nota de diseño móvil:** no incluye el mini reloj blanco dentro de la barra superior para evitar duplicar el reloj nativo de Android.

## Estructura del proyecto

```text
android/
├── .github/workflows/build-apk.yml   # Compilación automática del APK en GitHub Actions
├── gradle/
│   ├── libs.versions.toml            # Versiones centralizadas (AGP 8.7.3, Kotlin 2.0.21, Compose BOM)
│   └── wrapper/gradle-wrapper.properties
├── app/
│   ├── build.gradle.kts              # compileSdk 35, minSdk 26, API_BASE_URL
│   └── src/main/
│       ├── AndroidManifest.xml       # Permisos + deep link p3calendar://auth/callback + Receivers
│       ├── res/                      # Fondos, iconos y tema P3R
│       └── java/com/p3calendar/app/
│           ├── P3CalendarApp.kt      # Canales de notificación
│           ├── MainActivity.kt       # Edge-to-edge + deep link + permiso POST_NOTIFICATIONS
│           ├── data/                 # Modelos, defaults, DataStore, ApiClient, CalendarRepository
│           ├── notifications/        # AlarmScheduler, ReminderReceiver, BootReceiver
│           ├── util/DateUtils.kt
│           └── ui/                   # theme/, components/, screens/
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

## Subir a tu nuevo repositorio de GitHub

Crea un repositorio vacío en GitHub (por ejemplo `P3R-Calendario-Android`) sin README ni `.gitignore`, y luego ejecuta desde la carpeta `android/`:

```powershell
cd android
git init
git add .
git commit -m "feat: initial P3 Calendar Android Kotlin Compose app"
git branch -M main
git remote add origin https://github.com/TU_USUARIO/P3R-Calendario-Android.git
git push -u origin main
```

## Obtener el APK sin instalar Android Studio

El workflow [build-apk.yml](.github/workflows/build-apk.yml) compila el APK automáticamente en cada push a `main` o `develop` usando `gradle/actions/setup-gradle@v4` con Gradle `8.10.2` (no requiere `gradle-wrapper.jar` en el repo).

1. Ve a la pestaña **Actions** de tu repo en GitHub.
2. Abre la ejecución más reciente de **Build Android APK**.
3. Descarga el artifact **P3-Calendar-Android-debug** (contiene `app-debug.apk`).
4. Opcional: crea un tag `v1.0.0` y haz push para que el APK quede adjunto automáticamente en **Releases**:

```powershell
git tag v1.0.0
git push origin v1.0.0
```

## Abrir en Android Studio (opcional)

1. Instala **Android Studio** con Android SDK 35 y JDK 17.
2. Abre la carpeta `android/` con **File → Open**.
3. Espera a que Gradle sincronice y pulsa **Run** en un emulador o teléfono con depuración USB activada.

## Requisitos del backend

Para que el horario recurrente se sincronice y el login móvil vuelva a la app, el backend (`P3R-Calendario-Backend`) debe tener desplegados los cambios de:
- Tabla `p3_user_recurring` y soporte de `recurring` en `GET`/`PUT /api/state` y `GET /api/recurring`.
- Redirect permitido `p3calendar://auth/callback` en `getSafeFrontendRedirect`.
