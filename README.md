# Minimalist Hybrid Launcher

Un launcher nativo minimalista e híbrido para Android 16 (API 36) diseñado para promover la calma mental, mitigar la adicción al uso del dispositivo móvil y proporcionar un entorno visual sumamente premium, limpio y de baja estimulación dopaminérgica.

Inspirado en filosofías de diseño minimalista como el *Smart Launcher* y la productividad enfocada de *BuJo + GTD*, este launcher redefine la interacción con el smartphone eliminando ruidos visuales innecesarios en la pantalla principal y estructurando el acceso a las aplicaciones de manera lógica, limpia y fluida.

---

## 📸 Previsualización en Vivo (Capturas Reales)

A continuación se muestran capturas de pantalla del launcher tomadas directamente desde un dispositivo físico en tiempo real:

| Pantalla de Inicio (Home) | Cajón de Aplicaciones (Drawer) | Ajustes del Launcher |
|:---:|:---:|:---:|
| ![Pantalla de Inicio](./screenshots/home.png) | ![Cajón de Aplicaciones](./screenshots/drawer.png) | ![Ajustes](./screenshots/settings.png) |

---

## ✨ Características Principales

### 1. Pantalla de Inicio Limpia (Cero Ruido)
*   **Calma Mental:** El Home Screen está 100% libre de indicadores visuales innecesarios, notificaciones acumulativas en iconos o textos instructivos. Muestra de forma elegante únicamente el reloj, la fecha del día y una lista ordenada vertical de tus accesos favoritos (máximo 8).
*   **Reloj y Fecha Personalizados por Separado:** Permite ajustar independientemente el tamaño, la tipografía (Serif, Monospace, Sans Serif, Cursive o Default) y el color (paletas predefinidas de baja dopamina o selector RGB manual) de la hora y de la fecha.
*   **Gestión Inteligente de la Status Bar:** La barra de estado superior del sistema (batería, cobertura WiFi, iconos pequeños) se oculta automáticamente al estar en el Home para evitar la duplicidad de la hora y despejar el fondo de pantalla, pero se vuelve a mostrar de manera fluida al acceder al cajón o a los ajustes.

### 2. Cajón de Aplicaciones Categorizado (Drawer)
*   **Paginación Pura de 2 Canales:** El desplazamiento lateral (Slide) con el dedo solo se permite para transitar de forma fluida entre el Home (Página 0) y el Cajón de Aplicaciones (Página 1).
*   **Cambio de Categoría Instantáneo:** Las categorías del cajón (Comunicación, Internet, Juegos, Multimedia, Utilidades y Ajustes) se seleccionan de forma instantánea a través del dock inferior con iconos vectoriales de alta definición, eliminando cualquier animación de slide horizontal para evitar el lag de renderizado y agilizar la navegación.
*   **Cuadrícula Ajustable Dinámicamente:** Permite configurar entre **3 y 6 columnas horizontales** en el cajón. El tamaño de los iconos y las fuentes se escalan de forma inversa y proporcional en tiempo real para calzar a la perfección en la pantalla.
*   **Búsqueda Alfabética Rápida:** Filtra aplicaciones instantáneamente tocando la letra inicial en una elegante matriz táctil flotante.

### 3. Personalización Estética Premium
*   **Edge-to-Edge y Transparencias:** Soporte nativo de pantalla completa. El fondo de pantalla y los degradados fluyen por detrás de la barra de navegación del sistema y los botones virtuales de Android sin ningún recuadro negro.
*   **Velo con Gradiente de Traslucidez Horizontal:** Los fondos del sistema o de galería se atenúan mediante un gradiente horizontal que conserva un velo del 95% de opacidad a la izquierda (para resguardar la perfecta legibilidad del reloj y accesos directos favoritos) y aplica el porcentaje de translucidez elegido por el usuario (inicia en 50%) a la derecha para apreciar la imagen de fondo.
*   **Selector de Colores de Baja Dopamina:** Paletas en tonos apagados y relajantes (arcilla, oliva, pizarra, arena, gris oscuro, negro OLED) con controles RGB interactivos mediante valores editables de 0 a 255.
*   **Efectos de Iconos e Icon Packs de Terceros:** Admite renderizar iconos en su color original, escala de grises para mitigar la adicción visual, o silueta monocromática minimalista, además de cargar paquetes de iconos de terceros instalados desde la Google Play Store.
*   **Gestión de Favoritos mediante Drag & Drop:** Reorganiza tus 8 accesos favoritos manteniendo presionado y deslizando de forma continua el ítem a través de múltiples espacios.

---

## 🛠️ Tecnologías Utilizadas

*   **Lenguaje:** Kotlin
*   **UI Framework:** Jetpack Compose (Kotlin DSL)
*   **Persistencia:** Jetpack DataStore Preferences (Lecturas/escrituras asíncronas y sin bloqueos del hilo principal)
*   **Carga de Imágenes y Fondos:** Coil (Coroutines Image Loader)
*   **Arquitectura:** MVVM (Model-View-ViewModel) con Unidirectional Data Flow (UDF) y asincronía basada en Kotlin Coroutines & Flow.
*   **Compatibilidad:** Android 16 (API 36) / Target SDK 36.

---

## 📂 Estructura del Proyecto

*   `app/src/main/java/com/tropa/launcher/`
    *   `MainActivity.kt`: Punto de entrada de la aplicación, contenedor principal del paginador de dos páginas, la pantalla del cajón de aplicaciones y la lógica de insets y status bar.
    *   `SettingsScreen.kt`: Interfaz gráfica interactiva de los menús de ajustes (fondos, cuadrícula, reloj, iconos, favoritos).
    *   `HomeComponents.kt`: Elementos visuales reutilizables como el reloj digital reactivo, la lista de favoritos y resoluciones de icon packs.
    *   `AppModel.kt`, `AppRepository.kt` y `PreferencesRepository.kt`: Capa de datos del sistema para el listado de aplicaciones y persistencia de configuraciones de usuario en DataStore.
    *   `HomeViewModel.kt`, `DrawerViewModel.kt` y `SettingsViewModel.kt`: Controladores de estado de UI y lógica de negocio.

---

## 🚀 Instalación y Despliegue

### Requisitos
*   JDK 17 o superior.
*   Android SDK 36 (Android 16).
*   Un dispositivo físico o emulador con Android 16.

### Compilar e Instalar
Puedes compilar e instalar el proyecto en tu dispositivo conectado mediante ADB corriendo el siguiente comando desde la raíz del proyecto:

```bash
./gradlew installDebug
```

Para establecer el Launcher como la pantalla de inicio por defecto de tu smartphone:
1.  Ve a **Ajustes** -> **Aplicaciones** -> **Aplicaciones predeterminadas**.
2.  Selecciona **Pantalla de inicio** y elige **Minimalist Hybrid Launcher**.
