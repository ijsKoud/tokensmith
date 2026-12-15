plugins {
    id("buildlogic.spring-service")
    id("buildlogic.spring-jpa")
}

dependencies {
    implementation(project(":packages:security"))
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-restclient")
    implementation("tools.jackson.module:jackson-module-kotlin")
    runtimeOnly("org.postgresql:postgresql")

    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.security:spring-security-test")
    testRuntimeOnly("com.h2database:h2")
}

tasks.bootRun { systemProperty("spring.profiles.active", "local") }
