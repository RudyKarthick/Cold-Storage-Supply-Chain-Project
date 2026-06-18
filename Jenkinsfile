pipeline {
    agent any

    options {
        timestamps()
        buildDiscarder(logRotator(numToKeepStr: '20'))
    }

    parameters {
        choice(
            name: 'SERVICE',
            choices: [
                'console-bff',
                'all',
                'agent-service',
                'api-gateway',
                'audit-service',
                'device-registry-service',
                'feature-service',
                'knowledge-service',
                'mqtt-kafka-bridge',
                'notification-service',
                'ontology-service',
                'risk-service',
                'rul-service',
                'telemetry-ingestion-service',
                'tms-integration-service'
            ],
            description: 'Service to verify and build, or all services.'
        )
    }

    environment {
        JAVA_HOME = '/opt/java/openjdk'
        PATH = '/opt/java/openjdk/bin:/opt/maven/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin'
        MAVEN_OPTS = '-Xmx1200m'
        DOCKER_BUILDKIT = '1'
        TESTCONTAINERS_HOST_OVERRIDE = 'host.docker.internal'
        TESTCONTAINERS_RYUK_DISABLED = 'true'
    }

    stages {
        stage('Toolchain') {
            steps {
                sh '''
                    set -eu
                    java -version
                    mvn -version
                    docker version
                '''
            }
        }

        stage('Verify and Build') {
            steps {
                script {
                    def javaServices = [
                        'agent-service',
                        'api-gateway',
                        'audit-service',
                        'console-bff',
                        'device-registry-service',
                        'feature-service',
                        'knowledge-service',
                        'mqtt-kafka-bridge',
                        'notification-service',
                        'ontology-service',
                        'risk-service',
                        'telemetry-ingestion-service',
                        'tms-integration-service'
                    ]
                    def dockerOnlyServices = ['rul-service']
                    def services = javaServices + dockerOnlyServices
                    def selected = params.SERVICE == 'all' ? services : [params.SERVICE]

                    selected.each { service ->
                        if (javaServices.contains(service)) {
                            stage("Verify ${service}") {
                                sh """
                                    set -eu
                                    mvn -pl ${service} -am clean verify
                                    reports=\$(find ${service}/target/surefire-reports ${service}/target/failsafe-reports \\
                                        -name '*.txt' -type f 2>/dev/null || true)
                                    if [ -z "\$reports" ]; then
                                        echo "ERROR: no Surefire/Failsafe text reports found for ${service}"
                                        exit 1
                                    fi
                                    if grep -Eh 'Skipped: [1-9][0-9]*' \$reports; then
                                        echo "ERROR: ${service} has skipped tests"
                                        exit 1
                                    fi
                                    echo "OK: ${service} has no skipped tests"
                                """
                                junit allowEmptyResults: true, testResults: "${service}/target/surefire-reports/*.xml,${service}/target/failsafe-reports/*.xml"
                            }
                        } else {
                            stage("Verify ${service}") {
                                echo "${service} is not a Maven module in this repo; Java CI will Docker-build it only."
                            }
                        }

                        stage("Docker Build ${service}") {
                            sh """
                                set -eu
                                test -f ${service}/Dockerfile
                                docker build -t cco-${service}:ci -f ${service}/Dockerfile ${service}
                            """
                        }
                    }
                }
            }
        }
    }
}
