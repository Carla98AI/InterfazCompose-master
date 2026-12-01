plugins {
    java
    id("org.springframework.boot") version "4.1.1"
}

group = "cl.duoc.dsy1105"
version = "1.0.0"

java {
    toolchain { languageVersion = JavaLanguageVersion.of(17) }
}

repositories { mavenCentral() }

dependencies {
    implementation(platform("org.springframework.boot:spring-boot-dependencies:4.1.1"))

    // API REST, persistencia JPA y validación de los datos recibidos.
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")

    // Base de datos MySQL usada al ejecutar el servidor.
    runtimeOnly("com.mysql:mysql-connector-j")

    // Pruebas: usan H2 en memoria para no depender de MySQL.
    testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testRuntimeOnly("com.h2database:h2")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<Test> { useJUnitPlatform() }
