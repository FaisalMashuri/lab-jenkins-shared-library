package lab.platform.config

class ConfigValidator implements Serializable {

    static void validate(def steps, Map config) {

        def commonFields = [
            'appName',
            'operation',
            'environment',
            'registryUrl',
            'registryCredentialsId'
        ]

        validateRequired(steps, config, commonFields)

        if (!(config.operation in ['build', 'apply'])) {
            steps.error("Unsupported operation: ${config.operation}")
        }

        if (!(config.environment in [
            'development',
            'staging',
            'production'
        ])) {
            steps.error("Unsupported environment: ${config.environment}")
        }

        if (!(config.appName ==~ /^[a-z0-9]+(-[a-z0-9]+)*$/)) {
            steps.error('Invalid application name')
        }

        // Optional for build (defaults to the commit hash), required for apply.
        if (config.imageTag?.toString()?.trim() &&
            !(config.imageTag ==~ /^[a-zA-Z0-9_][a-zA-Z0-9_.-]{0,127}$/)) {
            steps.error('Invalid image tag')
        }

        // SemVer, as Helm requires. Optional for build, required for apply.
        if (config.helmTag?.toString()?.trim() &&
            !(config.helmTag ==~ /^[0-9]+\.[0-9]+\.[0-9]+(-[0-9A-Za-z-]+(\.[0-9A-Za-z-]+)*)?$/)) {
            steps.error('Invalid Helm tag')
        }

        if (config.registryUrl != 'registry.lab.internal:5000') {
            steps.error('Unsupported registry')
        }

        if (config.operation == 'build') {
            validateBuild(steps, config)
        }

        if (config.operation == 'apply') {
            validateApply(steps, config)
        }

        steps.echo('Configuration validation passed')
    }

    private static void validateBuild(def steps, Map config) {

        validateRequired(steps, config, [
            'gitRepository',
            'gitBranch',
            'gitCredentialsId',
            'dockerfile',
            'helmPath'
        ])

        def allowedDockerfiles = [
            'golang/debian/standard-1.26',
            'golang/debian/non-kerberos-1.26'
        ]

        if (!(config.dockerfile in allowedDockerfiles)) {
            steps.error("Unsupported Dockerfile: ${config.dockerfile}")
        }
    }

    private static void validateApply(def steps, Map config) {

        validateRequired(steps, config, [
            'imageTag',
            'helmTag',
            'cluster',
            'namespace',
            'kubeconfigCredentialsId',
            'helmValuesPath'
        ])

        if (config.namespace != config.environment) {
            steps.error('Namespace must match environment')
        }

        if (!(config.forceDeploy instanceof Boolean)) {
            steps.error('forceDeploy must be Boolean')
        }

        if (!(config.helmValuesPath ==~ /^[a-zA-Z0-9_-]+(\.[a-zA-Z0-9_-]+)*\.yaml$/)) {
            steps.error('Invalid Helm values filename')
        }

        if (config.cluster != 'infra-lab') {
            steps.error('Unsupported cluster')
        }

        if (config.kubeconfigCredentialsId !=
            "k8s-${config.environment}-kubeconfig") {
            steps.error('Kubeconfig must match environment')
        }
    }

    private static void validateRequired(
        def steps,
        Map config,
        List fields
    ) {

        fields.each { field ->

            if (!config[field]?.toString()?.trim()) {
                steps.error("Missing required parameter: ${field}")
            }
        }
    }
}