package lab.platform.helm

class HelmValuesResolver implements Serializable {

    static String resolve(def steps, Map config) {

        def commit

        steps.dir('.platform/helm-values') {

            steps.deleteDir()

            steps.checkout([
                $class: 'GitSCM',

                branches: [
                    [name: config.helmBranch]
                ],

                userRemoteConfigs: [
                    [
                        url: config.helmRepository,
                        credentialsId: config.helmCredentialsId
                    ]
                ]
            ])

            if (!steps.fileExists(config.helmValuesPath)) {

                steps.error(
                    "Helm values not found: ${config.helmValuesPath}"
                )
            }

            commit = steps.sh(
                script: 'git rev-parse HEAD',
                returnStdout: true
            ).trim()

            steps.echo("Helm repository : ${config.helmRepository}")
            steps.echo("Helm branch     : ${config.helmBranch}")
            steps.echo("Helm commit     : ${commit}")
            steps.echo("Helm values     : ${config.helmValuesPath}")
        }

        return commit
    }
}
