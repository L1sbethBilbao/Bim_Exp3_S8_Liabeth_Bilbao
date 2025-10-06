#Creacion de base de datos
CREATE DATABASE IF NOT EXISTS Cine_DB;

# Usar base de datos
USE Cine_DB;

#creaacion de usuario y permisos
CREATE USER IF NOT EXISTS 'cine_user' @'%' IDENTIFIED BY 'cine_pass';
GRANT ALL PRIVILEGES ON Cine_DB.* TO 'cine_user' @'%';
FLUSH PRIVILEGES;

# confirmar en que bd estoy posicionado
SELECT
  DATABASE();
  
--  (opcional) Verificar contexto
-- SELECT DATABASE() AS base_actual;
-- SELECT CURRENT_USER() AS usuario_conectado;

# Creacion de tabla cartelera
DROP TABLE IF EXISTS Cartelera;

CREATE TABLE Cartelera (
  id INT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
  titulo VARCHAR(150) NOT NULL,
  director VARCHAR(120) NOT NULL,
  anio INT NOT NULL,
  duracion INT UNSIGNED NOT NULL,
  genero ENUM(
    'ACCION',
    'DRAMA',
    'COMEDIA',
    'AVENTURA',
    'ANIMACION',
    'CIENCIA_FICCION',
    'TERROR',
    'ROMANCE'
  ) NOT NULL,
  UNIQUE KEY uk_titulo_director_anio (titulo, director, anio),
  -- CHECK (anio BETWEEN 1888 AND YEAR(CURDATE())), 
  CHECK (duracion BETWEEN 1 AND 999)
) ENGINE = InnoDB;

#insert de data de prueba
INSERT INTO Cartelera (titulo, director, anio, duracion, genero) VALUES
  ('La Ciudad Invisible', 'A. Gómez', 2022, 115, 'DRAMA'),
  ('Risas en 3 actos', 'M. Pérez', 2021, 97, 'COMEDIA'),
  ('Misión Polar', 'C. Ruiz', 2023, 129, 'ACCION');

# Selecion Verificar datos cartelera
select * from Cartelera;
SHOW DATABASES;

-- #selecion de usuario actual
-- SELECT CURRENT_USER() AS usuario_conectado;

-- #seleccion de base de datos seleccionada
-- SELECT DATABASE() AS base_actual;

-- #mostrar todas las bd disponibles
-- SHOW DATABASES;

-- # usar base de datos Cine_DB
-- USE Cine_DB;

-- ==============================
--   SEMANA 7 · Stored Procedures
-- ==============================

-- Asegurar privilegios de ejecución para el usuario de la app
GRANT EXECUTE ON Cine_DB.* TO 'cine_user'@'%';
FLUSH PRIVILEGES;


-- ==================================================
-- 1) UPDATE · sp_update_pelicula
-- ==================================================
USE Cine_DB;
DROP PROCEDURE IF EXISTS sp_update_pelicula;
DELIMITER //
CREATE PROCEDURE sp_update_pelicula (
    IN  p_id         INT UNSIGNED,
    IN  p_titulo     VARCHAR(150),
    IN  p_director   VARCHAR(120),
    IN  p_anio       INT,
    IN  p_duracion   INT UNSIGNED,
    IN  p_genero     VARCHAR(20),
    OUT p_rows       INT
)
BEGIN
    DECLARE exit handler FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        SET p_rows = -1;
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Error SQL inesperado en sp_update_pelicula.';
    END;

    START TRANSACTION;

 -- 1) Existencia por ID
    IF NOT EXISTS (SELECT 1 FROM Cartelera WHERE id = p_id) THEN
        ROLLBACK;
        SET p_rows = 0;
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'No existe película con ese ID.';
    END IF;

-- 2) Validaciones de datos
    IF p_titulo IS NULL OR p_director IS NULL OR p_anio IS NULL OR p_duracion IS NULL OR p_genero IS NULL THEN
        ROLLBACK;
        SET p_rows = 0;
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Campos obligatorios vacíos.';
    END IF;

    IF p_duracion < 1 OR p_duracion > 999 THEN
        ROLLBACK;
        SET p_rows = 0;
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Duración fuera de rango [1..999].';
    END IF;
    
-- Año razonable (cine desde 1888) y no muy futuro
    IF p_anio < 1888 OR p_anio > YEAR(CURDATE()) + 1 THEN
        ROLLBACK;
        SET p_rows = 0;
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Año inválido.';
    END IF;

 -- 3) Validación de género permitido
    IF UPPER(p_genero) NOT IN ('ACCION','DRAMA','COMEDIA','AVENTURA','ANIMACION','CIENCIA_FICCION','TERROR','ROMANCE') THEN
        ROLLBACK;
        SET p_rows = 0;
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Género no permitido.';
    END IF;

-- 4) Evitar duplicado lógico
    IF EXISTS (
        SELECT 1
        FROM Cartelera
        WHERE titulo = p_titulo
          AND director = p_director
          AND anio = p_anio
          AND id <> p_id
    ) THEN
        ROLLBACK;
        SET p_rows = 0;
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Duplicado: existe otra película con mismo título, director y año.';
    END IF;

-- 5) UPDATE
    UPDATE Cartelera
       SET titulo   = p_titulo,
           director = p_director,
           anio     = p_anio,
           duracion = p_duracion,
           genero   = UPPER(p_genero)
     WHERE id = p_id;

    SET p_rows = ROW_COUNT();
    COMMIT;
END //
DELIMITER ;

-- ==================================================
-- 2) DELETE · sp_delete_pelicula
-- ==================================================
DROP PROCEDURE IF EXISTS sp_delete_pelicula;
DELIMITER //
CREATE PROCEDURE sp_delete_pelicula (
    IN  p_id    INT UNSIGNED,
    OUT p_rows  INT
)
BEGIN
    DECLARE exit handler FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        SET p_rows = -1;
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Error SQL inesperado en sp_delete_pelicula.';
    END;

    START TRANSACTION;
    
-- 1) Validar existencia
    IF NOT EXISTS (SELECT 1 FROM Cartelera WHERE id = p_id) THEN
        ROLLBACK;
        SET p_rows = 0;
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'No existe película con ese ID.';
    END IF;

 -- 2) Eliminar
    DELETE FROM Cartelera WHERE id = p_id;

    SET p_rows = ROW_COUNT();
    COMMIT;
END //
DELIMITER ;

-- ==================================================
-- 3) [Opcional] GET por ID
-- Útil para precargar formularios de Modificar/Eliminar
-- ==================================================
DROP PROCEDURE IF EXISTS sp_get_pelicula_by_id;
DELIMITER //
CREATE PROCEDURE sp_get_pelicula_by_id (IN p_id INT UNSIGNED)
BEGIN
    SELECT id, titulo, director, anio, duracion, genero
      FROM Cartelera
     WHERE id = p_id;
END //
DELIMITER ;

-- ==================================================
-- 4) [Opcional] Buscar por título
-- Útil para botón "Buscar" en la GUI
-- ==================================================
DROP PROCEDURE IF EXISTS sp_find_peliculas_by_titulo;
DELIMITER //
CREATE PROCEDURE sp_find_peliculas_by_titulo (IN p_titulo VARCHAR(150))
BEGIN
    SELECT id, titulo, director, anio, duracion, genero
      FROM Cartelera
     WHERE titulo LIKE CONCAT('%', p_titulo, '%')
     ORDER BY anio DESC, titulo ASC;
END //
DELIMITER ;


-- verificar la tabla
USE Cine_DB;
SELECT * FROM Cartelera;

-- verificar que existen los procedimientos 
SHOW PROCEDURE STATUS WHERE Db = 'Cine_DB';

-- ¿La columna quedó en 120?
SHOW COLUMNS FROM Cine_DB.Cartelera LIKE 'director';



