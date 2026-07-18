# Reglas de Desarrollo del Proyecto Launcher

- **Iconos Vectoriales Obligatorios:** Todos los iconos de la interfaz de usuario creados para este launcher (categorías, botones de ajustes, menús, etc.) deben ser única y exclusivamente **Vector Drawables XML (SVG)** locales de alta definición. Bajo ningún concepto se utilizarán emojis/emoticonos Unicode de texto en menús, docks o cabeceras, ya que restan profesionalidad al diseño estético del producto.
- **Fondo de Calma Mental:** Los fondos de pantalla de colores planos provistos en los ajustes deben estar limitados o priorizados hacia paletas de colores apagadas de baja estimulación (baja dopamina) para mitigar la adicción al uso del teléfono móvil.

# Directrices de Git y Git-Flow del Proyecto

- **Estructura de Ramas del Repositorio:**
  - `main`: Rama de producción estable. Contiene únicamente releases finalizadas. El primer commit estable está etiquetado con la versión `v1.0.0`.
  - `develop`: Rama principal de integración y desarrollo. Todas las nuevas características, refactorizaciones y correcciones del Launcher deben integrarse en esta rama.
- **Git-Flow Workflow:**
  - Para desarrollar nuevas características o ajustes, se deben crear ramas con el prefijo `feature/` a partir de `develop` (ej. `feature/ajustes-de-reloj`).
  - Para correcciones rápidas de errores en producción, se deben crear ramas con el prefijo `hotfix/` a partir de `main` e integrarlas de vuelta tanto en `main` como en `develop`.
- **Idioma y Formato de Commits:**
  - Todos los mensajes de commit generados por la IA en este repositorio deben ser estrictamente en **Español**.
  - Se debe utilizar el formato de **Conventional Commits** en español (por ejemplo: `feat: agregar configuración de cuadrícula...`, `fix: corregir visibilidad de barra de estado...`, `refactor: optimizar llamadas de paginado...`).
