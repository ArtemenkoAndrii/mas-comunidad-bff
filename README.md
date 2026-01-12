# BFF Service

## Prerequisites

- Java / GraalVM (for local development)
- Gradle
- Podman
- Google Cloud SDK (`gcloud`)
- Access to Google Artifact Registry and Cloud Run

---

## Development

### Run in Dev Mode

Run the application in development mode with hot reload enabled.

```bash
./gradlew quarkusDev
```

---

## Build

### Build Native Image

Build a native image using container-based build (Mandrel).

```bash
gradlew clean build -x test -Dquarkus.native.enabled=true -Dquarkus.package.jar.enabled=false -Dquarkus.container-image.build=true -Dquarkus.native.container-build=true -Dquarkus.native.container-runtime=podman -Dquarkus.native.builder-image=quay.io/quarkus/ubi9-quarkus-mandrel-builder-image:jdk-25
```

---

## Run

### Run Native Image in Podman

Run the built native container locally with port mapping and Google credentials.

```bash
podman run --rm -it -p 8080:8080 -v "C:/repo/Mas/mas-comunidad/bff/mas-home-4ca72ce3b144.json:/etc/creds/key.json:ro"  -e GOOGLE_APPLICATION_CREDENTIALS=/etc/creds/key.json adc1e7c6b786
```

---

## Container Registry

### Tag Image and Push to Google Artifact Registry

Tag the local image and push it to Google Artifact Registry.

```bash
podman tag localhost/andriiartemenko/bff:1.0.0-SNAPSHOT europe-west1-docker.pkg.dev/mas-home/bff/bff:1.0.0
gcloud auth print-access-token | podman login -u oauth2accesstoken --password-stdin https://europe-west1-docker.pkg.dev
podman push europe-west1-docker.pkg.dev/mas-home/bff/bff:1.0.0
```

---

## Deployment

### Deploy to Google Cloud Run

Deploy the service to Google Cloud Run (managed platform).

```bash
gcloud run deploy bff --image=europe-west1-docker.pkg.dev/mas-home/bff/bff:1.0.0 --region=europe-west1 --platform=managed
```

### Clean up

```bash
gcloud artifacts docker images list europe-west1-docker.pkg.dev/mas-home/bff/bff
gcloud artifacts docker images delete europe-west1-docker.pkg.dev/mas-home/bff/bff@sha256:f3aeee492ffd2180c0f31a333f25146703dcb2c9a4d5ca45f23926912a5bdfc7 --delete-tags
```
---

## Notes

- Make sure you have access to the `mas-home` project
- The image version (`1.0.0`) should follow your release strategy
- Credentials are mounted read-only and must not be committed to the repository
