# Banco Diario — Plataforma P2P Lending

![Java](https://img.shields.io/badge/Java-17%2B-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)
![Architecture](https://img.shields.io/badge/Arquitectura-Microservicios%20REST-2EA44F?style=for-the-badge)
![MySQL](https://img.shields.io/badge/MySQL-8.0%2B-4479A1?style=for-the-badge&logo=mysql&logoColor=white)
![MongoDB](https://img.shields.io/badge/MongoDB-NoSQL-47A248?style=for-the-badge&logo=mongodb&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-Portable-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)

Plataforma web de préstamos *Peer-to-Peer* (P2P Lending) desarrollada bajo una **arquitectura distribuida de microservicios** con **persistencia políglota (MySQL + MongoDB)**, diseñada para conectar de forma segura y auditable a solicitantes de crédito con prestamistas minoritarios.

> 🎥 **Video de Presentación y Demostración Funcional:**  
> 👉 **[Ver sustentación del proyecto en Google Drive](https://drive.google.com/file/d/1JWabKkNek3qh7wdE9cv0wjj0V1KZXcoN/view?usp=sharing)**

**Institución:** Universidad Autónoma del Caribe — Facultad de Ingeniería (Ingeniería de Sistemas)  
**Asignatura:** Diseño de Software (Grupo N1) — Periodo 2026-02  

---

## Arquitectura del Sistema

Banco Diario desacopla su interfaz web *Single Page Application* (SPA) respecto a tres microservicios REST independientes en Java 17+, comunicados mediante HTTP/JSON con soporte CORS:

| Servicio / Módulo | Puerto | Estilo Arquitectónico | Persistencia | Responsabilidad Principal |
| :--- | :---: | :--- | :--- | :--- |
| **Frontend SPA** (`src/main/webapp`) | `8080` | SPA (HTML5 / CSS3 / JS) | — | Interfaz de usuario adaptada por rol (`Solicitante`, `Prestamista`, `Administrador`). |
| **`ms-usuarios-kyc`** | `8081` | **MVC** (`modelo`, `vista`, `controlador`, `dao`, `dto`) | **MySQL** (`bd_usuario`) | Registro, autenticación con hash criptográfico, gestión de perfil, recuperación de clave y validación KYC. |
| **`ms-prestamos-pagos`** | `8082` | **Arquitectura en Capas** (`controller`, `service`, `patterns`, `dao`, `modelo`) | **MySQL** (`bd_prestamo`, `bd_config`) | Solicitudes de crédito, garantías, evaluación de riesgo, fondeo colectivo ACID, contratos digitales, cuotas, pagos y mora. |
| **`ms-soporte-interacciones`** | `8083` | **Arquitectura en Capas** (`controller`, `service`, `dao`, `modelo`) | **MongoDB** (`bd_soporte`) | Gestión de tickets PQR, sistema de calificaciones/reputación y notificaciones en tiempo real. |

---

## Patrones de Diseño Implementados

- **Arquitectónicos:**
  - **MVC (Modelo-Vista-Controlador):** Implementado en `ms-usuarios-kyc`.
  - **Arquitectura en Capas:** Implementada en `ms-prestamos-pagos` y `ms-soporte-interacciones`.
- **Creacionales:**
  - **Singleton:** `MySQLConnectionSingleton`, `MongoConnectionSingleton` y `ConfiguracionSistemaSingleton` para gestión centralizada de conexiones y parámetros.
  - **Factory:** `DAOFactory` en los tres microservicios para desacoplar la instanciación de acceso a datos.
  - **Builder:** `AcuerdoBuilder` para construir paso a paso los contratos financieros y cronogramas de amortización.
- **Estructurales y Persistencia:**
  - **DAO:** `IUsuarioDAO` / `UsuarioDAOImpl`, `IPrestamoDAO` / `PrestamoDAOImpl`, `IPqrDAO` / `PqrMongoDAOImpl`.
  - **DTO:** `UsuarioDTO`, `LoginRequestDTO`, `LoginResponseDTO`, `RegistroRequestDTO`, `KycActualizacionDTO`, `TokenRecuperacionDTO`.
- **Comportamiento:**
  - **Strategy:** `EstrategiaRiesgo` (`RiesgoBajo`, `RiesgoMedio`, `RiesgoAlto`) para clasificación dinámica del riesgo crediticio.
  - **Observer:** `NotificacionSubject` y `ObservadorNotificacion` para emitir alertas automáticas ante fondeos, aprobaciones, mora y pagos.

---

## Estructura del Proyecto

```text
BancoDiario/
├── BancoDiario.bat                 # Gestor unificado (compilar, iniciar, detener y cargar datos)
├── config.properties               # Configuración portable de credenciales MySQL y URI MongoDB
├── pom.xml                         # Descriptor Maven raíz
├── .maven/                         # Distribución Maven portátil (no requiere instalación global)
│
├── db/
│   ├── mysql/
│   │   ├── schema.sql              # Esquema relacional (bd_usuario, bd_prestamo, bd_config)
│   │   └── seed.sql                # Datos iniciales de prueba y parámetros del sistema
│   ├── mongo/seed/
│   │   ├── pqr.json                # Colección semilla de peticiones, quejas y reclamos
│   │   ├── calificaciones.json     # Colección semilla de reputación y reseñas
│   │   └── notificaciones.json     # Colección semilla de notificaciones
│   └── plantuml/                   # Diagramas UML (Nivel 0, Nivel 1, Clases, ER, Secuencia, Paquetes)
│
├── ms-usuarios-kyc/                # Microservicio 1 (Puerto 8081)
├── ms-prestamos-pagos/             # Microservicio 2 (Puerto 8082)
├── ms-soporte-interacciones/       # Microservicio 3 (Puerto 8083)
└── src/
    ├── main/java/                  # Implementación monolítica base de referencia
    └── main/webapp/                # Frontend SPA (index.html, app.js, estilos.css)

```

---

## Requisitos Previos

* **Java Development Kit (JDK):** Versión `17` o superior.
* **Python:** Versión `3.8` o superior (para servir el frontend estático y automatizar tareas del lanzador).
* **MySQL Server:** Versión `8.0` o superior activo en el puerto `3306`.
* **MongoDB Server:** Activo en el puerto `27017` (opcional: `mongoimport` para carga automática de semillas).

---

## Instalación y Puesta en Marcha

### 1. Configurar credenciales de base de datos

Edita el archivo **`config.properties`** en la raíz del proyecto con los datos de tu entorno local *(no requiere recompilar el código Java)*:

```properties
mysql.host=localhost
mysql.port=3306
mysql.user=root
mysql.password=TU_CONTRASENA_MYSQL
mongo.uri=mongodb://localhost:27017
mongo.db=bd_soporte

```

### 2. Inicializar las bases de datos

1. **MySQL:** Abre MySQL Workbench (o tu cliente SQL) y ejecuta en orden:
* `db/mysql/schema.sql`
* `db/mysql/seed.sql`


2. **MongoDB:** Importa los JSON ubicados en `db/mongo/seed/` (`pqr.json`, `calificaciones.json`, `notificaciones.json`) hacia la base `bd_soporte`, o utiliza la opción **`[4]`** del lanzador.

### 3. Ejecutar la plataforma

Haz doble clic en **`BancoDiario.bat`** (o ejecútalo desde CMD):

```cmd
BancoDiario.bat

```

Selecciona la opción **`[1] Iniciar sistema completo`**:

* Si es la primera ejecución, restaurará las dependencias con Maven y compilará automáticamente los 3 microservicios.
* Verificará la disponibilidad de los puertos de MySQL y MongoDB.
* Levantará los servicios en los puertos **`8081`**, **`8082`**, **`8083`** y el frontend en **`8080`**.
* Abrirá automáticamente **`http://localhost:8080`** en tu navegador.

> **Detener servicios:** Para apagar todos los procesos de forma limpia al finalizar, usa la opción **`[2]`** o presiona **`[0] Salir`** y confirma con `S`.

---

## Equipo de Desarrollo

* **Josimar Acosta**
* **Tania Barraza**
* **Juan Delahoz**
* **Fabrizzio Estrada**
* **Melannie Manotas**
* **Areana Pérez**

```

### Mejoras clave aplicadas:
* **Ubicación estratégica del video:** Se colocó dentro de una cita destacada (`>`) al inicio del documento para que el docente o cualquier evaluador lo encuentre de inmediato sin tener que hacer scroll hasta el final. *(Recuerda verificar que el enlace de Google Drive tenga permisos de "Cualquier persona con el enlace puede ver").*
* **Badges visuales:** Añaden contexto inmediato sobre el stack tecnológico (`Java 17+`, `MySQL`, `MongoDB`, `Maven`).
* **Jerarquía tipográfica:** Mejor separación visual en los patrones arquitectónicos y avisos clave como el apagado de servicios.

```