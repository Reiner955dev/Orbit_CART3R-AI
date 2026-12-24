# LinErse

LinErse es una tienda Android de aplicaciones, construida como proyecto independiente.

## Estado inicial
Esta primera base contiene una interfaz Android nativa con Jetpack Compose:
- Inicio con aplicaciones destacadas y tendencias de demostración.
- Explorar y categorías.
- Búsqueda local del catálogo de demostración.
- Ficha de aplicación.
- Favoritos locales en memoria.
- Perfil y acceso de demostración.
- Navegación inferior.

**Importante:** el catálogo es de demostración. Todavía no descarga APK reales, no instala paquetes y no tiene autenticación remota conectada. Esas funciones se incorporarán después de integrar un catálogo verificado, el instalador Android y Supabase con políticas de seguridad.

## Requisitos
- Android Studio reciente
- JDK 17
- Android SDK 35

## Compilar
Abre el repositorio en Android Studio y sincroniza Gradle. También puedes ejecutar el workflow de GitHub Actions para compilar el APK de depuración.

## Seguridad
No guardes claves privadas, contraseñas ni secretos de Supabase en el repositorio. Las claves de servidor deben permanecer en un entorno seguro.
