# Rincón Sur: control de probadores

Evaluación Parcial 4 · DSY1105 Desarrollo de Aplicaciones Móviles

## 1. Nombre del proyecto

**Rincón Sur – Control de probadores.** App móvil de apoyo para el personal de vestuario de la tienda departamental Rincón Sur. Permite saber qué probadores están disponibles, ocupados o en limpieza, avisa cuando una ocupación supera los 30 minutos y deja **cada utilización registrada en un historial** que se puede consultar, corregir y eliminar.

El caso trabaja con información ficticia: la app no identifica clientes ni se conecta a sistemas reales de la tienda.

## 2. Integrantes

| Integrante          | Rol principal      |
|---------------------|--------------------|
| _Carla Acuña_       | _desarrolladora 1_ |
| _Alexandra Santana_ | _desarrolladora 2_ |

## 2.1 .Problemática

La gestión manual de probadores en una tienda departamental puede dificultar el control de su disponibilidad, los tiempos de ocupación y la cantidad de prendas que ingresan los clientes. Esto puede generar demoras en la atención, problemas de organización y dificultades para mantener un registro de las utilizaciones.

## 2.2 .Solución propuesta

Rincón Sur propone una aplicación móvil que permite al personal gestionar los probadores de manera centralizada, consultar su disponibilidad, registrar las prendas ingresadas, controlar los tiempos de ocupación y mantener un historial de cada utilización.

La aplicación se integra con un backend desarrollado en Spring Boot mediante Retrofit, utilizando MySQL para la persistencia de los datos y Room como almacenamiento local. Además, incorpora recursos nativos del dispositivo y una API externa de información meteorológica para complementar las funcionalidades del sistema.



## 3. Funcionalidades

### Acceso a la aplicación
- Inicio de sesión como administrador.
- Acceso como invitado, con permisos limitados a la consulta de estados.

### Gestión de probadores (CRUD)
- Crear nuevos probadores.
- Consultar los probadores existentes y filtrar por estado.
- Modificar el nombre de un probador.
- Eliminar probadores previa confirmación.
- Visualizar el porcentaje de ocupación.
- Asignar probadores registrando la cantidad y categoría de las prendas.
- Modificar la cantidad de prendas durante una ocupación.
- Finalizar una ocupación y registrar la hora de salida.
- Confirmar la limpieza para habilitar nuevamente el probador.

### Gestión del historial de utilizaciones (CRUD)
- Crear registros de utilizaciones anteriores.
- Consultar el historial por fecha.
- Modificar registros existentes.
- Eliminar registros de utilizaciones finalizadas.
- Registrar automáticamente las horas de entrada y salida.
- Identificar los registros que han sido corregidos.
- Consultar la cantidad de utilizaciones de cada probador.

### Validaciones y reglas de negocio
- El nombre del probador es obligatorio y admite un máximo de 40 caracteres.
- La cantidad de prendas debe estar entre 1 y 12.
- La categoría de las prendas es obligatoria.
- Los horarios deben utilizar el formato HH:mm.
- La hora de salida no puede ser anterior a la hora de entrada.
- No se puede asignar un probador que no esté disponible.
- No se puede eliminar un probador ocupado.
- No se puede eliminar un registro de historial mientras su utilización siga activa.
- Al eliminar un probador, también se elimina su historial asociado.

### Integración con el backend
- Consumo de una API REST propia mediante Retrofit.
- Backend desarrollado en Java con Spring Boot.
- Persistencia de datos mediante JPA, Hibernate y MySQL.
- Sincronización automática de datos cada 15 segundos.
- Manejo de errores de comunicación con el servidor.

### Consumo de API externa
- Integración con Open-Meteo mediante Retrofit.
- Visualización de la temperatura actual.
- Visualización de la sensación térmica.
- Información sobre las condiciones meteorológicas y velocidad del viento.
- Recomendaciones para el personal de la tienda.

### Recursos nativos del dispositivo
- Captura de fotografías mediante la cámara.
- Gestión de archivos mediante FileProvider.
- Notificaciones por ocupaciones prolongadas de 30 minutos.
- Vibración como confirmación de acciones.
- Ejecución de tareas en segundo plano mediante WorkManager.
- Animaciones para mejorar la experiencia de usuario.

### Funcionamiento sin conexión
- Almacenamiento local mediante Room y SQLite.
- Visualización de los últimos datos sincronizados.
- Aviso cuando no existe conexión con el servidor.
- Opción para reintentar la conexión.
- Las operaciones que modifican datos requieren conexión con el backend.

## 4. Endpoints utilizados

### Microservicio propio (Spring Boot + MySQL)

URL base: `http://localhost:8080/` (desde el emulador Android: `http://10.0.2.2:8080/`).

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/probadores` | Lista todos los probadores |
| GET | `/api/probadores/{id}` | Obtiene un probador |
| POST | `/api/probadores` | Crea un probador `{ "name": "Probador 09" }` |
| PUT | `/api/probadores/{id}` | Cambia el nombre `{ "name": "Probador VIP" }` |
| DELETE | `/api/probadores/{id}` | Elimina el probador y su historial (409 si está ocupado) |
| PUT | `/api/probadores/{id}/ocupar` | Ocupa el probador y abre un registro en el historial `{ "itemCount": 3, "category": "Vestuario", "startedAt": 1764300000000 }` |
| PUT | `/api/probadores/{id}/liberar` | Finaliza el uso: registra la hora de salida y deja el probador en limpieza |
| PUT | `/api/probadores/{id}/limpieza-completa` | Deja el probador disponible |
| PUT | `/api/probadores/{id}/alerta` | Marca que ya se avisó la ocupación prolongada |
| GET | `/api/historial` | Lista el historial. Filtros opcionales: `roomId`, `from`, `to` (milisegundos) |
| GET | `/api/historial/{id}` | Obtiene un registro |
| POST | `/api/historial` | Agrega un uso terminado `{ "roomId": 1, "entryTime": ..., "exitTime": ..., "itemCount": 4, "category": "Calzado" }` |
| PUT | `/api/historial/{id}` | Corrige un registro (mismo cuerpo que POST) |
| DELETE | `/api/historial/{id}` | Elimina un registro (409 si el uso sigue abierto) |

Los errores se devuelven en un JSON uniforme: `{ "timestamp", "status", "message", "errors" }` con códigos 400, 404 y 409. La app muestra ese `message` al usuario.

### Códigos de respuesta HTTP

| Código | Nombre | Descripción |
|---|---|---|
| 200 | OK | Solicitud procesada correctamente. |
| 201 | Created | Registro creado exitosamente. |
| 204 | No Content | Operación exitosa sin contenido de respuesta. |
| 400 | Bad Request | Datos ingresados incorrectos o inválidos. |
| 404 | Not Found | El recurso solicitado no existe. |
| 409 | Conflict | La operación incumple una regla de negocio. |

El manejo de excepciones se centraliza mediante GlobalExceptionHandler en el backend, permitiendo entregar mensajes de error que la aplicación puede interpretar y mostrar al usuario.

Tablas MySQL (se crean solas): `probadores` e `historial_usos` (con llave foránea `room_id` → `probadores.id`).

### API externa

| Método | URL | Uso |
|---|---|---|
| GET | `https://api.open-meteo.com/v1/forecast?latitude=-33.45&longitude=-70.66&current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m&timezone=America/Santiago` | Clima actual de Santiago. No requiere clave. |

Se consume con una instancia de Retrofit separada (`data/remote/WeatherApi.kt`), por lo que no interfiere con el backend propio ni con los datos locales.


## Tecnologías y herramientas utilizadas

### Frontend — Aplicación Android

| Tecnología | Función dentro del proyecto |
|---|---|
| Kotlin | Lenguaje de programación de la aplicación móvil. |
| Jetpack Compose | Desarrollo de las interfaces de usuario. |
| Material 3 | Componentes visuales y diseño de la aplicación. |
| MVVM | Arquitectura que separa el modelo, la vista y la lógica de presentación. |
| ViewModel | Gestiona los estados y las acciones de la interfaz. |
| StateFlow | Permite observar los cambios de estado y actualizar la interfaz. |
| Coroutines | Ejecuta operaciones asíncronas sin bloquear la interfaz. |
| Retrofit | Permite consumir la API REST propia y la API externa. |
| Gson | Convierte las respuestas JSON en objetos Kotlin. |
| Room | Gestiona la persistencia local de los datos. |
| SQLite | Base de datos local utilizada por Room. |
| WorkManager | Gestiona tareas en segundo plano. |
| FileProvider | Permite compartir archivos mediante URI de forma segura. |

### Backend — Microservicio

| Tecnología | Función dentro del proyecto |
|---|---|
| Java 17 | Lenguaje y versión utilizados en el backend. |
| Spring Boot | Desarrollo y ejecución de la API REST. |
| Spring Web | Gestión de solicitudes HTTP y controladores REST. |
| Spring Data JPA | Acceso y persistencia de datos mediante repositorios. |
| Hibernate | Implementación de JPA que relaciona las entidades Java con las tablas de MySQL. |
| MySQL 8 | Base de datos principal del sistema. |
| JSON | Formato de intercambio de información entre frontend y backend. |

### Pruebas y calidad de software

| Tecnología | Función dentro del proyecto |
|---|---|
| JUnit | Desarrollo y ejecución de pruebas unitarias. |
| MockK | Simulación de dependencias en las pruebas de Kotlin. |
| kotlinx-coroutines-test | Pruebas de funciones asíncronas y corrutinas. |
| Kover | Medición de la cobertura del código Kotlin. |
| H2 | Base de datos en memoria utilizada en las pruebas del backend. |

### Herramientas de desarrollo

| Herramienta | Función dentro del proyecto |
|---|---|
| Android Studio | Desarrollo, compilación y ejecución de la aplicación. |
| Gradle | Gestión de dependencias, compilación y ejecución de pruebas. |
| MySQL Workbench | Administración y consulta de la base de datos. |
| Android Emulator | Ejecución y pruebas de la aplicación móvil. |
| ADB | Comunicación con el emulador e instalación de APK. |
| JKS | Almacén de claves utilizado para firmar la aplicación. |
| APKSigner | Verificación de la firma digital de las APK. |
| Git | Control de versiones del código fuente. |
| GitHub | Almacenamiento y colaboración sobre el repositorio. |
| Trello | Planificación y seguimiento de las actividades del proyecto. |

### API externa

| Servicio | Función dentro del proyecto |
|---|---|
| Open-Meteo | Proporciona información meteorológica para la tarjeta de clima de la aplicación. |



## 5. Pasos para ejecutar

### Requisitos
- JDK 17
- MySQL 8 en `localhost:3306`
- Android Studio con SDK 36 y un emulador o teléfono

### 5.1 Backend

1. Iniciar MySQL. La base `rincon_sur` y sus tablas se crean solas. Si el servicio de Windows está detenido, abrir PowerShell **como administrador** y ejecutar:

```powershell
net start MySQL80
```

2. Por defecto se conecta con usuario `root` y clave vacía. Si tu MySQL usa otra clave, defínela antes de ejecutar:

```powershell
$env:DB_USER = "root"; $env:DB_PASSWORD = "tu_clave"
```

3. Ejecutar el servidor:

```powershell
cd backend
.\gradlew.bat bootRun
```

El servidor queda en `http://localhost:8080`. La primera vez carga 8 probadores de demostración.

Pruebas del backend (usan H2 en memoria, no necesitan MySQL):

```powershell
cd backend
.\gradlew.bat test
```

### 5.2 App Android

1. Abrir la carpeta del proyecto en Android Studio y esperar la sincronización de Gradle.
2. Iniciar el backend (paso 5.1) y un emulador.
3. Ejecutar la configuración `app`.

Acceso de administrador: usuario `admin`, contraseña `RinconSur2026!` (credenciales de demostración incluidas en el cliente).

**Orden de inicio:** MySQL → backend → app. Las modificaciones se guardan en el servidor, así que sin backend la app solo muestra los últimos datos recibidos.

En el emulador la app usa `http://10.0.2.2:8080/`, y el APK incluido en `apk/` está compilado con esa dirección. Para un **teléfono físico**, compilar indicando la IP del computador en la misma red:

```powershell
.\gradlew.bat assembleRelease -PapiBaseUrl=http://192.168.1.50:8080/
```

### 5.3 Pruebas unitarias y cobertura de la app

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

```powershell
.\gradlew.bat :app:koverHtmlReportDebug
```

- 82 pruebas con **JUnit 4, MockK y kotlinx-coroutines-test** sobre `FittingRoomViewModel`, `FittingRoomRepository`, `WeatherRepository` y las reglas de dominio.
- Cobertura medida con Kover sobre la lógica de la app (paquetes `ui.viewmodel`, `data.repository` y `domain`): **98,7 % de líneas**. El informe queda en `app/build/reports/kover/htmlDebug/index.html`.

## 6. APK firmado y .jks

## 6. Compilación y firma del APK

La aplicación cuenta con una firma digital propia que permite identificar al desarrollador, verificar la integridad del APK y realizar actualizaciones utilizando el mismo certificado.

### Archivos de firma

| Elemento | Ubicación |
|---|---|
| Almacén de claves | `keystore/rincon-sur-release.jks` |
| Alias | `rinconsur` |
| Configuración de credenciales | `keystore.properties` |
| Configuración de firma | `app/build.gradle.kts` |
| APK Release | `app/release/app-release.apk` |
| APK Debug firmado manualmente | `app/debug/app-debug.apk` |

### Creación del JKS

El almacén de claves fue generado mediante el siguiente comando:

```powershell
keytool -genkeypair -v -keystore keystore/rincon-sur-release.jks -storetype JKS -alias rinconsur -keyalg RSA -keysize 2048 -validity 10000
```

### Generación del APK desde Android Studio

1. Seleccionar Build.
2. Seleccionar Generate Signed App Bundle or APK.
3. Seleccionar APK.
4. Seleccionar el módulo app.
5. Seleccionar Choose existing.
6. Indicar la ubicación del archivo JKS.
7. Ingresar las credenciales y el alias correspondiente.
8. Seleccionar la variante release o debug.
9. Generar el APK firmado.

### Generación del APK mediante Gradle

Desde la carpeta principal del proyecto, ejecutar:

```powershell
.\gradlew.bat assembleRelease
```

El archivo generado mediante este comando queda en:

`app/build/outputs/apk/release/app-release.apk`

### Verificación de la firma digital

Para comprobar que el APK Release está correctamente firmado, ejecutar:

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\build-tools\36.0.0\apksigner.bat" verify --verbose --print-certs ".\app\release\app-release.apk"
```

La verificación permite comprobar la validez de la firma y consultar la información del certificado digital.

### Control de versiones

| Versión | versionCode | Estado |
|---|---|---|
| 2.0 | 2 | Versión anterior firmada y verificada. |
| 2.1 | 3 | Versión actual firmada, verificada e instalada. |

El control de versiones se configura en el archivo `app/build.gradle.kts`:

```kotlin
versionCode = 3
versionName = "2.1"
```

### Actualización de la aplicación

Se comprobó la instalación de la versión 2.0 y su posterior actualización a la versión 2.1, reutilizando el mismo archivo JKS y certificado digital.

Para actualizar la aplicación mediante ADB:

```powershell
adb install -r ".\app\release\app-release.apk"
```

Para verificar la versión instalada:

```powershell
adb shell dumpsys package com.example.interfazcompose | Select-String "versionCode|versionName"
```

Para que Android permita actualizar una aplicación existente, ambas versiones deben mantener el mismo identificador de aplicación y una firma digital compatible.

### Seguridad

El archivo JKS y sus credenciales deben mantenerse protegidos y no publicarse en repositorios de acceso público.


## Arquitectura

```text
app/src/main/java/com/example/interfazcompose/
  domain/model/       FittingRoom, RoomStatus, StoreWeather
  domain/validation/  Reglas de formularios (asignación, historial, acceso)
  data/local/         Room/SQLite: copia local de probadores e historial
  data/remote/        Retrofit: FittingRoomApi (backend) y WeatherApi (Open-Meteo)
  data/repository/    FittingRoomRepository y WeatherRepository
  platform/           Notificaciones, vibración y WorkManager
  ui/screen/          Pantallas Compose (HomeScreen, HistoryScreen, diálogos)
  ui/viewmodel/       FittingRoomViewModel (MVVM con StateFlow)
app/src/test/         Pruebas unitarias (JUnit, MockK)

backend/src/main/java/cl/duoc/dsy1105/rinconsur/
  model/       Entidades JPA (Probador, Historial) y cuerpos de solicitud
  repository/  Spring Data JPA
  service/     Reglas de negocio y transacciones
  controller/  Endpoints REST
  exception/   Manejador global de errores
  config/      Datos iniciales de demostración
```

**Flujo de datos:** la pantalla llama al ViewModel → el Repository envía la operación al backend con Retrofit → el backend valida y guarda en MySQL → el Repository vuelve a leer probadores e historial y los copia en Room → la pantalla, que observa Room, se actualiza. La app además consulta el servidor cada 15 segundos, de modo que los cambios hechos desde otro dispositivo aparecen sin intervención.

## Planificación y control de versiones

- Tablero Trello: _agregar enlace_
- Repositorio GitHub: _agregar enlace_


### Resultados de pruebas automatizadas

Resultados verificados el 30 de noviembre de 2026.

| Componente | Pruebas | Fallos | Ignoradas | Éxito |
|---|---:|---:|---:|---:|
| Frontend Android | 82 | 0 | 0 | 100 % |
| Backend Spring Boot | 21 | 0 | 0 | 100 % |
| Total | 103 | 0 | 0 | 100 % |

La cobertura de líneas de la lógica del frontend,
medida mediante Kover, alcanza un 98,7 % (449 de
455 líneas), superando el 80 % requerido.

### Informes generados

- Frontend: `app/build/reports/tests/testDebugUnitTest/index.html`
- Backend: `backend/build/reports/tests/test/index.html`
- Cobertura: `app/build/reports/kover/htmlDebug/index.html`


