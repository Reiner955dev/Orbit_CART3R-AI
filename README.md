# LinErse

LinErse es una tienda Android de aplicaciones, construida como proyecto independiente.

## Estado actual
La aplicación Android con Jetpack Compose incluye:
- Inicio, explorar, categorías y búsqueda de catálogo de demostración.
- Ficha de aplicación y favoritos locales en memoria.
- Perfil con inicio de sesión Google conectado al módulo Auth de Supabase.
- Sesión persistente administrada por Supabase Auth.
- Tabla `public.profiles` creada con RLS, políticas de lectura/actualización por propietario y creación automática del perfil al registrarse.
- Cierre de sesión.
- Flujo OAuth PKCE con retorno a la app mediante el enlace `linerse://auth-callback`.

**Importante:** el catálogo todavía es de demostración. No descarga APK reales ni instala paquetes. Favoritos y preferencias aún no se sincronizan con la nube.

## Supabase y Google
- Proyecto Supabase: `LinErse`.
- Android applicationId: `com.linerse.store`.
- Supabase Auth usa Google OAuth mediante el cliente Web configurado en Google Cloud.
- El secreto OAuth de Google se configura únicamente en el panel de Supabase; nunca se incluye en la app ni en GitHub.
- En Supabase Dashboard > Authentication > URL Configuration, añade `linerse://auth-callback` a **Additional Redirect URLs**.
- En Authentication > Providers > Google, confirma que Google esté activado y que estén guardados el Web Client ID y su Client Secret.
- En Google Cloud, el cliente Web debe conservar el callback de Supabase: `https://vhxkbbqosbgubftjiezv.supabase.co/auth/v1/callback`.

## Requisitos
- Android Studio reciente
- JDK 17
- Android SDK 35

## Compilar
Abre el repositorio en Android Studio y sincroniza Gradle. El workflow de GitHub Actions compila el APK de depuración y lo publica como artifact cuando se ejecuta correctamente.

## Seguridad
- La clave publishable de Supabase se usa en el cliente Android; nunca incluyas la clave `service_role` ni una secret key en la aplicación.
- No guardes el Client Secret de Google ni contraseñas en el repositorio.
- Las tablas públicas futuras deben tener RLS activado y políticas específicas antes de guardar datos de usuarios.
