-- 01_core_schema.sql
USE RACING;

CREATE TABLE Stable (
  stableId   VARCHAR(15) NOT NULL,
  stableName VARCHAR(30),
  location   VARCHAR(30),
  colors     VARCHAR(20),
  PRIMARY KEY (stableId)
) ENGINE=InnoDB;

CREATE TABLE Horse (
  horseId      VARCHAR(15) NOT NULL,
  horseName    VARCHAR(15) NOT NULL,
  age          INT,
  gender       CHAR(1),
  registration INT NOT NULL,
  stableId     VARCHAR(15) NOT NULL,
  PRIMARY KEY (horseId),
  CONSTRAINT fk_horse_stable FOREIGN KEY (stableId) REFERENCES Stable(stableId)
) ENGINE=InnoDB;

CREATE TABLE Owner (
  ownerId VARCHAR(15) NOT NULL,
  lname   VARCHAR(15),
  fname   VARCHAR(15),
  PRIMARY KEY (ownerId)
) ENGINE=InnoDB;

CREATE TABLE Owns (
  ownerId VARCHAR(15) NOT NULL,
  horseId VARCHAR(15) NOT NULL,
  PRIMARY KEY (ownerId, horseId),
  CONSTRAINT fk_owns_owner FOREIGN KEY (ownerId) REFERENCES Owner(ownerId),
  CONSTRAINT fk_owns_horse FOREIGN KEY (horseId) REFERENCES Horse(horseId)
) ENGINE=InnoDB;

CREATE TABLE Trainer (
  trainerId VARCHAR(15) NOT NULL,
  lname     VARCHAR(30),
  fname     VARCHAR(30),
  stableId  VARCHAR(15),
  PRIMARY KEY (trainerId),
  CONSTRAINT fk_trainer_stable FOREIGN KEY (stableId) REFERENCES Stable(stableId)
) ENGINE=InnoDB;

CREATE TABLE Track (
  trackName VARCHAR(30) NOT NULL,
  location  VARCHAR(30),
  length    INT,
  PRIMARY KEY (trackName)
) ENGINE=InnoDB;

CREATE TABLE Race (
  raceId    VARCHAR(15) NOT NULL,
  raceName  VARCHAR(30),
  trackName VARCHAR(30),
  raceDate  DATE,
  raceTime  TIME,
  PRIMARY KEY (raceId),
  CONSTRAINT fk_race_track FOREIGN KEY (trackName) REFERENCES Track(trackName)
) ENGINE=InnoDB;

CREATE TABLE RaceResults (
  raceId  VARCHAR(15) NOT NULL,
  horseId VARCHAR(15) NOT NULL,
  results VARCHAR(15),
  prize   FLOAT(10,2),
  PRIMARY KEY (raceId, horseId),
  CONSTRAINT fk_raceresults_race FOREIGN KEY (raceId) REFERENCES Race(raceId),
  CONSTRAINT fk_raceresults_horse FOREIGN KEY (horseId) REFERENCES Horse(horseId)
) ENGINE=InnoDB;
