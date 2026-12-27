-- 02_procedures_and_triggers.sql
USE RACING;

CREATE TABLE IF NOT EXISTS old_info (
  horseId      VARCHAR(15) NOT NULL,
  horseName    VARCHAR(15) NOT NULL,
  age          INT,
  gender       CHAR(1),
  registration INT NOT NULL,
  stableId     VARCHAR(15) NOT NULL,
  deleted_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX (horseId)
) ENGINE=InnoDB;

DELIMITER $$
CREATE OR REPLACE TRIGGER trg_horse_before_delete
BEFORE DELETE ON Horse
FOR EACH ROW
BEGIN
  INSERT INTO old_info (horseId, horseName, age, gender, registration, stableId, deleted_at)
  VALUES (OLD.horseId, OLD.horseName, OLD.age, OLD.gender, OLD.registration, OLD.stableId, NOW());
END $$
DELIMITER ;

DELIMITER $$
CREATE OR REPLACE PROCEDURE sp_delete_owner_and_related(IN p_ownerId VARCHAR(15))
BEGIN
  DECLARE exit handler FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    RESIGNAL;
  END;

  START TRANSACTION;

  CREATE TEMPORARY TABLE IF NOT EXISTS t_single_owned_horses (horseId VARCHAR(15) PRIMARY KEY);
  DELETE FROM t_single_owned_horses;

  INSERT INTO t_single_owned_horses (horseId)
  SELECT o.horseId
  FROM Owns o
  WHERE o.ownerId = p_ownerId
    AND NOT EXISTS (
      SELECT 1 FROM Owns o2
      WHERE o2.horseId = o.horseId AND o2.ownerId <> p_ownerId
    );

  DELETE FROM Owns WHERE ownerId = p_ownerId;

  DELETE rr FROM RaceResults rr
  JOIN t_single_owned_horses th ON th.horseId = rr.horseId;

  DELETE h FROM Horse h
  JOIN t_single_owned_horses th ON th.horseId = h.horseId;

  DELETE FROM Owner WHERE ownerId = p_ownerId;

  DROP TEMPORARY TABLE IF EXISTS t_single_owned_horses;

  COMMIT;
END $$
DELIMITER ;
