package lab.platform.docker

class ImageBuilder implements Serializable {

    static void validateDependencies(def steps) {

        steps.sh '''
            set -eu

            test -f go.mod
            test -f go.sum
            test -f vendor/modules.txt

            echo "Go module validation passed"
            echo "Vendor dependencies available"
        '''
    }

    static void build(def steps, String image) {

        steps.withEnv(["APP_IMAGE=${image}"]) {

            steps.sh '''
                set -eu

                docker build \
                    --pull \
                    --network=none \
                    --progress=plain \
                    --tag "$APP_IMAGE" \
                    .
            '''
        }

        steps.echo("Image built: ${image}")
    }

    static void push(def steps, String image) {

        steps.withEnv(["APP_IMAGE=${image}"]) {

            steps.sh '''
                set -eu

                docker push "$APP_IMAGE"
            '''
        }

        steps.echo("Image pushed: ${image}")
    }
}