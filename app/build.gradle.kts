plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("com.google.dagger.hilt.android")
    id("kotlin-kapt")
    id("org.jetbrains.kotlin.plugin.compose")

}

android {
    namespace = "com.example.testusoandroidstudio_1_usochicamocha"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.testusoandroidstudio_1_usochicamocha"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
        javaCompileOptions {
            annotationProcessorOptions {
                arguments["room.schemaLocation"] = "$projectDir/schemas"
            }
        }
    }

    signingConfigs {
        create("debugFixed") {
            storeFile = file("usochicamocha-debug.keystore")
            storePassword = "Usochicamocha1"
            keyAlias = "usochicamocha"
            keyPassword = "Usochicamocha1"
        }
        // Firma de producción: fuera del repositorio. Antes el release se firmaba con el keystore
        // de depuración, que está versionado junto con sus claves, y cualquiera con el repo podía
        // firmar un APK que Android acepta como actualización. Se toma de ~/.gradle/gradle.properties
        // o de variables de entorno (USOCHICAMOCHA_RELEASE_STORE_FILE, _STORE_PASSWORD, _KEY_ALIAS,
        // _KEY_PASSWORD). Sin ellas el release sale sin firmar (o se firma con el asistente
        // "Generate Signed App Bundle / APK" de Android Studio).
        val firmaRelease = listOf("STORE_FILE", "STORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD").associateWith { clave ->
            (project.findProperty("USOCHICAMOCHA_RELEASE_$clave") as String?)
                ?: System.getenv("USOCHICAMOCHA_RELEASE_$clave")
        }
        if (firmaRelease.values.none { it.isNullOrBlank() }) {
            create("release") {
                storeFile = file(firmaRelease.getValue("STORE_FILE")!!)
                storePassword = firmaRelease.getValue("STORE_PASSWORD")
                keyAlias = firmaRelease.getValue("KEY_ALIAS")
                keyPassword = firmaRelease.getValue("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debugFixed")
            buildConfigField("String", "BASE_URL", "\"https://back-test.usochicamocha.co/api/\"")
            //buildConfigField("String", "BASE_URL", "\"http://10.0.2.2:8080/api/\"")
        }
        release {
            signingConfig = signingConfigs.findByName("release")
            // R8: reglas en proguard-rules.pro (el código propio no se toca; se reducen las librerías).
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("String", "BASE_URL", "\"https://server.usochicamocha.co/api/\"")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // minSdk 24 y la app usa java.time (LocalDate en captura, cronograma, sync), que solo
        // existe desde Android 8 (API 26): sin desugaring la app se cae en Android 7.x.
        isCoreLibraryDesugaringEnabled = true
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests.all {
            it.jvmArgs("--add-opens=java.base/java.lang=ALL-UNNAMED")
            it.jvmArgs("--add-opens=java.base/java.util=ALL-UNNAMED")
            it.jvmArgs("--add-opens=java.base/java.lang.reflect=ALL-UNNAMED")
            it.jvmArgs("--add-opens=java.base/java.text=ALL-UNNAMED")
            it.jvmArgs("--add-opens=java.desktop/java.awt.font=ALL-UNNAMED")
        }
    }
}



dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")

    // CORRECCIÓN: Se utilizan las rutas completas de las dependencias en lugar de los alias.

    // Core & Lifecycle
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.3")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.3")

    // Compose
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.foundation:foundation")
    // Iconos
    implementation("androidx.compose.material:material-icons-extended")


    //Coil para cargar imagenes
    implementation("io.coil-kt:coil-compose:2.6.0")
    // Navegación
    implementation("androidx.navigation:navigation-compose:2.7.7")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.0")

    // Moshi para la conversión de JSON
    implementation("com.squareup.moshi:moshi-kotlin:1.14.0")
    // Convertidor de Moshi para Retrofit
    implementation("com.squareup.retrofit2:converter-moshi:2.9.0")

    // Networking (Retrofit & OkHttp)
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.11.0")

    // DataStore para guardar tokens
    implementation("androidx.datastore:datastore-preferences:1.1.7")

    // Hilt para Inyección de Dependencias
    implementation("com.google.dagger:hilt-android:2.51.1")
    kapt("com.google.dagger:hilt-android-compiler:2.51.1")
    kapt ("androidx.hilt:hilt-compiler:1.2.0")
    // Hilt WorkManager Integration
    implementation("androidx.hilt:hilt-work:1.2.0")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")


    // Room para la base de datos local
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1") // Soporte para Coroutines
    kapt("androidx.room:room-compiler:2.6.1")

    // WorkManager Runtime
    implementation("androidx.work:work-runtime-ktx:2.9.0")



    // Pruebas
    testImplementation("junit:junit:4.13.2")
    testImplementation("io.mockk:mockk:1.13.5")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.0")
    testImplementation("androidx.work:work-testing:2.9.0")
    testImplementation("org.robolectric:robolectric:4.13")
    testImplementation("androidx.test.ext:junit:1.2.1")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("androidx.room:room-testing:2.6.1")
    testImplementation("app.cash.turbine:turbine:1.1.0")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.06.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
