package lab.platform.policy

class DeploymentPolicy implements Serializable {

    static void validate(def steps, Map config) {

        // Only applicable to production deployment
        if (config.operation != 'apply' ||
            config.environment != 'production') {
            return
        }

        def start = config.deployWindowStart
        def end = config.deployWindowEnd
        def timezone = config.deployTimezone

        def timePattern = /^([01][0-9]|2[0-3]):[0-5][0-9]$/

        if (!(start ==~ timePattern) ||
            !(end ==~ timePattern) ||
            start == end) {

            steps.error('Invalid production deployment window')
        }

        if (!(config.forceDeploy instanceof Boolean)) {
            steps.error('forceDeploy must be a Boolean')
        }

        def currentTime

        steps.withEnv(["TZ=${timezone}"]) {

            currentTime = steps.sh(
                script: 'date +%H:%M',
                returnStdout: true
            ).trim()
        }

        boolean insideWindow = start < end
            ? currentTime >= start && currentTime < end
            : currentTime >= start || currentTime < end

        steps.echo("================================")
        steps.echo("Production Deployment Policy")
        steps.echo("================================")
        steps.echo("Current Time : ${currentTime}")
        steps.echo("Window Start : ${start}")
        steps.echo("Window End   : ${end}")
        steps.echo("Timezone     : ${timezone}")
        steps.echo("Force Deploy : ${config.forceDeploy}")
        steps.echo("================================")

        if (config.forceDeploy == true) {

            if (!config.forceDeployReason?.trim()) {
                steps.error('forceDeployReason is required')
            }

            steps.echo('WARNING: FORCE DEPLOYMENT ENABLED')
            steps.echo("Reason: ${config.forceDeployReason}")

            return
        }

        if (!insideWindow) {

            steps.error(
                "Deployment blocked: current time ${currentTime} " +
                "is outside production window ${start} - ${end}"
            )
        }

        steps.echo('Deployment window validation passed')
    }
}