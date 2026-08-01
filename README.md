# Hotel Reservation System

This project is a simple Java hotel reservation system that connects to a MariaDB/MySQL database.

## Maven Setup

This project includes the Maven Wrapper so you do not need Maven installed globally.

1. From the project root:

```bash
cd /home/user/practice/Personals
./mvnw clean package
```

2. If you do have Maven installed and prefer it, you can use:

```bash
mvn clean package
```

This will compile the code and produce a shaded JAR in `target/hotel-reservation-system.jar`.

## Run

```bash
cd /home/user/practice/Personals
java -jar target/hotel-reservation-system.jar
```

## Notes

- The project uses source files from the existing `src/` directory.
- The entry point is `HotelReservationSystem`.
- The MariaDB driver dependency is declared in `pom.xml`.
