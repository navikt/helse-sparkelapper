plugins {
    id("no.nav.sykepenger.deployable")
}

sykepengerDeployable {
    mainClass = "no.nav.helse.sparkel.skjermetendret.AppKt"
    imageName = "helse-sparkelapper-skjermet-endret"
}

dependencies {
    implementation(project(":felles"))
    implementation(libs.tbd.libs.kafka)
    implementation(libs.sykepenger.libs.logging)
    implementation(libs.sykepenger.libs.record.consumer)

    testImplementation(libs.rapids.and.rivers.test)
    testImplementation(libs.sykepenger.libs.testing)
}
