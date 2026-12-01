# Plan de trabajo · Parcial 4 DSY1105

## Objetivo

Entregar la app de probadores integrada de punta a punta: microservicio Spring Boot con base de datos MySQL, CRUD completo de probadores e historial desde la interfaz, API externa con Retrofit, pruebas unitarias con cobertura sobre 80 % y APK firmado con `.jks`.

## Tareas (Check list) 

| Estado | Tarea | Indicador | Criterio de cierre |
|---|---|---|---|
| Hecho | Backend con JPA + MySQL: tablas `probadores` e `historial_usos` | IE 3.1.2 | El servidor crea las tablas y carga 8 probadores de demostración |
| Hecho | Endpoints CRUD de probadores y de historial | IE 3.1.2 | GET, POST, PUT y DELETE responden con códigos 200/201/204/400/404/409 |
| Hecho | Registro individual de cada utilización | IE 3.1.2 | Ocupar abre un registro; finalizar lo cierra con hora de salida |
| Hecho | App conectada al backend con Retrofit | IE 3.1.3 | Cada acción se envía al servidor y la pantalla se actualiza |
| Hecho | CRUD de probadores en la interfaz | IE 3.1.1 / 3.1.3 | Agregar, renombrar y eliminar desde la pestaña Probadores |
| Hecho | CRUD del historial en la interfaz | IE 3.1.1 / 3.1.3 | Consultar por día, agregar, corregir y eliminar registros |
| Hecho | API externa Open-Meteo | IE 3.1.4 | Tarjeta de clima en Inicio, con estado de carga, error y reintento |
| Hecho | Pruebas automatizadas y cobertura de código| IE 3.2.1 | 103 pruebas aprobadas: 82 del frontend y 21 del backend, sin fallos ni pruebas ignoradas. Cobertura de líneas del frontend del 98,7 % mediante Kover. |
| Hecho | Compilación, firma y actualización del APK con `.jks` | IE 3.3.1 |  APK versión 2.1 firmado y verificado mediante apksigner. Actualización exitosa desde la versión 2.0 utilizando el mismo certificado.|

## Reglas del flujo

1. Una asignación solo se registra si el probador está disponible, la cantidad está entre 1 y 12 y hay categoría. El servidor vuelve a validar.
2. El sistema no pide nombres ni datos personales de clientes.
3. Un uso que alcanza 30 minutos genera una alerta para el personal.
4. Al finalizar un uso, el probador pasa a limpieza y el registro del historial recibe su hora de salida.
5. Un registro abierto se puede corregir (prendas, categoría, hora de entrada), pero su salida solo se registra finalizando el uso del probador; por eso tampoco se puede eliminar mientras siga abierto.
6. Un probador ocupado no se puede eliminar. Al eliminar un probador se elimina también su historial.
7. El backend es la fuente de verdad. Room guarda una copia para mostrar datos cuando no hay conexión.


## Distribución del trabajo

### Carla Acuña

- Diseño e implementación de la arquitectura MVVM.
- Desarrollo del módulo de gestión de probadores.
- Implementación del CRUD de probadores en frontend y backend.
- Configuración e integración del backend con Spring Boot.
- Configuración y conexión con MySQL.
- Integración de la API REST propia mediante Retrofit.
- Implementación de persistencia local mediante Room y SQLite.
- Sincronización de datos entre el frontend y el backend.
- Implementación de cámara y FileProvider.
- Implementación de animaciones.
- Manejo de excepciones y errores de conexión.
- Desarrollo y revisión de pruebas unitarias.
- Validación de la cobertura de código mediante Kover.
- Compilación y firma digital del APK mediante JKS.
- Control de versiones y actualización del APK.
- Documentación técnica del proyecto.

### Alexandra Santana

- Desarrollo del módulo de historial de utilizaciones.
- Implementación del CRUD del historial en frontend y backend.
- Diseño e implementación de formularios.
- Validaciones de datos ingresados por el usuario.
- Integración de la API externa Open-Meteo mediante Retrofit.
- Implementación de notificaciones y vibración.
- Gestión de tareas en segundo plano mediante WorkManager.
- Desarrollo de pruebas unitarias asociadas al historial y sus validaciones.
- Diseño de interfaces y componentes visuales.

### Responsabilidades compartidas

- Análisis de requerimientos del proyecto.
- Definición de reglas de negocio.
- Pruebas funcionales y validación del sistema.
- Planificación y seguimiento de actividades mediante Trello.
- Control de versiones mediante GitHub.
- Revisión de entregables.
- Preparación de la presentación y defensa del proyecto.

Ambas integrantes participan en la revisión del sistema completo y mantienen conocimiento de su arquitectura, funcionalidades e implementación.
