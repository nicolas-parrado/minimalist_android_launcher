# Architecture Specification: Minimalist Hybrid Launcher (Kotlin + Compose)

Este documento define la arquitectura de software, el flujo de datos, la gestión de la persistencia y la sincronización de estados del Launcher Nativo Minimalista. El objetivo principal es mantener un consumo plano de memoria RAM (máximo 15-25MB en reposo) y un uso de CPU cercano al 0% cuando el dispositivo está en segundo plano o el Launcher no está visible.

---

## 1. Stack Tecnológico & Infraestructura de Desarrollo

*   **Lenguaje:** Kotlin 2.x (Optimizado).
*   **UI Framework:** Jetpack Compose con un flujo unidireccional de datos (UDF) y compilador tipado para optimización de recomposiciones.
*   **Asincronía & Hilos:** Kotlin Coroutines utilizando `Dispatchers.IO` para operaciones de disco/I/O y `Dispatchers.Default` para filtrado de texto/listas.
*   **Persistencia Local:** Jetpack DataStore Preferences para configuraciones globales y asignación de favoritos/categorías (asíncrono, basado en hilos sin bloqueo de la UI).
*   **Carga de Imágenes (Iconos):** Coil (Compose Image Loader) configurada con un pool de caché de memoria estricto y descarte automático de bitmaps (*hardware bitmaps* para reducir la huella de RAM).
*   **Entorno:** Desarrollo nativo local en macOS (vía ADB USB/Wi-Fi directo hacia dispositivo físico/emulador). Compilado bajo JDK 17 y Android SDK 36 (Android 16).

---

## 2. Arquitectura de Software (MVI / Clean Architecture Simplificada)

Se utiliza un patrón de arquitectura unidireccional de datos (UDF) implementado mediante capas limpias para desacoplar el estado de la UI de las APIs del Sistema Operativo de Android (`PackageManager`, `NotificationListenerService`).

```
+---------------------------------------------------------------------------------+
|                                    UI LAYER                                     |
|           [HomeScreen]       [DrawerScreen]       [SettingsScreen]             |
+---------------------------------------------------------------------------------+
▲  ▲
│  │ (State / Flows)
|  |
+---------------------------------------------------------------------------------+
|                                 STATE MANAGER                                   |
|                [HomeViewModel]                [DrawerViewModel]                 |
+---------------------------------------------------------------------------------+
▲
│ (Use Cases / Data Interactors)
|
+---------------------------------------------------------------------------------+
|                                  DATA LAYER                                     |
|   [AppRepository]   [NotificationRepository]   [PreferencesRepository]          |
+---------------------------------------------------------------------------------+
▲                        ▲                            ▲
│                        │                            │
+--------┴--------+     +---------┴--------+        +----------┴----------+
| PackageManager  |     | Notification     |        | Android DataStore   |
| (System Apps)   |     | Listener Service |        | (Local Preferences) |
+-----------------+     +------------------+        +---------------------+
```

### Componentes Clave:
1.  **UI Layer (Compose):** Composables puros y eficientes. El paginador principal utiliza un `HorizontalPager` de exactamente **2 páginas** (Página 0 = Home Screen, Página 1 = Cajón de Aplicaciones Completo), eliminando la paginación múltiple de categorías para evitar lag.
2.  **State Manager (ViewModels):** Exponen el estado de la pantalla mediante `StateFlow` derivado de flujos fríos (`sharingStarted = SharingStarted.WhileSubscribed(5000)`). Esto garantiza que si el usuario abre una app a pantalla completa, el ViewModel detiene los flujos de datos y libera la CPU.
3.  **Data Layer (Repositories):** Actúan como la única fuente de verdad (*Single Source of Truth*). `AppRepository` centraliza la caché en memoria de la lista de aplicaciones instaladas para evitar llamadas repetitivas al pesado `PackageManager` de Android. `PreferencesRepository` centraliza el acceso a las configuraciones del usuario a través de `DataStore`.

---

## 3. Gestión Rigurosa de Memoria y CPU (Directrices de Rendimiento)

Para cumplir con la restricción de eficiencia extrema, se implementan las siguientes directrices en el código:

### A. Gestión de Iconos de Aplicaciones
*   **Bitmap Recycling:** Los iconos extraídos mediante `packageManager.getApplicationIcon()` nunca se guardan directamente como objetos `Drawable` pesados en las listas de ejecución continuas.
*   **Hardware Bitmaps:** Se configura Coil para forzar `allowHardware = true`. Esto carga los mapas de bits directamente en la memoria de la GPU (VRAM), dejando la memoria RAM del proceso completamente limpia.

### B. Optimización del Reloj y widget nativo del Home
*   **Cero Coroutine Loops:** Se evita el uso de bucles de retardo continuos (`delay(1000)`) para actualizar la hora.
*   **Broadcast Event-Driven:** Se implementa un `BroadcastReceiver` dinámico suscrito únicamente a `Intent.ACTION_TIME_TICK`. El sistema operativo Android envía este evento exactamente una vez por minuto. El Launcher actualiza la hora y la fecha de forma reactiva exclusivamente ante este estímulo externo.

### C. Ciclo de Vida Inteligente y Sincronización
*   **Visibilidad de la Status Bar:** Un `LaunchedEffect` monitorea el estado del paginador y de la navegación. Oculta la barra de estado superior del sistema en la pantalla Home (Página 0) para evitar la duplicidad del reloj, y la muestra en el Drawer (Página 1) y en los Ajustes.
*   **Cambio de Categorías Instantáneo:** El Dock inferior de categorías del Drawer actualiza directamente el estado en el `DrawerViewModel`. Al no usar transiciones animadas de slide entre categorías, se evita la recomposición de páginas intermedias inactivas, logrando un rendimiento sumamente ágil e inmediato.

---

## 4. Servicios del Sistema y Permisos Críticos

1.  **`android.intent.category.HOME` & `DEFAULT`:** Registra la aplicación ante Android como un Launcher elegible por defecto.
2.  **`NotificationListenerService` (Opcional por configuración):** Servicio que se ejecuta en su propio ciclo de vida acotado para interceptar notificaciones y mostrarlas en la UI del Home bajo el respectivo favorito.
3.  **`QUERY_ALL_PACKAGES`:** Permiso requerido para consultar la totalidad de aplicaciones instaladas e indexarlas de forma correcta en el inicio y en el Drawer.
