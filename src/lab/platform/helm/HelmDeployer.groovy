package lab.platform.helm

class HelmDeployer implements Serializable {

    static void prepare(def steps, Map config) {

        steps.withEnv([
            "APP_NAME=${config.appName}",
            "REGISTRY=${config.registryUrl}",
            "HELM_TAG=${config.helmTag}",
            "HELM_VALUES=${config.helmValuesPath}"
        ]) {

            steps.sh '''
                set -eu

                mkdir -p .platform/charts

                helm pull \
                    "oci://${REGISTRY}/charts/${APP_NAME}" \
                    --version "$HELM_TAG" \
                    --untar \
                    --untardir .platform/charts

                test -f ".platform/charts/$APP_NAME/Chart.yaml"
                test -f ".platform/charts/$APP_NAME/$HELM_VALUES"

                echo "Helm chart prepared successfully"
            '''
        }
    }

    static void validate(
        def steps,
        Map config,
        String digest
    ) {

        steps.withEnv(buildEnvironment(config, digest)) {

            steps.sh '''
                set -eu

                helm lint "$CHART_PATH" \
                    --values "$VALUES_PATH" \
                    --set-string "image.repository=$IMAGE_REPOSITORY" \
                    --set-string "image.tag=$IMAGE_TAG" \
                    --set-string "image.digest=$IMAGE_DIGEST"

                helm template "$APP_NAME" "$CHART_PATH" \
                    --namespace "$NAMESPACE" \
                    --values "$VALUES_PATH" \
                    --set-string "image.repository=$IMAGE_REPOSITORY" \
                    --set-string "image.tag=$IMAGE_TAG" \
                    --set-string "image.digest=$IMAGE_DIGEST" \
                    > /dev/null

                echo "Helm release validation passed"
            '''
        }
    }

    static void deploy(
        def steps,
        Map config,
        String digest
    ) {

        steps.withEnv(buildEnvironment(config, digest)) {

            steps.sh '''
                set -eu

                kubectl get namespace "$NAMESPACE"

                HELM_MAJOR=$(helm version \
                    --template '{{.Version}}' | cut -d. -f1)

                case "$HELM_MAJOR" in
                    v3) ROLLBACK_FLAG=--atomic ;;
                    v4) ROLLBACK_FLAG=--rollback-on-failure ;;
                    *) echo "Unsupported Helm version"; exit 1 ;;
                esac

                helm upgrade --install \
                    "$APP_NAME" \
                    "$CHART_PATH" \
                    --namespace "$NAMESPACE" \
                    --values "$VALUES_PATH" \
                    --set-string "image.repository=$IMAGE_REPOSITORY" \
                    --set-string "image.tag=$IMAGE_TAG" \
                    --set-string "image.digest=$IMAGE_DIGEST" \
                    "$ROLLBACK_FLAG" \
                    --wait \
                    --timeout 5m \
                    --history-max 10

                helm status "$APP_NAME" \
                    --namespace "$NAMESPACE"
            '''
        }
    }

    private static List buildEnvironment(
        Map config,
        String digest
    ) {

        def chartPath =
            ".platform/charts/${config.appName}"

        return [
            "APP_NAME=${config.appName}",
            "NAMESPACE=${config.namespace}",
            "CHART_PATH=${chartPath}",
            "VALUES_PATH=${chartPath}/${config.helmValuesPath}",
            "IMAGE_REPOSITORY=${config.registryUrl}/apps/${config.appName}",
            "IMAGE_TAG=${config.imageTag}",
            "IMAGE_DIGEST=${digest}"
        ]
    }
}