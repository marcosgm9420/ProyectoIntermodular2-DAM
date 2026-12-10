plugins {
    id("com.android.application")
}

android {
    namespace = "org.vulnfollowup.android"
    compileSdk = 37

    defaultConfig {
        applicationId = "org.vulnfollowup.android"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1"
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.8.0")
    implementation("com.google.android.material:material:1.14.0")
}

// El servidor usa un certificado autofirmado que cada uno genera en local
// (backend/scripts/generate-cert). Antes de compilar se copia su parte publica
// (vulnfollowup.crt) a res/raw para que la app confie en el (ver network_security_config.xml).
val copyServerCert by tasks.registering(Copy::class) {
    from(rootProject.file("../backend/certs/vulnfollowup.crt"))
    into(layout.projectDirectory.dir("src/main/res/raw"))
    rename { "vulnfollowup_cert.crt" }
}
tasks.named("preBuild") { dependsOn(copyServerCert) }
