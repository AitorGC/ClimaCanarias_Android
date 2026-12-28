# ClimaCanarias (v4.2.1)

Aplicación meteorológica con pronósticos locales de alta precisión, estado del mar, vigilancia de alérgenos, avisos AEMET y declaraciones oficiales de emergencia del Gobierno de Canarias (1-1-2).

![Android](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/kotlin-%237F52FF.svg?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack_Compose-4285F4?style=for-the-badge&logo=android&logoColor=white)
![Versión](https://img.shields.io/badge/Versi%C3%B3n-4.2.1-blue?style=for-the-badge)

## Novedades de la versión 4.2.0
- **Alertas y Declaraciones de Emergencia del Gobierno de Canarias (1-1-2):** Integración directa con la Dirección General de Emergencias del Gobierno de Canarias para consultar declaraciones oficiales de *Alerta*, *Alerta Máxima* y *Emergencia* (planes PEFMA, PLATECA, PEINCA, INFOCA) de manera independiente a AEMET.
- **Categorización por Zonas AEMET e Islas:** Filtro secundario por zonas de isla (Cumbres de Tenerife/Gran Canaria/La Palma, Norte, Sur, Metropolitana, etc.) y etiquetas visuales con emoticonos para identificar rápidamente el ámbito geográfico delimitado.
- **Gestión Inteligente de Avisos Caducados e Histórico:** Filtrado automático de declaraciones finalizadas o superadas por comunicados posteriores del 1-1-2, archivándolas en un desplegable de *"Historial de Resoluciones Finalizadas"* para mantener limpia la lista activa.
- **Pautas Ciudadanas y Resoluciones Oficiales (PDF):** Recomendaciones cívicas estructuradas sobre movilidad, colegios/clases, trabajo y zonas costeras, junto al botón para abrir/descargar el documento firmado en PDF de la resolución oficial.
- **Subpestaña 1-1-2 y Banner Contextualizado:** Nueva vista en la sección de Alertas con selector por islas/zonas y banner principal que se muestra únicamente cuando la alerta activa afecta a la localidad o zona seleccionada.
- **Notificaciones Push de Protección Civil:** Canal de notificaciones automático en segundo plano para emergencias y alertas máximas decretadas por el Gobierno de Canarias.
- **Renovación del Mapa Interactivo AEMET:** Visualización diferenciada entre avisos costeros marítimos y avisos terrestres por zonas.
- **Nuevo Logotipo e Iconografía:** Actualización del icono de la aplicación y branding visual.

- **Avisos AEMET presentes y previstos:** Visualización y seguimiento de alertas meteorológicas para el momento actual, esta noche, mañana y días venideros.
- **Pantalla de Clima despejada:** En la vista principal solo se muestran avisos activos en tiempo real, manteniendo los avisos previstos organizados en la sección de Alertas.
- **Filtros temporales inteligentes:** Nuevo selector por chips en la pantalla de Alertas para segmentar avisos *En curso* y *Previstos*.
- **Notificaciones automáticas en segundo plano:** Escaneo cada dos horas mediante `WorkManager` para anticipar fenómenos extremos (calor >33°C, calima densa PM10 y alertas AEMET) en ciudades favoritas.
- **Insignias y badges de vigencia:** Indicación clara del periodo de validez y hora estimada de entrada en vigor de cada fenómeno adverso.
- **Widgets de inicio enriquecidos:** Soporte para avisos previstos en los widgets de cabecera.

## Características

- Previsiones meteorológicas detalladas por municipios en todas las islas canarias.
- Consulta de mareas, altura de oleaje, temperatura del agua y estado de las playas.
- Monitorización de calidad del aire y detección temprana de intrusiones de calima.
- Seguimiento personalizado de niveles de polen y alérgenos en suspensión (red REA).
- Alertas y avisos meteorológicos oficiales (AEMET) en tiempo real y anticipados.
- Widgets personalizables para la pantalla de inicio de Android.

## Instalación

Descarga los binarios de la última versión directamente desde la sección de [Releases](https://github.com/AitorGC/ClimaCanarias/releases).

Para compilar e instalar desde el código fuente:

```bash
git clone https://github.com/AitorGC/ClimaCanarias.git
cd ClimaCanarias
./gradlew assembleDebug
./gradlew installDebug
```

## Contribuir

Consulta la [Guía de contribución](https://docs.github.com/es/get-started/exploring-projects-on-github/contributing-to-a-project) para colaborar en el proyecto.

## Créditos

Desarrollado por **Aitor Santana**.

## Licencia

Este proyecto está disponible bajo la licencia [CC BY-NC 4.0](https://creativecommons.org/licenses/by-nc/4.0/legalcode.es).
