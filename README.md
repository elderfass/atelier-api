# ATELIER — Fases 1 a 6 (API + pantallas web)

API REST con Spring Boot 3.5, MongoDB y JWT. CLSCODE S.A.S.

**Cubre:** RF-01 / CU-01 (registro e inicio de sesión), las facturas (RF-03 a RF-09, RF-11 RF-10 resúmenes y la búsqueda de RF-12), más lo que faltaba en los requisitos: gestión de usuarios y roles (dueño / mecánico) y perfil del taller.

## Requisitos
- Java 17 o superior y Maven (o un IDE con soporte Maven).
- MongoDB local o un clúster de Atlas.

## Variables de entorno
| Variable | Para qué | Por defecto |
|---|---|---|
| `MONGODB_URI` | Conexión a Mongo (en Atlas: `mongodb+srv://...`) | `mongodb://localhost:27017/atelier` |
| `JWT_SECRET` | Clave de firma de los tokens (mín. 32 caracteres) | **obligatoria** |
| `JWT_EXPIRATION_MINUTES` | Vigencia del token | `480` |
| `CORS_ORIGINS` | Orígenes del frontend, separados por coma | `localhost:3000` y `localhost:5173` |

## Ejecutar
```
mvn spring-boot:run -Dspring-boot.run.profiles=dev
mvn test
```
El perfil `dev` trae una clave JWT de desarrollo. En cualquier otro entorno define `JWT_SECRET`.

Documentación interactiva: http://localhost:8080/swagger-ui.html · Pruebas manuales: `requests.http`.

## Pantallas web (Fase 6)
Al arrancar la aplicación, **http://localhost:8080/** abre las pantallas del diseño de Figma. Es HTML, CSS y JavaScript sin dependencias, servido por el mismo Spring Boot (`src/main/resources/static`), así que no hay nada que instalar ni compilar aparte.

| Ruta | Pantalla | Quién |
|---|---|---|
| `#/login` | Inicio de sesión (escritorio y móvil) y creación de la cuenta del taller | público |
| `#/panel` | Panel del taller | dueño (completo) y mecánico (sin cifras de dinero) |
| `#/nueva` | Nueva factura por vehículo (también edita borradores: `#/nueva/{id}`) | todos |
| `#/resumenes` | Resúmenes contables semanal y mensual | dueño |
| `#/facturas` | Historial completo con filtros y paginación («Ver todas») | todos |
| `#/configuracion` | Taller, equipo y mi cuenta | dueño (el mecánico solo ve «Mi cuenta») |

**Diferencias deliberadas respecto al diseño**
- El texto «Facturación electrónica» pasó a «Comprobantes de servicio»: el sistema no emite factura electrónica DIAN.
- Se quitó la fila de **IVA (19 %)**: la API no calcula IVA y aplicarlo es una decisión tributaria. Los totales salen sin IVA y la pantalla lo dice.
- «FE-0147» pasó a «CS-0147», y un borrador muestra «Borrador» sin número: el número se asigna al emitir para no dejar huecos.
- **Pagada / Pendiente y «Por cobrar»** no existían en la API: se agregó un estado de pago simple (sin abonos).
- Se agregaron campos que el diseño no traía pero la API exige: **tipo de vehículo**, la **autorización de datos del cliente** (Ley 1581) y el **costo opcional del repuesto**.
- «Marca y modelo» es un solo campo: la primera palabra es la marca y el resto el modelo.
- «Exportar PDF» en Resúmenes abre el diálogo de impresión del navegador (guardar como PDF); no es un PDF generado por el servidor.
- Vehículos, Facturas, Configuración y el aviso de «¿Olvidaste tu contraseña?» no están en Figma; se hicieron en el mismo estilo.
- Tipografías y colores se aproximaron a partir de las capturas (Michroma para títulos, IBM Plex Sans para texto). Si Figma usa otras, se cambian en `css/app.css`.
- «Solicitar acceso para mi taller» abre un registro abierto: cualquiera puede crear un taller. Para vender suscripciones habrá que agregar aprobación o licencias.
- El inicio de sesión ahora acepta **correos** (la API admite `@` y hasta 100 caracteres en el usuario).

## Endpoints
| Método y ruta | Quién | Descripción |
|---|---|---|
| `POST /api/auth/register` | público | Crea el taller y la cuenta del dueño |
| `POST /api/auth/login` | público | Inicia sesión y devuelve el token |
| `GET /api/auth/me` | autenticado | Datos del usuario actual |
| `PUT /api/auth/cambiar-contrasena` | autenticado | Cambia la contraseña propia |
| `GET /api/taller` | autenticado | Perfil del taller |
| `PUT /api/taller` | dueño | Actualiza el perfil del taller |
| `POST /api/usuarios` | dueño | Crea un mecánico |
| `GET /api/usuarios` | dueño | Lista el equipo del taller |
| `PATCH /api/usuarios/{id}/activo` | dueño | Activa o desactiva una cuenta |
| `PUT /api/usuarios/{id}/contrasena` | dueño | Restablece la contraseña de un mecánico |
| `POST /api/facturas` | autenticado | Abre una factura (borrador) para un vehículo |
| `GET /api/facturas` | autenticado | Historial paginado; filtros `estado`, `placa` (prefijo), `desde`/`hasta` (fecha de creación), `pagina` (desde 0) y `tamano` (def. 20, máx. 100) |
| `GET /api/facturas/{id}` | autenticado | Detalle con ítems y total |
| `GET /api/facturas/numero/{numero}` | autenticado | Busca por número consecutivo |
| `PUT /api/facturas/{id}/cliente` | autenticado | Datos opcionales del cliente (exige autorización de datos) |
| `POST /api/facturas/{id}/items/servicios` | autenticado | Agrega un servicio (descripción, precio y cantidad opcional) |
| `POST /api/facturas/{id}/items/repuestos` | autenticado | Agrega un repuesto (con costo para el taller) |
| `POST /api/facturas/{id}/items/adicionales` | autenticado | Agrega un concepto adicional |
| `DELETE /api/facturas/{id}/items/{itemId}` | autenticado | Quita un ítem (solo factura abierta) |
| `POST /api/facturas/{id}/generar` | autenticado | Asigna el número y cierra la factura |
| `POST /api/facturas/{id}/anular` | dueño | Anula una factura generada, con motivo |
| `DELETE /api/facturas/{id}` | quien la abrió o dueño | Descarta un borrador |
| `PUT /api/facturas/{id}/pago` | autenticado | Marca la factura como pagada o pendiente (volver a pendiente: solo dueño) |
| `GET /api/facturas/{id}/pdf` | autenticado | Comprobante en PDF (solo facturas generadas o anuladas) |
| `GET /api/resumenes` | dueño | Resumen semanal o mensual (`periodo` + `fecha`) o de un rango (`desde` + `hasta`) |

## Decisiones de diseño
- **Aislamiento por taller:** el `tallerId` sale del token validado, nunca del cuerpo de la petición.
- **Cuentas desactivadas:** el filtro consulta la base en cada petición, así que un mecánico desactivado pierde el acceso al instante.
- **Bloqueo:** 5 contraseñas incorrectas bloquean la cuenta 15 minutos (HTTP 423). El dueño puede desbloquear a un mecánico restableciendo su contraseña.
- **Errores:** todas las respuestas de error usan el mismo formato (`timestamp`, `status`, `error`, `message`, `path`, `details`).


- **Facturas = comprobante interno.** No es factura electrónica DIAN ni tiene validez tributaria; sin IVA, descuentos ni formas de pago por ahora.
- **Ciclo de vida:** ABIERTA (editable, sin número) → GENERADA (con número, inmutable) → ANULADA (con motivo, solo el dueño). Un borrador se descarta; una factura generada solo se anula. Así no quedan huecos por borradores.
- **Total en el servidor:** se recalcula en cada cambio con aritmética exacta; el cliente nunca lo envía.
- **Vehículo y servicios dentro de la factura:** no hay registro aparte de vehículos ni catálogo de servicios; la placa (5 a 7 letras o números, se normaliza `abc-123` → `ABC123`), la marca, el tipo y cada servicio con su precio se escriben al facturar. Tipos de vehículo: AUTOMOVIL, CAMIONETA, CAMPERO, MOTOCICLETA, CAMION, BUS, OTRO.
- **Tipos de ítem:** SERVICIO (descripción y precio escritos en la factura), REPUESTO (con `costoTaller`) y ADICIONAL (concepto extra con valor propio).
- **Costos:** el mecánico puede registrar el costo de un repuesto, pero solo el dueño lo ve en las respuestas.
- **Consecutivo por taller** con contador atómico en Mongo. Si el guardado falla justo después de tomar el número, puede quedar un hueco.
- **Concurrencia:** cada factura lleva un número de versión; si dos personas la editan a la vez, la segunda recibe un 409 y debe recargar.
- **Datos del cliente:** opcionales; si se guarda alguno, la API exige `autorizaTratamientoDatos: true` y registra cuándo se autorizó.
- **Kilometraje:** se registra en la factura (por visita) y, al generarla, el vehículo conserva el último conocido.

- **Resumen (RF-10):** cuenta facturas por fecha de generación en **hora de Colombia** (America/Bogota); una factura generada a las 11:30 p. m. cuenta ese día aunque en UTC ya sea el siguiente. La semana va de lunes a domingo; el mes es el mes calendario. Sin parámetros devuelve el mes actual; el rango máximo es de 366 días.
- **Qué incluye:** facturas generadas, total facturado, promedio, anuladas (aparte, no suman), cantidad de servicios, ingresos por tipo, 5 servicios más pedidos (agrupados sin importar mayúsculas) y desglose día a día.
- **Utilidad de repuestos:** suma de (precio − costo) × cantidad solo en repuestos con costo registrado. `repuestosSinCosto` cuenta los que no tienen costo: si es mayor que 0, la utilidad es parcial.
- **Cálculo en memoria:** un taller genera unas decenas de facturas al mes; si un período supera 20.000 facturas, la API pide reducir el rango.
- **Historial:** ahora devuelve un objeto de página (`contenido`, `pagina`, `tamano`, `totalElementos`, `totalPaginas`) en vez de una lista simple.

- **PDF (Apache PDFBox):** A4, varias páginas si hay muchos ítems (repite el encabezado de la tabla). Muestra taller, número, fecha en hora de Colombia, vehículo, cliente (si existe), ítems y total con puntos de miles. Lleva siempre la nota de que es un documento interno sin validez tributaria.
- **Qué NO imprime:** nunca el costo del repuesto para el taller ni el motivo de una anulación (el PDF puede llegar al cliente). Una factura anulada sale marcada «COMPROBANTE ANULADO».
- **Solo generadas o anuladas:** un borrador responde 409, para que nadie entregue por error un documento sin número.
- **Símbolos:** las fuentes estándar cubren tildes y ñ; cualquier otro símbolo (emojis, alfabetos no latinos) se reemplaza por «?» en el PDF en vez de fallar.
- **Acceso:** el PDF exige el token como el resto de la API; la app debe pedirlo con el encabezado Authorization y luego mostrarlo o compartirlo (no sirve un enlace directo en el navegador).

- **Pago:** una factura generada nace pendiente. Cualquiera del equipo la marca pagada; solo el dueño puede devolverla a pendiente. «Por cobrar» del resumen cuenta las pendientes del período consultado, no la deuda histórica.
- **Borradores en pantalla:** «Guardar borrador» y «Emitir factura» sincronizan solo lo que cambió. Un borrador con ítems que la pantalla no sabe editar (varios extras creados por la API) se puede emitir o descartar, no editar.

## Limitaciones conocidas (para fases siguientes)
- Un token ya emitido sigue valiendo hasta vencer aunque se cambie la contraseña (la cuenta desactivada sí se corta).
- No hay recuperación de contraseña por correo si el dueño la olvida.
- El PDF no lleva logo del taller ni código QR; el diseño es sencillo a propósito.
- La pantalla no tiene pruebas automáticas dentro del proyecto; se verificó en un navegador real con datos simulados.
- Hace falta internet en el navegador para cargar las tipografías de Google Fonts; sin ellas usa tipografías del sistema.
- Para corregir la cantidad de un ítem hay que quitarlo y volver a agregarlo.
- El resumen no compara contra el período anterior ni exporta a Excel/PDF.
- Los vehículos no se pueden eliminar (cuando existan facturas, su historial debe conservarse).
