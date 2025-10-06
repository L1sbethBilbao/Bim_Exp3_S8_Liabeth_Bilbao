#  Cines Magenta — Proyecto Semanas 6, 7 y 8 (PRY2203)

**Autora:** Lisbeth Bilbao  
**Tecnologías:** Java 21, Swing (GUI), JDBC, MySQL 8, Maven, MySQL Connector/J 9.4.0, Stored Procedures (MySQL), JUnit 5, Mockito (core/junit-jupiter/inline), AssertJ, JaCoCo  
**Descripción:** CRUD de películas con **Agregar / Listar (con filtros) / Modificar / Eliminar**, búsqueda por título, edición directa en JTable y filtros por **género/años** y **director**.
---

## 1) Requisitos
- **Java 21**  
- **MySQL 8** (servidor activo) y **MySQL Workbench**  
- **IntelliJ IDEA** (o Maven por consola)

---

## 2) Crear la Base de Datos
En **MySQL Workbench** conectarse y ejecutar:

```sql
SOURCE Script_bd_java_S6_S7_S8_ultimo.sql;
```
---

## 3) Configurar la conexión (`db.properties`)
En la **raíz del proyecto** (junto a `pom.xml`) debe existir **`db.properties`** con:


db.url=jdbc:mysql://localhost:3306/Cine_DB
db.user=cine_user
db.password=cine_pass


## 4) Ejecutar la aplicación (GUI)
**Opción A — IntelliJ IDEA**
1. Abrir el proyecto (archivo **`pom.xml`**).  
2. Esperar que Maven descargue dependencias.  
3. Ejecutar la clase **`com.duoc.cinesmagenta.presentation.view.MainFrame`**  
   *(Si tu clase principal tiene otro nombre/paquete, ejecuta esa.)*

**Opción B — Consola con Maven (opcional)**
```bash
```

mvn clean compile
mvn exec:java -Dexec.mainClass="com.duoc.cinesmagenta.presentation.view.MainFrame"

---

## 5) Funcionamiento del Proyecto

Al ejecutar la aplicación se abre la ventana principal **Cines Magenta**, que permite gestionar películas de la base de datos.

- **Agregar:** abre un formulario para ingresar una nueva película (título, director, año, duración y género).
- **Listar:** muestra todas las películas registradas, con búsqueda por título y filtros avanzados (por género/año o director).
- **Modificar:** permite editar una película existente cargándola por ID y actualizando sus datos.
- **Eliminar:** borra una película existente por su ID.

**En la vista de listado:**
- **Buscar título:** permite filtrar películas por nombre.
- **Refrescar:** recarga los datos desde la base para asegurar que estén actualizados.
- **Guardar cambios:** guarda directamente las ediciones hechas en la tabla (JTable).
- **Eliminar seleccionado:** elimina la película marcada en la tabla.

**Menú superior:** incluye accesos a las mismas funciones principales  
(Archivo → Salir, Películas → Agregar / Listar / Modificar / Eliminar).

**Atajos de teclado:**
- Ctrl + N → Agregar
- Ctrl + L → Listar
- Ctrl + M → Modificar
- Supr → Eliminar
- Ctrl + Q → Salir

**Pruebas:** los tests unitarios (JUnit 5 + Mockito) validan toda la lógica de la interfaz y los controladores,
garantizando independencia de la capa de persistencia.


---

## 6) Créditos y licencia
Proyecto académico para la asignatura **PRY2203 - Programación Orientada a Objetos 2** (Duoc UC).  
Autora: **Lisbeth Bilbao** — Todos los derechos reservados © 2025.


