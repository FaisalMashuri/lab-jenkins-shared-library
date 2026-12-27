package lab.platform.release

class ReleaseMetadata implements Serializable {

    static void generate(
        def steps,
        Map config,
        String commit,
        String image
    ) {

        def imageRef

        steps.withEnv(["APP_IMAGE=${image}"]) {

            imageRef = steps.sh(
                script: '''
                    docker image inspect "$APP_IMAGE" \
                        --format '{{range .RepoDigests}}{{println .}}{{end}}' |
                        grep -F "${APP_IMAGE%:*}@" |
                        head -n 1
                ''',
                returnStdout: true
            ).trim()
        }

        if (!imageRef) {
            steps.error('Unable to resolve pushed image digest')
        }

        steps.writeFile(
            file: 'release.properties',
            text: """\
appName=${config.appName}
environment=${config.environment}
gitBranch=${config.gitBranch}
gitCommit=${commit}
image=${image}
imageRef=${imageRef}
imageTag=${config.imageTag}
dockerfile=${config.dockerfile}
buildNumber=${steps.env.BUILD_NUMBER}
buildUrl=${steps.env.BUILD_URL}
helmTag=${config.helmTag}
helmChart=oci://${config.registryUrl}/charts/${config.appName}
"""
        )

        steps.archiveArtifacts(
            artifacts: 'release.properties',
            fingerprint: true
        )

        steps.echo("Release image: ${imageRef}")
    }
}