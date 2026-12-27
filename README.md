# Horse racing database · ICS 321

A JavaFX desktop client for a MySQL race database. Guests can browse records. Administrators can enter results, transfer horses, approve trainers and remove owners. The SQL directory contains the schema, procedures and triggers.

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
