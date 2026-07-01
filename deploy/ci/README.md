# Local Jenkins CI

This Jenkins setup is for local, on-demand CI only. Start it when you want to
run service verification, then stop it when finished. Do not run it as part of
the application stack.

Jenkins is intentionally separate from `deploy/docker-compose.yml` so it does
not compete with the app stack unless you explicitly start it.

## Fast No-Docker Checks

For local validation before starting Jenkins or Docker, run the repository fast lane:

```bash
./scripts/test-fast.sh
```

That script runs Maven unit tests, console-bff contract tests through Maven, RUL pytest, replay
unit/regression tests, simulator unit tests, console Vitest component tests, and the console
TypeScript/Vite build without Docker or Testcontainers. It is not a substitute for the
Jenkins/Docker workflow below, which still covers Docker image builds and Docker/Testcontainers
verification.

## V2 Local Smoke Test

For a release-style local smoke pass that still avoids Docker, run:

```bash
./scripts/smoke-v2-local.sh
```

That script runs `scripts/test-fast.sh`, a replay dry-run of `temp-excursion-basic`, a simulator
temperature-excursion dry-run, and a simulator-fixture-to-replay dry-run. It does not publish to
MQTT, start backend services, require Keycloak, or run Docker/Testcontainers. Record results with
`docs/V2_SMOKE_TEST_REPORT.md` and keep Docker verification status separate.

## V2 Local Benchmark Report

For approximate local no-Docker workflow timings, run:

```bash
./scripts/benchmark-v2-local.sh
```

The benchmark script times the fast lane, the local smoke workflow, replay dry-run, simulator
dry-run, simulator JSON generation, and the console production build. It writes
`docs/V2_PERFORMANCE_REPORT.md`. Treat these numbers as local developer workflow evidence only, not
production performance or Docker/Testcontainers performance.

## V2 Release Validation

Use the release checklist before tagging a V2 release candidate:

```text
docs/V2_RELEASE_CHECKLIST.md
```

Docker/Testcontainers verification remains separate and should stay marked `NOT YET RUN` until it is
actually executed. The Docker plan is:

```text
docs/V2_DOCKER_VERIFICATION_PLAN.md
```

Do not claim full-stack validation for `v2.0` unless Docker image build, stack startup, `mvn verify`,
applicable smoke checks, and log review have completed.

## Start Jenkins

From the repository root:

```bash
docker compose -f deploy/ci/docker-compose.ci.yml up -d
```

Open:

```text
http://localhost:8090
```

The first startup installs the Docker CLI and downloads Apache Maven 3.9.9 into
a small persistent `jenkins_tools` volume, so it can take a few minutes. Jenkins
and Maven both run on the image's JDK 21.

## Get the Initial Admin Password

```bash
docker compose -f deploy/ci/docker-compose.ci.yml exec jenkins \
  cat /var/jenkins_home/secrets/initialAdminPassword
```

Paste that value into the Jenkins unlock screen.

## Minimal Plugins

Install the suggested plugins, or at minimum:

- Pipeline
- Git
- Docker Pipeline

This repo's `Jenkinsfile` uses a plain declarative pipeline and shell commands.
The Docker Pipeline plugin is still useful for local Docker/Jenkins workflows.

## Create the Pipeline Job

1. Click **New Item**.
2. Name it `cold-chain-optimizer-ci`.
3. Select **Pipeline**.
4. Under **Pipeline**, choose **Pipeline script from SCM**.
5. SCM: **Git**.
6. Repository URL:
   - If this repo is local only and is a Git checkout, use the mounted path
     visible inside Jenkins:
     `/workspace/cold-chain-optimizer`
   - If you pushed it to GitHub, use the Git URL.
7. Script Path: `Jenkinsfile`.
8. Save.

If Jenkins says the local path is not a Git repository, either initialize this
folder as a Git repo or push it to GitHub and point the job at the Git URL.

For a local-only checkout, initialize the repository before creating/running
the Jenkins job:

```bash
cd "/Users/rudykarthick/Downloads/Cold Storage Supply Chain Project"
git init
git add .
git commit -m "Initial local CI snapshot"
```

Then use this Jenkins Repository URL:

```text
/workspace/cold-chain-optimizer
```

Set the branch specifier to:

```text
*/master
```

If your local Git branch is `main`, use `*/main` instead.

The CI compose file enables Jenkins' local Git checkout flag:

```text
-Dhudson.plugins.git.GitSCM.ALLOW_LOCAL_CHECKOUT=true
```

That is intentional for this local-only setup because the job reads from the
mounted `/workspace/cold-chain-optimizer` directory. Do not use that setting for
a shared Jenkins instance.

## Run One Service

Click **Build with Parameters** and set:

```text
SERVICE=console-bff
```

The pipeline runs:

```bash
mvn -pl console-bff -am clean verify
docker build -t cco-console-bff:ci -f console-bff/Dockerfile console-bff
```

It fails the build if Maven verification fails or if Surefire/Failsafe reports
any skipped tests.

## Run All Java Services

Click **Build with Parameters** and set:

```text
SERVICE=all
```

This verifies and builds the service modules with Dockerfiles.

These 13 Java/Maven services run `mvn -pl <service> -am clean verify` before
their Docker image is built:

- `agent-service`
- `api-gateway`
- `audit-service`
- `console-bff`
- `device-registry-service`
- `feature-service`
- `knowledge-service`
- `mqtt-kafka-bridge`
- `notification-service`
- `ontology-service`
- `risk-service`
- `telemetry-ingestion-service`
- `tms-integration-service`

`rul-service` is a Python service in this repo, not a Maven module, so this
Java-focused Jenkinsfile Docker-builds it but does not run `mvn verify` for it.

The shared libraries `libs/cco-common` and `libs/cco-events` are built as needed
through Maven `-am`.

## Testcontainers in Jenkins

The Jenkinsfile sets:

```text
TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal
TESTCONTAINERS_RYUK_DISABLED=true
```

This is intentional for the local Jenkins container using the host Docker
socket. On Docker Desktop, Testcontainers' Ryuk cleanup sidecar can fail to
connect back into the Jenkins container through the socket-mounted Docker host.
Disabling Ryuk avoids that local CI failure. Testcontainers still stops normal
test containers when tests complete, but if a Jenkins build is killed abruptly
you may need to prune leftover test containers manually.

## Stop Jenkins

Stop Jenkins when you are done so it frees memory:

```bash
docker compose -f deploy/ci/docker-compose.ci.yml down
```

Keep the persistent Jenkins configuration and jobs:

```bash
docker compose -f deploy/ci/docker-compose.ci.yml down
```

Delete Jenkins configuration and jobs too:

```bash
docker compose -f deploy/ci/docker-compose.ci.yml down -v
```

## Security and Resource Notes

This setup mounts the host Docker socket into Jenkins. That lets Jenkins build
Docker images, but it effectively grants Jenkins root-equivalent control over
the host Docker daemon. This is acceptable for local learning/dev CI, but not
for shared or production Jenkins.

Jenkins and the full app stack are heavy together on a 16 GB Mac. Start Jenkins
only when you want to run CI, and stop it afterwards.

This CI does not deploy anything. It only runs `mvn verify` and Docker image
builds.
