def call(Map config = [:]) {
    node('docker-lab') {

        stage('Initialize Platform') {
            echo 'Lab Delivery Platform V1'
            echo "Application : ${config.appName}"
            echo "Operation   : ${config.operation}"
            echo "Environment : ${config.environment}"
            echo "Dockerfile  : ${config.dockerfile}"
        }

        stage('Resolve Dockerfile') {
            def dockerfilePath =
                "dockerfiles/${config.dockerfile}/Dockerfile"

            def dockerfileContent = libraryResource(dockerfilePath)

            writeFile(
                file: 'Dockerfile',
                text: dockerfileContent
            )

            writeFile(
                file: '.dockerignore',
                text: libraryResource('dockerignore/golang')
            )

            echo "Dockerfile resolved: ${dockerfilePath}"
        }

        stage('Verify Build Configuration') {
            sh '''
                echo "===== DOCKERFILE ====="
                cat Dockerfile

                echo "===== DOCKERIGNORE ====="
                cat .dockerignore

                echo "===== DOCKER ====="
                docker version
            '''
        }
    }
}