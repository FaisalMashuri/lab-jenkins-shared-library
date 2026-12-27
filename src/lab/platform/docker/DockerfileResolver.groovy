package lab.platform.docker

class DockerfileResolver implements Serializable {
    static void resolve(def steps, String profile) {
        def resourcePath = "dockerfiles/${profile}/Dockerfile"

        steps.writeFile(
            file: 'Dockerfile',
            text: steps.libraryResource(resourcePath)
        )

        steps.writeFile(
            file: '.dockerignore',
            text: steps.libraryResource('dockerignore/golang')
        )

        steps.echo("Dockerfile resolved: ${resourcePath}")
    }
}