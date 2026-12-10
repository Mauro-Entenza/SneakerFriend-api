# SneakerFriend · Fase 1: Análisis y diseño

Documento de análisis y planificación del proyecto. Sirve de referencia para todas las fases siguientes.

## Decisiones tomadas

| Tema | Decisión |
|---|---|
| App móvil | Android nativa en **Kotlin**, interfaces en **XML**, arquitectura **MVVM** |
| Backend | **Java 21 + Spring Boot**, API REST, Spring Security + JWT, Spring Data JPA |
| Base de datos | **PostgreSQL** (levantada con Docker Compose en desarrollo) |
| Comunicación entre usuarios | **Chat sencillo** dentro de cada acuerdo. Los mensajes se guardan en la API y la app los recarga (sin tiempo real) |
| Pagos | **Fuera del alcance.** La app ayuda a ponerse de acuerdo, pero no cobra ni reparte dinero |
| Repositorios | `SneakerFriend-api` (backend) y `SneakerFriend-app` (Android) |

---

## 1. Actores

- **Usuario no registrado:** solo puede registrarse o iniciar sesión.
- **Usuario registrado:** gestiona su perfil y sus publicaciones, busca coincidencias, propone acuerdos y chatea.

## 2. Requisitos funcionales

Prioridad: **M** = imprescindible (MVP), **S** = importante, **C** = si da tiempo.

### Usuarios
| ID | Requisito | Prioridad |
|---|---|---|
| RF-01 | Registro con nombre, email, contraseña y aceptación de la política de privacidad | M |
| RF-02 | Inicio de sesión con email y contraseña; la API devuelve un token JWT | M |
| RF-03 | Configurar el perfil: pie que necesita (izquierdo/derecho), talla habitual y ciudad | M |
| RF-04 | Consultar y editar el propio perfil | M |
| RF-05 | Ver el perfil público de otro usuario (nombre, ciudad, nº de acuerdos finalizados) | S |

### Calzado y publicaciones
| ID | Requisito | Prioridad |
|---|---|---|
| RF-06 | Consultar el catálogo de modelos (marca + modelo) | M |
| RF-07 | Añadir un modelo al catálogo si no existe | S |
| RF-08 | Crear una publicación: modelo, talla, pie y descripción opcional | M |
| RF-09 | Listar, editar y cerrar mis publicaciones | M |
| RF-10 | Buscar publicaciones de otros usuarios con filtros (marca, modelo, talla, pie) | M |

### Emparejamiento
| ID | Requisito | Prioridad |
|---|---|---|
| RF-11 | Para una publicación propia, obtener automáticamente las publicaciones compatibles | M |
| RF-12 | Ver el detalle de una coincidencia y el perfil de su autor | M |

### Acuerdos y chat
| ID | Requisito | Prioridad |
|---|---|---|
| RF-13 | Proponer un acuerdo a partir de una coincidencia | M |
| RF-14 | Aceptar o rechazar un acuerdo recibido | M |
| RF-15 | Actualizar el estado del acuerdo hasta finalizarlo o cancelarlo | M |
| RF-16 | Consultar el historial de estados de un acuerdo | S |
| RF-17 | Enviar y leer mensajes dentro de un acuerdo | M |
| RF-18 | Ver qué acuerdos tienen mensajes sin leer | C |

## 3. Requisitos no funcionales

- **Seguridad:** contraseñas cifradas con BCrypt; todos los endpoints menos registro y login exigen un JWT válido; cada usuario solo puede modificar sus propios datos.
- **Validación:** datos de entrada validados en la API (Bean Validation), con errores en un formato JSON común.
- **Privacidad (RGPD):** se guarda qué pie necesita el usuario, pero **nunca el motivo**. Así la app no recoge datos de salud. El email solo lo ven los usuarios con un acuerdo aceptado entre ellos.
- **Documentación:** API documentada con Swagger / OpenAPI.
- **Calidad:** pruebas unitarias de los servicios con JUnit + Mockito; colección de Postman para probar los endpoints.
- **Compatibilidad:** Android 8.0 (API 26) o superior.
- **Despliegue:** PostgreSQL y la API se pueden levantar con Docker Compose.

## 4. Reglas de negocio

### Emparejamiento
Dos publicaciones son compatibles si cumplen **todas** estas condiciones:
1. Son del **mismo modelo** (misma marca y modelo).
2. Tienen la **misma talla**.
3. Piden **pies contrarios** (una izquierdo, otra derecho).
4. Son de **usuarios distintos**.
5. Las dos están en estado **ACTIVA**.

Las coincidencias **no se guardan**: se calculan con una consulta cada vez que se piden, así siempre están al día. Cuando un usuario propone un acuerdo, ese emparejamiento se guarda como **Acuerdo**.

### Estados de una publicación
`ACTIVA` → `EMPAREJADA` (tiene un acuerdo aceptado) → `CERRADA` (acuerdo finalizado o cerrada por el usuario).
Si el acuerdo se cancela, vuelve a `ACTIVA`.

### Estados de un acuerdo

```mermaid
stateDiagram-v2
    [*] --> PENDIENTE: A propone
    PENDIENTE --> ACEPTADO: B acepta
    PENDIENTE --> RECHAZADO: B rechaza
    PENDIENTE --> CANCELADO: A cancela
    ACEPTADO --> COMPRADO: se compra el par
    ACEPTADO --> CANCELADO: cualquiera cancela
    COMPRADO --> ENTREGADO: el otro recibe su zapato
    ENTREGADO --> FINALIZADO: ambos confirman
    RECHAZADO --> [*]
    CANCELADO --> [*]
    FINALIZADO --> [*]
```

- Solo el usuario que **recibe** la propuesta puede aceptarla o rechazarla.
- Una publicación solo puede tener **un acuerdo ACEPTADO** a la vez.
- Cada cambio de estado se guarda en el historial (quién y cuándo).
- El chat está disponible desde `PENDIENTE` y queda en solo lectura cuando el acuerdo termina.

## 5. Modelo de datos

```mermaid
erDiagram
    USUARIO ||--o{ PUBLICACION : crea
    MODELO_CALZADO ||--o{ PUBLICACION : "es de"
    PUBLICACION ||--o{ ACUERDO : "pie izquierdo"
    PUBLICACION ||--o{ ACUERDO : "pie derecho"
    USUARIO ||--o{ ACUERDO : propone
    ACUERDO ||--o{ MENSAJE : contiene
    USUARIO ||--o{ MENSAJE : envia
    ACUERDO ||--o{ HISTORIAL_ESTADO : registra
    USUARIO ||--o{ HISTORIAL_ESTADO : cambia

    USUARIO {
        bigint id PK
        varchar nombre
        varchar email UK
        varchar password_hash
        varchar pie "IZQUIERDO | DERECHO"
        decimal talla_habitual
        varchar ciudad
        timestamp fecha_registro
        boolean acepta_privacidad
    }
    MODELO_CALZADO {
        bigint id PK
        varchar marca
        varchar modelo
    }
    PUBLICACION {
        bigint id PK
        bigint usuario_id FK
        bigint modelo_id FK
        decimal talla
        varchar pie
        varchar descripcion
        varchar estado "ACTIVA | EMPAREJADA | CERRADA"
        timestamp fecha_creacion
    }
    ACUERDO {
        bigint id PK
        bigint publicacion_izquierda_id FK
        bigint publicacion_derecha_id FK
        bigint propuesto_por_id FK
        varchar estado
        timestamp fecha_creacion
        timestamp fecha_actualizacion
    }
    MENSAJE {
        bigint id PK
        bigint acuerdo_id FK
        bigint emisor_id FK
        text texto
        timestamp fecha_envio
        boolean leido
    }
    HISTORIAL_ESTADO {
        bigint id PK
        bigint acuerdo_id FK
        bigint usuario_id FK
        varchar estado
        timestamp fecha
    }
```

Notas:
- `MODELO_CALZADO` tiene una restricción única sobre (`marca`, `modelo`) para que el emparejamiento sea exacto.
- La talla se guarda en numeración europea con decimales (por ejemplo, 42.5).
- `ACUERDO` guarda las dos publicaciones por pie. Así se sabe al momento quién se queda cada zapato.

## 6. Diseño de la API REST

Base: `/api`. Todos los endpoints marcados con 🔒 requieren la cabecera `Authorization: Bearer <token>`.

### Autenticación
| Método | Ruta | Descripción |
|---|---|---|
| POST | `/auth/register` | Registro. Devuelve el token |
| POST | `/auth/login` | Login. Devuelve el token |

### Usuarios 🔒
| Método | Ruta | Descripción |
|---|---|---|
| GET | `/usuarios/me` | Mi perfil |
| PUT | `/usuarios/me` | Editar mi perfil (pie, talla, ciudad, nombre) |
| GET | `/usuarios/{id}` | Perfil público de otro usuario |

### Modelos de calzado 🔒
| Método | Ruta | Descripción |
|---|---|---|
| GET | `/modelos?marca=` | Listar o buscar modelos |
| POST | `/modelos` | Añadir un modelo |

### Publicaciones 🔒
| Método | Ruta | Descripción |
|---|---|---|
| POST | `/publicaciones` | Crear publicación |
| GET | `/publicaciones?marca=&modeloId=&talla=&pie=` | Buscar publicaciones activas de otros usuarios |
| GET | `/publicaciones/mias` | Mis publicaciones |
| GET | `/publicaciones/{id}` | Detalle |
| PUT | `/publicaciones/{id}` | Editar (solo el autor, y solo si está ACTIVA) |
| DELETE | `/publicaciones/{id}` | Cerrar (pasa a CERRADA, no se borra) |
| GET | `/publicaciones/{id}/coincidencias` | Publicaciones compatibles con la mía |

### Acuerdos 🔒
| Método | Ruta | Descripción |
|---|---|---|
| POST | `/acuerdos` | Proponer acuerdo `{ publicacionPropiaId, publicacionAjenaId }` |
| GET | `/acuerdos` | Mis acuerdos (propuestos y recibidos) |
| GET | `/acuerdos/{id}` | Detalle |
| PATCH | `/acuerdos/{id}/estado` | Cambiar estado `{ estado }`, validando las transiciones |
| GET | `/acuerdos/{id}/historial` | Historial de estados |

### Mensajes 🔒
| Método | Ruta | Descripción |
|---|---|---|
| GET | `/acuerdos/{id}/mensajes` | Mensajes del acuerdo (los marca como leídos) |
| POST | `/acuerdos/{id}/mensajes` | Enviar mensaje `{ texto }` |

### Formato de error común
```json
{
  "timestamp": "2026-11-25T17:30:00",
  "status": 400,
  "error": "Bad Request",
  "message": "La talla debe estar entre 15 y 50",
  "path": "/api/publicaciones"
}
```

## 7. Pantallas de la app Android

| # | Pantalla | Qué hace |
|---|---|---|
| 1 | Login | Email y contraseña; enlace a registro |
| 2 | Registro | Datos básicos y aceptación de privacidad |
| 3 | Configurar perfil | Pie, talla habitual y ciudad (tras registrarse y desde el perfil) |
| 4 | Inicio / Mis publicaciones | Lista de mis publicaciones con su estado; botón para crear |
| 5 | Crear / editar publicación | Selector de marca y modelo, talla, pie y descripción |
| 6 | Buscar | Filtros y lista de publicaciones de otros usuarios |
| 7 | Detalle de publicación | Datos de la publicación; si es mía, su lista de coincidencias |
| 8 | Perfil de otro usuario | Datos públicos y botón "Proponer acuerdo" |
| 9 | Mis acuerdos | Lista de acuerdos con estado |
| 10 | Detalle de acuerdo | Estado, botones de acción e historial |
| 11 | Chat | Mensajes del acuerdo y caja para escribir |
| 12 | Mi perfil | Ver y editar perfil; cerrar sesión |

Navegación principal con una **barra inferior**: Inicio · Buscar · Acuerdos · Perfil.

## 8. Estructura de los proyectos

### Backend: `SneakerFriend-api`
```
src/main/java/com/sneakerfriend/api/
├── config/        # Swagger, CORS
├── security/      # JWT, filtros y configuración de Spring Security
├── controller/    # Controladores REST
├── service/       # Lógica de negocio (emparejamiento, estados…)
├── repository/    # Interfaces de Spring Data JPA
├── entity/        # Entidades JPA y enums
├── dto/           # Objetos de petición y respuesta
└── exception/     # Excepciones y manejador global de errores
```

### App: `SneakerFriend-app`
```
app/src/main/java/com/sneakerfriend/app/
├── data/
│   ├── api/         # Interfaces de Retrofit e interceptor del token
│   ├── model/       # Clases de datos (DTOs)
│   └── repository/  # Acceso a la API
├── ui/
│   ├── auth/        # Login y registro
│   ├── publicaciones/
│   ├── busqueda/
│   ├── acuerdos/
│   ├── chat/
│   └── perfil/
└── util/            # Gestión de sesión y utilidades
```
Patrón **MVVM**: Activity/Fragment → ViewModel (LiveData + coroutines) → Repository → Retrofit.

## 9. Planificación (≈100 h)

| Fase | Contenido | Horas |
|---|---|---|
| 1. Análisis y planificación | Este documento | 10 |
| 2. Backend base | Proyecto Spring Boot, Docker + PostgreSQL, entidades, registro, login y JWT | 20 |
| 3. Lógica principal | Publicaciones, catálogo de modelos y emparejamiento | 20 |
| 4. App Android | Pantallas, navegación e integración con la API | 25 |
| 5. Acuerdos y chat | Estados, historial y mensajes (API y app) | 12 |
| 6. Pruebas y documentación | JUnit/Mockito, Postman, Swagger y memoria final | 13 |
| **Total** | | **100** |

## 10. Fuera del alcance

- Pagos dentro de la app y gestión de envíos.
- Notificaciones push y chat en tiempo real.
- Versión para iOS o web.
- Valoraciones entre usuarios (posible mejora futura).
