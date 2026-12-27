import lab.platform.config.ConfigValidator
import lab.platform.docker.DockerfileResolver

def call(Map config = [:]) {
    node('docker-lab') {

        stage('Initialize Platform') {
            deleteDir()

            echo 'Lab Delivery Platform V1'
            echo "Application : ${config.appName}"
            echo "Operation   : ${config.operation}"
            echo "Environment : ${config.environment}"
            echo "Dockerfile  : ${config.dockerfile}"
        }

        stage('Validate Configuration') {
            ConfigValidator.validate(this, config)
        }

        stage('Resolve Dockerfile') {
           DockerfileResolver.resolve(this, config.dockerfile)
        }

        stage('Verify Build Configuration') {
           sh '''
                set -eu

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