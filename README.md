# NEXIFY MUSIC

Reproductor musical futurista para Android con almacenamiento local permanente, extracción e importación de archivos ZIP y copias de seguridad portátiles.

## Características principales

- **Diseño Oscuro Neón**: Tema negro obsidiana con acentos azul neón, cian y morado, tipografía personalizada (`Orbitron` y `Plus Jakarta Sans`), visualizador animado y diseño adaptable para teléfonos y tablets.
- **Menú Principal Independiente**:
  - **SUBIR MÚSICA**: Importación de canciones individuales (`MP3`, `WAV`, `OGG`, `M4A`, `AAC`) y archivos `.ZIP` con extracción automática, barra de progreso en tiempo real y gestión de copias de seguridad.
  - **VER MÚSICA**: Reproductor y biblioteca limpia (sin botones de subida), con buscador y pestañas **Todas**, **Recientes** y **Favoritos**.
- **Almacenamiento Permanente Offline**:
  - Guarda los archivos de audio completos dentro del almacenamiento privado permanente del dispositivo (`filesDir/nexify_music/`) indexados con **Room (SQLite)** y **DataStore**.
  - Conserva toda la biblioteca al cerrar la app o reiniciar el dispositivo.
  - Evita duplicados mediante huella **SHA-256** + nombre y tamaño.
  - Límite inicial de **16 canciones** ampliable desde la pantalla de almacenamiento (`32`, `64`, `128`, `Ilimitado`).
  - Eliminación únicamente bajo confirmación explícita del usuario.
- **Reproductor Musical Completo**:
  - Reproducir/Pausar, Anterior/Siguiente, barra de progreso interactiva, control de volumen, reproducción aleatoria (*Shuffle*), repetición (`OFF`, `ALL`, `ONE`), cola de reproducción y portadas incrustadas.
- **Copias de Seguridad ZIP**:
  - Exporta todas las canciones y metadatos (`nexify_manifest.json`) a un archivo `.zip`.
  - Restaura copias `.zip` sin eliminar canciones existentes y evitando duplicados.
- **MODO JUEGO (Roblox, Free Fire y Otros Juegos)**:
  - Servicio de reproducción en segundo plano (`mediaPlayback`) con controles multimedia en notificación y `MediaSession` para cambiar de canción sin salir del juego.
  - Mezclador **Modo Audio Gamer** con volumen independiente para escuchar los efectos del juego junto con tu música y opción para evitar que el juego pause NEXIFY MUSIC.
  - Detección y lanzamiento directo de juegos instalados (Roblox, Free Fire / MAX, Minecraft, Call of Duty Mobile y cualquier otra app/juego instalado).
- **Soporte de Videos MP4 y Más**:
  - Importación de videos (`MP4`, `MKV`, `WEBM`, `MOV`, `3GP`) desde la galería (Photo Picker sin permisos), desde Archivos/Descargas o dentro de archivos `.ZIP`.
  - Reproductor de video integrado con pantalla completa, pestaña dedicada **Videos**, miniatura automática y respaldo en copias `.ZIP`.
