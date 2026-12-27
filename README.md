# Horse racing database · ICS 321

A JavaFX desktop client for managing race results and horse ownership in MySQL. Guests can browse records. Administrators can enter results, transfer horses between stables, approve trainers and remove owners.

## What happens when an owner leaves?

A horse may have more than one owner. The [stored procedure](sql/02_procedures_and_triggers.sql) identifies horses owned solely by the departing owner before removing ownership links. It removes results for those horses and retains horses that still have another owner.

The procedure groups these changes in a transaction and rolls back on SQL errors. A trigger copies deleted horse records into an archive table with a timestamp. The [schema](sql/01_core_schema.sql) shows how ownership, races and results connect.

## MySQL compatibility

For a fresh MySQL 8 installation, change the two declarations in a local copy of script 02 from `CREATE OR REPLACE TRIGGER` and `CREATE OR REPLACE PROCEDURE` to `CREATE TRIGGER` and `CREATE PROCEDURE` before running it. Use a separate test database.

## Run locally

1. Use JDK 17, Maven 3.9+ and a fresh MySQL 8 instance with no RACING database. Stop on any SQL error.
2. From the project root in the MySQL client, run the commands below.

```sql
SOURCE sql/00_create_database.sql
SOURCE sql/01_core_schema.sql
SOURCE sql/02_procedures_and_triggers.sql
```

3. The course datasets are omitted. To try guest browsing, create your own test records in the empty schema.
4. Copy `src/main/resources/application.properties.example` to `src/main/resources/application.properties`. Enter local database credentials in the ignored copy.
5. Run `mvn clean javafx:run` and check that guest browsing returns your test records.
