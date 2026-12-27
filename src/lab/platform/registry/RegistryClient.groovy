package lab.platform.registry

class RegistryClient implements Serializable {
    static void withRegistry(def steps, Map config, Closure body) {
        def dockerConfig = "${steps.pwd(tmp:true)}/docker-auth"

        steps.withEnv([
            "DOCKER_CONFIG=${dockerConfig}",
            "HELM_REGISTRY_CONFIG=${dockerConfig}/helm-config.json",
            "REGISTRY=${config.registryUrl}"
        ]) {
            try {

                steps.withCredentials([
                    steps.usernamePassword(
                        credentialsId: config.registryCredentialsId,
                        usernameVariable: 'REGISTRY_USERNAME',
                        passwordVariable: 'REGISTRY_PASSWORD'
                    )
                ]) {

                    steps.sh '''
    set +x
    set -eu

    umask 077
    mkdir -p "$DOCKER_CONFIG"

    printf '%s' "$REGISTRY_PASSWORD" |
        docker login "$REGISTRY" \
            --username "$REGISTRY_USERNAME" \
            --password-stdin

    printf '%s' "$REGISTRY_PASSWORD" |
        helm registry login "$REGISTRY" \
            --username "$REGISTRY_USERNAME" \
            --password-stdin
'''
                }

                body()

            } finally {

                steps.sh '''
        set +x

        helm registry logout "$REGISTRY" || true
        docker logout "$REGISTRY" || true

        rm -rf -- "$DOCKER_CONFIG"
    '''
            }
        }
    }
}