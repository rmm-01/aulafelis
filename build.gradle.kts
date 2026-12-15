plugins {
    alias(libs.plugins.android.application) apply false
    // Declarados aquí aunque solo los use `:shared`: AGP 9 ya trae Kotlin en el classpath.
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
}
