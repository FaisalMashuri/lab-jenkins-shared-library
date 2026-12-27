import lab.platform.config.ConfigValidator
import lab.platform.scm.GitCheckout
import lab.platform.docker.DockerfileResolver
import lab.platform.docker.ImageBuilder
import lab.platform.registry.RegistryClient
import lab.platform.registry.ImageResolver
import lab.platform.release.ReleaseMetadata
import lab.platform.release.DeploymentMetadata
import lab.platform.helm.HelmPublisher
import lab.platform.helm.HelmDeployer
import lab.platform.policy.DeploymentPolicy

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

            stage('Initialize Platform') {

                deleteDir()

                echo 'Lab Delivery Platform V1'
                echo "Application : ${config.appName}"
                echo "Operation   : ${config.operation}"
                echo "Environment : ${config.environment}"
                echo "Image Tag   : ${config.imageTag ?: '(commit hash)'}"
                echo "Helm Tag    : ${config.helmTag ?: '(commit hash)'}"
            }

            stage('Validate Configuration') {
                ConfigValidator.validate(this, config)
            }

            switch (config.operation) {

                case 'build':
                    executeBuild(config)
                    break

                case 'apply':
                    executeApply(config)
                    break

                default:
                    error("Unsupported operation: ${config.operation}")
            }
        }
    }
}

def executeBuild(Map config) {

    def commit
    def image

    stage('Checkout Application') {

        commit = GitCheckout.checkout(this, config)

        if (!config.imageTag?.toString()?.trim()) {
            config.imageTag = commit.substring(0, 8)
        }

        if (!config.helmTag?.toString()?.trim()) {
            // A bare hash is not SemVer; the "g" keeps an all-digit hash valid too.
            config.helmTag = "0.0.0-g${commit.substring(0, 8)}"
        }

        image = "${config.registryUrl}/apps/${config.appName}:${config.imageTag}"

        echo "Target image: ${image}"
        echo "Helm chart version: ${config.helmTag}"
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

def executeApply(Map config) {

    def digest

    stage('Validate Deployment Policy') {

        DeploymentPolicy.validate(this, config)
    }

    RegistryClient.withRegistry(this, config) {

        stage('Resolve Image') {

            digest = ImageResolver.resolve(this, config)
        }

        stage('Pull Helm Chart') {

            HelmDeployer.prepare(this, config)
        }
    }

    stage('Validate Helm Release') {

        HelmDeployer.validate(this, config, digest)
    }

    withCredentials([
        file(
            credentialsId: config.kubeconfigCredentialsId,
            variable: 'KUBECONFIG'
        )
    ]) {

        stage('Apply Helm Release') {

            DeploymentPolicy.validate(this, config)

            HelmDeployer.deploy(this, config, digest)
        }
    }

    stage('Deployment Metadata') {

        DeploymentMetadata.generate(
            this,
            config,
            digest
        )
    }

    echo 'Deployment completed successfully'
}