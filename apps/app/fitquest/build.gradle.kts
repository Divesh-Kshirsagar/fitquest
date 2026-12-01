plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("com.google.devtools.ksp")
}

val envProperties: Map<String, String> = run {
    val candidates = listOfNotNull(
        rootProject.file(".env"),
        project.file(".env"),
        rootProject.projectDir.parentFile?.resolve("apps/app/.env"),
        rootProject.projectDir.parentFile?.resolve(".env"),
        file("../.env")
    )
    val envFile = candidates.firstOrNull { it.exists() }
    if (envFile == null) {
        logger.warn(".env file not found in candidates")
        emptyMap()
    } else {
        envFile.readLines()
            .mapNotNull { line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("#") || !trimmed.contains("=")) {
                    null
                } else {
                    val key = trimmed.substringBefore("=").trim()
                    val value = trimmed.substringAfter("=", "").trim()
                    key to value
                }
            }
            .toMap()
    }
}

fun String.cleanEnvValue(): String = trim().trim('"').trim('\'')

/**
 * Escapes a value for embedding in a generated `buildConfigField` String
 * literal. A URL or key is arbitrary text from an env file, and an unescaped
 * quote or backslash would produce Kotlin that does not compile — a confusing
 * failure a long way from the .env line that caused it.
 */
fun String.asBuildConfigLiteral(): String =
    replace("\\", "\\\\").replace("\"", "\\\"")

fun envOrDefault(name: String, default: String = ""): String {
    val envValue = System.getenv(name)?.cleanEnvValue()
    if (!envValue.isNullOrEmpty()) return envValue

    val fileValue = envProperties[name]?.cleanEnvValue()
    if (!fileValue.isNullOrEmpty()) return fileValue

    return default
}

android {
    namespace = "com.example.mobileapp"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.mobileapp"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val mapTilerApiKey = envOrDefault("MAPTILER_API_KEY")
        val rawStyleUrl = envOrDefault("MAPTILER_STYLE_URL")
        val mapTilerStyleUrl = when {
            rawStyleUrl.isNotEmpty() -> {
                rawStyleUrl.replace("\${MAPTILER_API_KEY}", mapTilerApiKey)
                    .replace("\$MAPTILER_API_KEY", mapTilerApiKey)
            }
            mapTilerApiKey.isNotEmpty() -> {
                "https://api.maptiler.com/maps/streets-v2/style.json?key=$mapTilerApiKey"
            }
            else -> {
                "https://tiles.openfreemap.org/styles/liberty"
            }
        }
        buildConfigField("String", "MAPTILER_API_KEY", "\"$mapTilerApiKey\"")
        buildConfigField("String", "MAPTILER_STYLE_URL", "\"$mapTilerStyleUrl\"")

        // M11 (F-04) — Supabase Auth, the app's identity provider. Both values
        // are client-side by design: SUPABASE_URL is the project's public
        // endpoint and the ANON key is Supabase's PUBLISHABLE key, which ships
        // inside every Supabase client app and confers no authority on its own
        // — it identifies the project, not the user.
        //
        // The SERVICE-ROLE key must never be placed here. It bypasses Row Level
        // Security and would hand anyone who unzips the APK the entire database.
        //
        // Left empty by default: an unconfigured build compiles and runs, and
        // sign-in reports "not configured" instead of crashing at startup. The
        // values come from apps/app/.env (see .env.example) or the
        // environment — never from source.
        val supabaseUrl = envOrDefault("SUPABASE_URL")
        val supabaseAnonKey = envOrDefault("SUPABASE_ANON_KEY")
        buildConfigField("String", "SUPABASE_URL", "\"${supabaseUrl.asBuildConfigLiteral()}\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"${supabaseAnonKey.asBuildConfigLiteral()}\"")
    }

    // Two backend flavors (same app logic, only the backend URL differs).
    // The base URL field lives in the flavors, NOT defaultConfig, so each
    // variant is pinned by its flavor. Variants: <flavor><buildType>, e.g.
    // railwayDebug / localDebug.
    //
    // Each flavor also carries its own backend-URL POLICY (which hosts it will
    // accept from the remote config row, and whether plain http is allowed).
    // The policy is compiled in and is deliberately NOT overridable at
    // runtime: a remotely-supplied URL decides where every request's
    // `Authorization: Bearer <user access token>` is sent, so which hosts may
    // ever be named has to be something only a new APK can change. See
    // core/config/BackendUrlPolicy.kt.
    flavorDimensions += "backend"
    productFlavors {
        create("railway") {
            dimension = "backend"
            // Production: the deployed Railway backend. Deliberately NOT
            // env-overridable (no envOrDefault) so a local .env carrying a
            // LAN IP can never leak into the production APK.
            //
            // Corrected 2026-10-14 from `fitquest-api-production.up.railway.app`,
            // which no longer exists on Railway — it answers
            // `{"code":404,"message":"Application not found"}` — to the live
            // service. This value remains the app's fallback whenever the
            // remote configuration below has never been fetched.
            buildConfigField(
                "String",
                "BACKEND_BASE_URL",
                "\"https://fitquestv1-production.up.railway.app/\"",
            )
            // Comma-separated. An entry beginning with `.` matches any
            // subdomain of it; any other entry must equal the host exactly.
            // A leading-dot suffix (rather than the exact host) is what makes
            // an ordinary Railway service rename survivable without shipping a
            // new APK — the point of this feature. Moving to a custom domain
            // would still require one.
            buildConfigField("String", "ALLOWED_BACKEND_HOSTS", "\".up.railway.app\"")
            buildConfigField("boolean", "BACKEND_ALLOWS_INSECURE", "false")
            // Gate A Q3 (staged rollout): enabled for railwayDebug so the
            // remote path can be verified on a device before release builds
            // depend on it. AppModule gates release separately.
            buildConfigField("boolean", "BACKEND_REMOTE_CONFIG_ENABLED", "true")
        }
        create("local") {
            dimension = "backend"
            // Laptop-LAN fallback: reuses the EXISTING override chain so the
            // laptop IP can be re-supplied on demo day WITHOUT touching
            // source code — set BACKEND_BASE_URL in apps/app/.env (or as an
            // environment variable) and rebuild. Default is the Android
            // emulator's alias for the host's localhost.
            //   emulator:  http://10.0.2.2:8000/
            //   device:    http://<LAPTOP_LAN_IP>:8000/
            val backendBaseUrl = envOrDefault("BACKEND_BASE_URL", "http://10.0.2.2:8000/")
            buildConfigField("String", "BACKEND_BASE_URL", "\"$backendBaseUrl\"")
            // Empty allowlist = any host, and plain http is expected: this
            // flavor exists to talk to a laptop on the LAN, whose address is
            // only ever known when the developer runs the build.
            buildConfigField("String", "ALLOWED_BACKEND_HOSTS", "\"\"")
            buildConfigField("boolean", "BACKEND_ALLOWS_INSECURE", "true")
            // Remote configuration is OFF for this flavor by design. A row in
            // the shared Supabase project must never be able to redirect a
            // developer's build away from the laptop they are pointing at.
            buildConfigField("boolean", "BACKEND_REMOTE_CONFIG_ENABLED", "false")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests {
            // The local data layer logs when it refuses to write without a
            // signed-in account (FitQuestOwner), and the JVM tests that exercise
            // those paths run against the stub android.jar, where every method
            // throws "Stub!" by default. Without this the refusal path would
            // crash the test instead of being observable in it — which is
            // exactly the code path the account-scoping tests need to reach.
            // No test asserts on a stub throwing, so nothing else is affected.
            isReturnDefaultValues = true
        }
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)

    // DI and state stack used by the capture feature.
    implementation(libs.koin.android)
    implementation(libs.koin.compose)
    implementation(libs.voyager.screenmodel)
    implementation(libs.voyager.navigator)
    implementation(libs.voyager.tab.navigator)
    implementation(libs.voyager.transitions)
    implementation(libs.voyager.koin)
    implementation(libs.orbit.core)
    implementation(libs.orbit.compose)

    // Sensor/location capture and spatial indexing.
    implementation(libs.google.play.services.location)
    implementation("com.uber:h3-android:4.4.0")
// Note: You can also bump this to "4.4.0" if you want the latest version

    // TODO: Re-enable MapLibre once its Maven repository/version is finalized.

    // Source: https://mvnrepository.com/artifact/org.maplibre.gl/android-sdk
    implementation("org.maplibre.gl:android-sdk:13.0.2")
    // Local persistence for captured hexes.
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Source: https://mvnrepository.com/artifact/com.squareup.retrofit2/retrofit
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    testImplementation(libs.junit)
    // M11: drives real HTTP and real WebSocket handshakes against a local
    // server, so the auth interceptor, the 401 refresh-and-retry and the
    // coaching handshake header are asserted on the wire rather than against a
    // mock of our own code.
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}