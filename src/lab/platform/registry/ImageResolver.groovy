package lab.platform.registry

class ImageResolver implements Serializable {

    static String resolve(def steps, Map config) {

        def repository =
            "${config.registryUrl}/apps/${config.appName}"

        def image = "${repository}:${config.imageTag}"

        def digest

        steps.withEnv(["APP_IMAGE=${image}"]) {

            digest = steps.sh(
                script: '''
                    set -eu

                    docker buildx imagetools inspect \
                        "$APP_IMAGE" \
                        --format '{{.Manifest.Digest}}'
                ''',
                returnStdout: true
            ).trim()
        }

        if (!(digest ==~ /^sha256:[a-f0-9]{64}$/)) {
            steps.error('Unable to resolve image digest')
        }

        steps.echo("Selected image : ${image}")
        steps.echo("Image digest   : ${digest}")

        return digest
    }
}