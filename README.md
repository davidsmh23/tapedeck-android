# Tapedeck (Android)

App Android de https://music-dw.davidsmh.es (Tapedeck) con login por Pocket ID.

**Compartir → descargar:** en YouTube Music (o YouTube/SoundCloud) pulsa *Compartir* y elige
**Tapedeck (M4A)**: la canción se encola en el servidor como M4A sin abrir nada más.
Si la sesión ha caducado, se abre la app para iniciar sesión y la descarga se envía sola después.

La APK se compila con GitHub Actions al subir un tag `v*` y se adjunta a la Release
(mismos secretos `KEYSTORE_B64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` que admin-panel-android).
