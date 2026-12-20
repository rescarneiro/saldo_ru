import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.roborazzi)
}

// Assinatura de release: lida de keystore.properties (na raiz do projeto) ou de variáveis de ambiente.
// Guarde a chave (.jks) e este arquivo: sem eles, versões futuras não conseguem atualizar o app instalado.
val keystoreProps =
  Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
  }

fun signingValue(key: String, env: String): String? =
  keystoreProps.getProperty(key) ?: System.getenv(env)

android {
  namespace = "com.example"
  compileSdk { version = release(37) }

  defaultConfig {
    applicationId = "com.saldoru.app"
    minSdk = 24
    targetSdk = 36
    versionCode = 4
    versionName = "1.3"
    // Repositório público onde as novas versões são publicadas (GitHub Releases).
    buildConfigField("String", "UPDATE_REPO", "\"rescarneiro/saldo_ru\"")

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  signingConfigs {
    create("release") {
      storeFile = rootProject.file(signingValue("storeFile", "KEYSTORE_PATH") ?: "saldo-ru-release.jks")
      storePassword = signingValue("storePassword", "STORE_PASSWORD")
      keyAlias = signingValue("keyAlias", "KEY_ALIAS") ?: "saldo-ru"
      keyPassword = signingValue("keyPassword", "KEY_PASSWORD")
    }
  }

  // O calendário oficial (calendario/calendario-ru.json) vai embutido no APK.
  sourceSets.getByName("main").assets.directories.add(rootProject.file("calendario").path)

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
    // Permite usar java.time (datas) também no Android 7 (minSdk 24)
    isCoreLibraryDesugaringEnabled = true
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
}

ksp {
  // Guarda o esquema do banco em app/schemas, para escrever migrações seguras no futuro
  arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
  coreLibraryDesugaring(libs.desugar.jdk.libs)
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.zxing.core)
  implementation(libs.play.services.code.scanner)
  testImplementation(platform(libs.androidx.compose.bom))
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
}

// Componentes e molas do Material 3 Expressive ainda são marcados como experimentais.
kotlin {
  compilerOptions {
    optIn.add("androidx.compose.material3.ExperimentalMaterial3ExpressiveApi")
  }
}
