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

                # A chart may ship only per-environment values files and no
                # values.yaml, so lint it once with each of them.
                for values in "$HELM_PATH"/values*.yaml; do
                    if [ -f "$values" ]; then
                        helm lint "$HELM_PATH" --values "$values"
                    else
                        helm lint "$HELM_PATH"
                    fi
                done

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