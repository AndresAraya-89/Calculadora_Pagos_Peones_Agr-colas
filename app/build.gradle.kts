import java.util.Properties

// Llave de firma: se lee de keystore.properties (fuera de git). Sin ese archivo, la versión
// release se compila sin firmar y solo se puede instalar la versión de prueba (debug).
// La empresa usa la misma llave en todas sus apps: con -Pfirma=<ruta a otro keystore.properties>
// (por ejemplo el de Calculos_Ventas) se firma con ella sin copiarla a este proyecto.
val archivoFirma: File = (findProperty("firma") as String?)?.let { File(it) } ?: rootProject.file("keystore.properties")
val firma = Properties().apply {
    archivoFirma.takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

/** La llave: ruta absoluta, o relativa al módulo app del proyecto dueño del archivo, o a su carpeta. */
fun llave(ruta: String): File {
    val f = File(ruta)
    if (f.isAbsolute) return f
    val carpeta = archivoFirma.absoluteFile.parentFile
    return listOf(File(carpeta, "app/$ruta"), File(carpeta, ruta)).firstOrNull { it.exists() } ?: File(carpeta, "app/$ruta")
}

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.finca.pagopeones"
    compileSdk = 37

    defaultConfig {
        // Se conserva el paquete de la 1.0 (la 1.0 se desinstala antes, RT-08).
        applicationId = "com.finca.pagopeones"
        minSdk = 26
        targetSdk = 37
        versionCode = 2
        versionName = "2.0"
    }

    signingConfigs {
        if (!firma.isEmpty) {
            create("release") {
                storeFile = llave(firma.getProperty("storeFile"))
                storePassword = firma.getProperty("storePassword")
                keyAlias = firma.getProperty("keyAlias")
                keyPassword = firma.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // APK lo más liviano posible (RNF-11)
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (!firma.isEmpty) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":core"))

    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core:1.7.8")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")

    // Pruebas del esquema y de la base de datos en la JVM (SQLite real, sin emulador)
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.xerial:sqlite-jdbc:3.54.1.0")
}
