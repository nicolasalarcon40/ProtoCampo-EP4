# ProtoCampo: protocolos de prueba eléctrica en terreno

App Android (Kotlin, Jetpack Compose y Material 3) con arquitectura **MVVM**. Guarda los datos localmente con **Room/SQLite** y los sincroniza con un **microservicio propio en Spring Boot**. Además consume una **API externa** (Open-Meteo) con **Retrofit**, incluye **pruebas unitarias** y genera un **APK firmado**.

**Asignatura:** DSY1105 Desarrollo de Aplicaciones Móviles, Duoc UC
**Caso:** Induztek Ingeniería SpA. Digitalización del protocolo de pruebas eléctricas en terreno.

## 1. Nombre del proyecto
**ProtoCampo** (app móvil) + **protocampo-api** (microservicio Spring Boot).

## 2. Integrantes
| Integrante | Rol |
|---|---|
| Nicolás Alarcón Ferrus | Desarrollo app móvil, microservicio, pruebas y firma |

**Equipo N°:** 16A

## 3. Funcionalidades
| Funcionalidad | Detalle |
|---|---|
| Login | Validación de correo y contraseña, "Recordar mi correo" y sesión persistente (DataStore) |
| Equipos (CRUD) | Crear, listar, buscar, editar y eliminar. Código único (ej. TR-001) y foto de la placa |
| Protocolos (CRUD) | Registrar prueba con valor medido, tensión, temperatura, resultado, observaciones, GPS y foto |
| Historial | Ficha del equipo con sus pruebas y la variación % respecto de la medición anterior |
| **Sincronización con el microservicio** | Cada alta, edición o eliminación se guarda primero en Room y luego se envía al microservicio (POST / PUT / DELETE). Sin conexión queda "pendiente" |
| **Pantalla Servidor** | Ajustes → *Servidor y sincronización*: lista lo que hay en el microservicio (GET) y envía los pendientes |
| **Clima (API externa)** | En el formulario de protocolo, consulta la temperatura, humedad y viento actuales en la ubicación GPS y permite usar esa temperatura en la prueba |
| Recursos nativos | Cámara (CameraX) y GPS (FusedLocationProvider) |
| Entrega inmediata | Compartir el protocolo al cliente y ver la ubicación en el mapa |

## 4. Endpoints utilizados

### Microservicio propio (Spring Boot): `http://10.0.2.2:8080/` desde el emulador
| Método | Endpoint | Uso en la app |
|---|---|---|
| GET | `/api/estado` | Comprobar que el servidor está corriendo |
| GET | `/api/equipos` | Pantalla Servidor (listar equipos del servidor) |
| POST | `/api/equipos` | Crear equipo |
| PUT | `/api/equipos/{id}` | Editar equipo |
| DELETE | `/api/equipos/{id}` | Eliminar equipo (y sus protocolos) |
| GET | `/api/protocolos` (`?equipoId=`) | Pantalla Servidor (listar protocolos) |
| POST | `/api/protocolos` | Crear protocolo |
| PUT | `/api/protocolos/{id}` | Editar protocolo |
| DELETE | `/api/protocolos/{id}` | Eliminar protocolo |

Código del microservicio: repositorio **protocampo-api**.

### API externa: Open-Meteo (gratuita, sin API key)
| Método | Endpoint | Uso en la app |
|---|---|---|
| GET | `https://api.open-meteo.com/v1/forecast?latitude={lat}&longitude={lon}&current=temperature_2m,relative_humidity_2m,wind_speed_10m&timezone=auto` | Tarjeta "Clima en la instalación" del formulario de protocolo |

## 5. Pasos para ejecutar
1. **Levantar el microservicio** (repositorio `protocampo-api`): abrirlo en IntelliJ IDEA y ejecutar `ProtocampoApiApplication`. Comprobar en el navegador que `http://localhost:8080/api/estado` responde `"estado": "OK"`.
2. **Abrir la app**: Android Studio → *Open* → carpeta `ProtoCampo`, y esperar el Gradle Sync. Si ofrece actualizar el Android Gradle Plugin, **no aceptar**.
3. Ejecutar en el **emulador** (Android 8.0+). Usuario de prueba: **tecnico@induztek.cl / tecnico123**.
4. Crear o editar un equipo o protocolo. En la ficha aparece "Sincronizado con el servidor (id remoto N)".
5. **Pruebas unitarias**: clic derecho en `app/src/test/java/com/example/protocampo` → *Run 'Tests in protocampo'* (o *Run with Coverage*).
6. **Celular físico:** cambiar `BASE_URL_API` en `repository/remote/RetrofitClient.kt` por la IP del computador (ej. `http://192.168.1.10:8080/`), con ambos en la misma red wifi.

## 6. APK firmado y llave (.jks)
- Llave: `firma/protocampo.jks`
- APK firmado: `firma/app-release.apk`
- Configuración de firma: `app/build.gradle.kts` (`signingConfigs`) + `keystore.properties`

![APK firmado](docs/apk_firmado.png)
![Archivo .jks](docs/jks.png)

> Nota: el `.jks` y `keystore.properties` se suben al repositorio solo porque la evaluación lo exige. En un proyecto real nunca se publican.

## Estructura (MVVM)
```
app/src/main/java/com/example/protocampo/
├── MainActivity.kt
├── repository/                         MODEL
│   ├── models/    Tecnico, Equipo, Protocolo (con remoteId)
│   ├── data/      AppDatabase (v2), DAOs, PreferenciasDataStore
│   ├── remote/    ProtoCampoApi, ClimaApi, RetrofitClient, Dtos, Mapeadores
│   ├── SincronizacionRepository.kt     Persistencia remota (Room ↔ microservicio)
│   └── ClimaRepository.kt              API externa de clima
├── viewmodels/                         VIEWMODEL
│   ├── Login, Equipo, Protocolo, Ajustes, Clima, Servidor
│   └── Validaciones.kt
├── navegations/AppNavigation.kt
└── view/                               VIEW
    ├── utils/   Componentes, CameraCapture, UbicacionGps, TarjetaClima, EstadoSincronizacion...
    └── ui/      Login, Home, Equipos, Protocolos, Ajustes, Servidor
app/src/test/java/com/example/protocampo/
    ValidacionesTest, MapeadoresTest, SincronizacionRepositoryTest,
    ClimaRepositoryTest, ClimaViewModelTest
```

## Pruebas unitarias
| Archivo | Qué prueba | Qué se mockea |
|---|---|---|
| `ValidacionesTest` | Reglas de validación y variación % del historial | Nada (lógica pura) |
| `MapeadoresTest` | Conversión Room → DTO (ids locales vs remotos) | Nada |
| `SincronizacionRepositoryTest` | POST/PUT/DELETE al microservicio, sin conexión, error 409, pendientes | `ProtoCampoApi` y los DAO (MockK) |
| `ClimaRepositoryTest` | Consumo de la API externa, errores y sin internet | `ClimaApi` (MockK) |
| `ClimaViewModelTest` | Estados del ViewModel (cargando, éxito, error, ubicación por defecto) | `ClimaApi` (MockK) + `Dispatchers.Main` (coroutines-test) |

Herramientas: **JUnit 4**, **MockK** y **kotlinx-coroutines-test**.
