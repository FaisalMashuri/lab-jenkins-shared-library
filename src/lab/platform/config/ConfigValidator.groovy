package lab.platform.config

class ConfigValidator implements Serializable {

    static void validate(def steps, Map config) {

        def requiredFields = [
            'appName',
            'operation',
            'environment',
            'gitRepository',
            'gitBranch',
            'gitCredentialsId',
            'registryCredentialsId',
            'imageTag',
            'dockerfile',
            'helmTag',
            'helmPath'  
        ]

        requiredFields.each { field ->
            if (!config[field]?.toString()?.trim()) {
                steps.error("Missing required parameter: ${field}")
            }
        }

        def allowedOperations = ['build']

        def allowedEnvironments = [
            'development',
            'staging',
            'production'
        ]

        def allowedDockerfiles = [
            'golang/debian/standard-1.26',
            'golang/debian/non-kerberos-1.26'
        ]

        if (!allowedOperations.contains(config.operation)) {
            steps.error("Unsupported operation: ${config.operation}")
        }

        if (!allowedEnvironments.contains(config.environment)) {
            steps.error("Unsupported environment: ${config.environment}")
        }

        if (!allowedDockerfiles.contains(config.dockerfile)) {
            steps.error("Unsupported Dockerfile: ${config.dockerfile}")
        }

        if (!(config.appName ==~ /^[a-z0-9]+(-[a-z0-9]+)*$/)) {
            steps.error("Invalid application name: ${config.appName}")
        }

        if (!(config.imageTag ==~ /^[a-zA-Z0-9_][a-zA-Z0-9_.-]{0,127}$/)) {
            steps.error("Invalid image tag")
        }

        if (!(config.helmTag ==~ /^[0-9]+\.[0-9]+\.[0-9]+$/)) {
            steps.error(
                "Invalid helmTag: ${config.helmTag}. Expected format: 1.0.0"
            )
        }

        steps.echo('Configuration validation passed')
    }
}