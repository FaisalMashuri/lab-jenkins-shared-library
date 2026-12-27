package lab.platform.helm

class HelmPublisher implements Serializable {
    static void publish(def steps, Map config) {
        steps.withEnv([
            "APP_NAME=${config.appName}",
            "HELM_PATH=${config.helmPath}",
            "HELM_TAG=${config.helmTag}",
            "IMAGE_TAG=${config.imageTag}",
            "REGISTRY=${config.registryUrl}"
        ]) {

            steps.sh '''
                set -eu

                test -f "$HELM_PATH/Chart.yaml"

                mkdir -p .platform/charts

                helm lint "$HELM_PATH"

                helm package "$HELM_PATH" \
                    --version "$HELM_TAG" \
                    --app-version "$IMAGE_TAG" \
                    --destination .platform/charts

                helm push \
                    ".platform/charts/${APP_NAME}-${HELM_TAG}.tgz" \
                    "oci://${REGISTRY}/charts"

                echo "Helm chart published successfully"
            '''
        }

        steps.echo(
            "Helm chart: oci://${config.registryUrl}/charts/${config.appName}:${config.helmTag}"
        )
    }
}