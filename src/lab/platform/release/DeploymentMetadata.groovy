package lab.platform.release

class DeploymentMetadata implements Serializable {

    static void generate(
        def steps,
        Map config,
        String digest,
        String helmCommit
    ) {

        def deployedAt = steps.sh(
            script: 'TZ=Asia/Jakarta date +%Y-%m-%dT%H:%M:%S%z',
            returnStdout: true
        ).trim()

        steps.writeFile(
            file: 'deployment.properties',
            text: """\
appName=${config.appName}
environment=${config.environment}
cluster=${config.cluster}
namespace=${config.namespace}
imageTag=${config.imageTag}
imageDigest=${digest}
helmTag=${config.helmTag}
helmRepository=${config.helmRepository}
helmBranch=${config.helmBranch}
helmCommit=${helmCommit}
helmValuesPath=${config.helmValuesPath}
forceDeploy=${config.forceDeploy}
buildNumber=${steps.env.BUILD_NUMBER}
buildUrl=${steps.env.BUILD_URL}
deployedAt=${deployedAt}
"""
        )

        steps.archiveArtifacts(
            artifacts: 'deployment.properties',
            fingerprint: true
        )

        steps.echo('Deployment metadata archived')
    }
}