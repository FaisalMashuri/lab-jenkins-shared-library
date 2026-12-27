import lab.platform.config.ConfigValidator
import lab.platform.scm.GitCheckout
import lab.platform.docker.DockerfileResolver
import lab.platform.docker.ImageBuilder
import lab.platform.registry.RegistryClient
import lab.platform.release.ReleaseMetadata
import lab.platform.helm.HelmPublisher

def call(Map config = [:]) {

    config = [
        registryUrl: 'registry.lab.internal:5000',
        deployWindowStart: '22:00',
        deployWindowEnd: '04:00',
        deployTimezone: 'Asia/Jakarta',

        forceDeploy: false,
        forceDeployReason: ''
    ] + config

    node('docker-lab') {

        timeout(time: 30, unit: 'MINUTES') {

            def commit
            def image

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

                image = "${config.registryUrl}/apps/${config.appName}:${config.imageTag}"

                echo "Target image: ${image}"
            }

            stage('Checkout Application') {

                commit = GitCheckout.checkout(this, config)
            }

            stage('Resolve Dockerfile') {

                DockerfileResolver.resolve(
                    this,
                    config.dockerfile
                )
            }

            stage('Validate Dependencies') {

                ImageBuilder.validateDependencies(this)
            }

            RegistryClient.withRegistry(this, config) {

                stage('Build Image') {

                    ImageBuilder.build(this, image)
                }

                stage('Push Image') {

                    ImageBuilder.push(this, image)
                }

                stage('Publish Helm Chart') {

                    HelmPublisher.publish(this, config)
                }

                stage('Release Metadata') {

                    ReleaseMetadata.generate(
                        this,
                        config,
                        commit,
                        image
                    )
                }
            }

            echo 'Build completed successfully'
        }
    }
}