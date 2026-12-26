package com.university.ticketbooking.service;

import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.test.context.TestPropertySource;

/** Memes tests sur le MySQL/MariaDB de XAMPP : definir la variable d'environnement MARIADB_TEST=true. */
@EnabledIfEnvironmentVariable(named = "MARIADB_TEST", matches = "true")
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/ticket_booking_test?createDatabaseIfNotExist=true",
        "spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver",
        "spring.datasource.username=root",
        "spring.datasource.password="
})
class SeatConcurrencyMariaDbTest extends SeatConcurrencyTest {
}
