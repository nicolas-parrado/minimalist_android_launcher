# Design & UI/UX Specification: Minimalist Hybrid Launcher

Este documento define las directrices estéticas, el comportamiento de la interfaz de usuario (UI), los componentes de Jetpack Compose y la experiencia de usuario (UX) del Launcher. El diseño está enfocado en mitigar la fatiga cognitiva y el ruido visual, aislando los elementos que disparan la dopamina inmediata.

---

## 1. Principios del Diseño Visual

*   **Tipografía como Estructura:** No hay contenedores pesados ni bordes innecesarios. La separación visual se logra mediante el espacio en blanco (*whitespace*), variaciones de peso tipográfico (Thin, Light, Regular) y escala de color.
*   **Iconos Vectoriales Obligatorios:** Todos los iconos de la interfaz de usuario creados para este launcher (categorías, botones de ajustes, menús, etc.) son única y exclusivamente **Vector Drawables XML (SVG)** locales de alta definición, eliminando el uso de emojis Unicode de texto en menús, docks o cabeceras para un acabado premium.
*   **Paleta de Baja Estimulación (Baja Dopamina):** Los fondos de pantalla de colores planos provistos en los ajustes están limitados o priorizados hacia paletas de colores apagados de baja estimulación para mitigar la adicción al uso del teléfono móvil.
*   **Foco en el Home:** La pantalla principal actúa como un espacio de calma mental. Solo muestra información de contexto pasiva y los accesos directos favoritos strictly definidos por el usuario.

---

## 2. Pantalla 1: Home Screen (Espacio de Calma)

### A. Componente: Widget de Información (Superior Izquierda)
*   **Contenido:** Hora actual y fecha completa del día de hoy presentadas por separado de forma limpia.
*   **Comportamiento:** Se actualiza pasivamente una vez por minuto a través del evento del sistema `ACTION_TIME_TICK`.
*   **Configuración Independiente:** 
    *   **Hora (Reloj):** Tamaño ajustable de 24sp a 72sp, tipografía (Default, Serif, Monospace, Sans Serif, Cursive) y color (colores planos de baja dopamina y ajuste RGB manual de 0 a 255).
    *   **Fecha:** Tamaño ajustable de 12sp a 32sp, tipografía (Default, Serif, Monospace, Sans Serif, Cursive) y color (colores planos de baja dopamina y ajuste RGB manual de 0 a 255).

### B. Componente: Lista de Favoritos Estáticos
*   **Estructura:** Una columna vertical alineada a la izquierda que contiene entre 0 y 8 aplicaciones elegidas manualmente por el usuario.
*   **Estética:** Nombres de las aplicaciones limpios y alineación de iconos proporcional al texto.
*   **Capa de Notificaciones (Integrada):**
    *   Si la previsualización de texto está **desactivada**: Muestra el nombre de la app de forma estática.
    *   Si la previsualización de texto está **activada**: Despliega el texto de la última notificación recibida directamente debajo del nombre de la app en una tipografía más pequeña, con un tono gris atenuado y truncado a una sola línea.

---

## 3. Pantalla 2: App Drawer (Cajón Lateral por Categorías)

Se accede mediante un **desplazamiento lateral (Swipe Horizontal)** desde la pantalla Home hacia la izquierda.

```
+-------------------------------------------------------------+
| [🔍 A B C D E F ... ] <- Matriz de Búsqueda Táctil          |
|                                                             |
|          App 1             App 2             App 3          |
|         [Icono]           [Icono]           [Icono]         |
|         Nombre            Nombre            Nombre          |
|                                                             |
|          App 4             App 5             App 6          |
|         [Icono]           [Icono]           [Icono]         |
|         Nombre            Nombre            Nombre          |
|                                                             |
| [💬]    [🌐]    [🎮]    [🎬]    [🛠️]    [⚙️] <- Dock Categorías |
+-------------------------------------------------------------+
```

### A. Componente: Matriz de Búsqueda Táctil (Superior)
*   **UX Sin Teclado:** Evita el despliegue del teclado virtual del sistema para reducir la fricción. Muestra una cuadrícula horizontal de letras fijas (de la A a la Z, más un carácter '#' para números).
*   **Comportamiento del Filtro:** Al tocar una letra de la matriz, la pantalla filtra instantáneamente y muestra en una cuadrícula todas las aplicaciones instaladas en el dispositivo cuyo nombre comience con dicha letra o número.

### B. Componente: Rejilla de Aplicaciones (Centro)
*   **Estructura:** Un componente `LazyVerticalGrid` de Compose. Muestra las aplicaciones en formato de cuadrícula limpia.
*   **Columnas Dinámicas:** Se puede configurar dinámicamente entre **3 y 6 columnas horizontales**. El tamaño del icono y de la fuente calza de forma exacta en la pantalla:
    *   *3 columnas:* Icono `52.dp`, fuente `12.sp`.
    *   *4 columnas:* Icono `46.dp`, fuente `11.sp`.
    *   *5 columnas:* Icono `38.dp`, fuente `10.sp`.
    *   *6 columnas:* Icono `32.dp`, fuente `9.sp`.
*   **Interacciones:**
    *   *Tap Corto:* Lanza la aplicación.
    *   *Long Press:* Abre un menú contextual para mover la app de categoría, añadir/quitar de favoritos o ver información del sistema.

### C. Componente: Dock Inferior de Categorías (Persistent Dock)
*   **Estructura:** Dock inferior fijo con 6 pestañas táctiles con iconos vectoriales en alta definición:
    1.  **Comunicación (💬 - ic_chat.xml)**
    2.  **Internet (🌐 - ic_web.xml)**
    3.  **Juegos (🎮 - ic_game.xml - joystick retro de gran tamaño)**
    4.  **Multimedia (🎬 - ic_media.xml - caja de YouTube con triángulo central)**
    5.  **Utilidades (🛠️ - ic_tools.xml - llave y martillo)**
    6.  **Configuración (⚙️ - ic_settings.xml)**
*   **Herramientas Rápidas:** La cabecera del cajón expone un icono de lupa para la búsqueda por inicial y un icono de bolsa (`Play Store`) para accesos directos rápidos.

---

## 4. Menú de Ajustes del Launcher
*   **Fondo Gris Oscuro Estático:** El fondo de Ajustes es siempre un gris oscuro sólido (`#101010`) para mantener el minimalismo, salvo al entrar en "Fondo de Pantalla" para permitir la vista previa del velo y colores planos.
*   **Soporte de Fondos de Pantalla:**
    *   *Fondo del Sistema (Translúcido)*
    *   *Fondo de Galería Personalizado*
    *   *Color Plano de Baja Dopamina* (Paleta horizontal e interactivo RGB manual de 0 a 255).
*   **Velo con Gradiente de Traslucidez Horizontal:** Para fondos de sistema o galería, se aplica un degradado horizontal (Izquierda: 95% opacidad para asegurar la legibilidad del reloj y favoritos. Derecha: opacidad configurable por el usuario desde 0% a 100%, iniciando en 50%). Se puede elegir también el color del velo (negro u otros tonos planos).
*   **Estilo de Iconos:** Originales, Escala de Grises y Silueta Monocromática. Admite packs de iconos de terceros.
*   **Configuración de Cuadrícula:** Selector del número de columnas del Drawer (3 a 6) con vista previa en tiempo real.
*   **Gestión de Favoritos mediante Drag & Drop:** Lista de los 8 favoritos organizada por arrastre sostenido y fluido de elementos, utilizando un signo menos rojo minimalista (`ic_minus.xml`) para eliminarlos.
*   **Ajustes de Reloj y Fecha:** Menú independiente con tarjeta de vista previa simulada en tiempo real.