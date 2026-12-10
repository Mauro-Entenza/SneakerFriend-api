# SneakerFriend API

API REST de **SneakerFriend**, la plataforma que conecta a personas que solo necesitan el zapato de un pie (izquierdo o derecho) para compartir la compra de un par del mismo modelo y talla.

Proyecto final del ciclo de **Desarrollo de Aplicaciones Multiplataforma** (Centro San Valero, curso 2026-2027).
La app Android está en el repositorio [SneakerFriend-app](https://github.com/Mauro-Entenza/SneakerFriend-app).

**Stack:** Java 21 · Spring Boot 3.5 · Spring Security + JWT · Spring Data JPA · PostgreSQL 16 · Swagger (springdoc-openapi) · Docker

## Funcionalidades

- Registro e inicio de sesión con **JWT**; contraseñas cifradas con BCrypt.
- Perfil con pie, talla y ciudad, y **foto de perfil**.
- Catálogo de marcas y modelos, ampliable por los usuarios.
- **Publicaciones** de lo que necesita cada usuario y **emparejamiento** automático con quien necesita el pie contrario del mismo modelo y talla.
- **Acuerdos** con seguimiento de estados (pendiente → aceptado → comprado → entregado → finalizado), historial y permisos según el papel de cada usuario.
- **Chat** por acuerdo, con mensajes sin leer.
- **Eliminación de la cuenta** (RGPD): cancela, cierra y anonimiza.

## Requisitos

- Docker Desktop
- Para desarrollar: JDK 21 e IntelliJ IDEA (trae Maven integrado)

## Puesta en marcha

### Opción A: todo con Docker (recomendado)

```bash
docker compose --profile completo up -d --build
```

Levanta dos contenedores:

- **postgres:** PostgreSQL 16 en `localhost:5432`, con un volumen persistente y una comprobación de estado.
- **api:** se construye con el `Dockerfile` multietapa, espera a que la base de datos esté lista y queda en `http://localhost:8080`.

Para pararlo: `docker compose --profile completo down` (los datos se conservan en los volúmenes).

### Opción B: base de datos en Docker y API desde IntelliJ

1. `docker compose up -d` (solo arranca PostgreSQL).
2. Abre la carpeta en IntelliJ (*File → Open*) y espera a que descargue las dependencias.
3. Ejecuta `SneakerFriendApiApplication`.

En los dos casos, las tablas se crean solas y se carga un catálogo inicial de modelos.

## Documentación (Swagger)

http://localhost:8080/swagger-ui/index.html

1. `POST /api/auth/register` o `POST /api/auth/login` → copia el `token` de la respuesta.
2. Pulsa **Authorize** y pega el token.
3. Ya puedes probar el resto de endpoints.

## Datos de demostración

Con la API arrancada:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\datos-demo.ps1
```

Crea varios usuarios con publicaciones, coincidencias y acuerdos en distintos estados, con mensajes en el chat. No borra nada de lo que ya existe.
Usuario principal: `mauro@sneakerfriend.demo` / `demo1234`.

## Pruebas

### Tests automáticos (40)

En IntelliJ: clic derecho en `src/test/java` → **Run 'All Tests'** (o `mvn test`).
Usan una base de datos H2 en memoria, así que no necesitan Docker.

- **Unitarios** (JUnit 5 + Mockito): `AuthServiceTest`, `PublicacionServiceTest`, `AcuerdoServiceTest`, `CuentaServiceTest`, `EstadoAcuerdoTest`.
- **Integración** (MockMvc + H2): flujos completos de autenticación, publicaciones, acuerdos, chats, fotos y eliminación de la cuenta.

### Colección de Postman (59 peticiones, 94 comprobaciones)

`postman/SneakerFriend.postman_collection.json` recorre toda la API en orden: registro y login, perfil, catálogo, publicaciones y emparejamiento, acuerdos, chat, seguimiento hasta FINALIZADO, cierre de publicación y baja de cuenta. También prueba los errores (400, 401, 403 y 409).

1. Con la API arrancada, en Postman: **Import** → elige el archivo.
2. En la colección: **⋯ → Run collection**, desmarca la carpeta *9. Fotos de perfil (manual)* y pulsa **Run**.

Los tokens e ids pasan de una petición a otra con variables de la colección. Cada ejecución crea usuarios nuevos, así que se puede repetir sin limpiar la base de datos.

## Variables de entorno

| Variable | Para qué sirve | Valor por defecto |
|---|---|---|
| `DB_URL` | Conexión JDBC a PostgreSQL | `jdbc:postgresql://localhost:5432/sneakerfriend` |
| `DB_USER` / `DB_PASSWORD` | Usuario y contraseña de la base de datos | `sneaker` / `sneaker` |
| `JWT_SECRET` | Clave para firmar los tokens | Clave de desarrollo (**cambiar en producción**) |
| `FOTOS_DIR` | Carpeta de las fotos de perfil | `./datos/fotos` |
| `PORT` | Puerto HTTP | `8080` |

## Estructura

```
src/main/java/com/sneakerfriend/api/
├── config/       # Seguridad, Swagger y datos iniciales
├── controller/   # Endpoints REST
├── dto/          # Peticiones y respuestas (records)
├── entity/       # Entidades JPA
├── exception/    # Errores propios y manejador global (respuestas JSON)
├── repository/   # Spring Data JPA
├── security/     # Filtro y servicio JWT
└── service/      # Reglas de negocio
```

Cada petición pasa por el filtro JWT → **controlador** → **servicio** → **repositorio** → base de datos. Los controladores nunca devuelven entidades, sino DTO.

## Endpoints

Todos, salvo los de autenticación, necesitan la cabecera `Authorization: Bearer <token>`.

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/auth/register` | Registro; devuelve el token |
| POST | `/api/auth/login` | Inicio de sesión; devuelve el token |
| GET / PUT | `/api/usuarios/me` | Ver y editar mi perfil |
| POST | `/api/usuarios/me/baja` | Eliminar mi cuenta (body `{"password": "..."}`) |
| POST / DELETE | `/api/usuarios/me/foto` | Subir (multipart, campo `foto`) o quitar mi foto |
| GET | `/api/usuarios/{id}` | Perfil público de otro usuario |
| GET | `/api/usuarios/{id}/foto` | Foto de perfil de un usuario |
| GET / POST | `/api/modelos` | Listar (`?marca=`) o añadir modelos |
| GET | `/api/modelos/marcas` | Listar marcas |
| GET / POST | `/api/publicaciones` | Buscar (`?marca=&modeloId=&talla=&pie=`) o crear |
| GET | `/api/publicaciones/mias` | Mis publicaciones |
| GET / PUT / DELETE | `/api/publicaciones/{id}` | Ver, editar o cerrar una publicación |
| GET | `/api/publicaciones/{id}/coincidencias` | Publicaciones compatibles con la mía |
| GET / POST | `/api/acuerdos` | Mis acuerdos o proponer uno |
| GET | `/api/acuerdos/{id}` | Detalle de un acuerdo |
| PATCH | `/api/acuerdos/{id}/estado` | Cambiar el estado |
| GET | `/api/acuerdos/{id}/historial` | Historial de estados |
| GET / POST | `/api/acuerdos/{id}/mensajes` | Leer o enviar mensajes |
| GET | `/api/chats` | Mis conversaciones con último mensaje y no leídos |

## Eliminar la cuenta (RGPD)

`POST /api/usuarios/me/baja` pide la contraseña y:

1. Cancela los acuerdos en curso (no se permite si alguno tiene el par ya comprado o entregado).
2. Cierra todas sus publicaciones y cancela las propuestas pendientes sobre ellas.
3. Borra la foto y anonimiza los datos: nombre («Usuario eliminado»), email, contraseña, pie, talla y ciudad.

La fila del usuario se conserva para que los acuerdos y chats de las otras personas sigan siendo coherentes. Sus tokens dejan de valer y el email original queda libre para registrarse de nuevo.

## Documentación del proyecto

- `docs/memoria/`: memoria del proyecto (Word y PDF), diagramas y capturas.
- `docs/01-analisis-y-diseno.md`: análisis y diseño inicial.

## Autor

Mauro Entenza García
