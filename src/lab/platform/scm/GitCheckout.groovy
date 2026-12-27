package lab.platform.scm

class GitCheckout implements Serializable {
    static String checkout(def steps, Map config) {
        steps.git(
            url: config.gitRepository,
            branch: config.gitBranch,
            credentialsId: config.gitCredentialsId,
            changelog: true,
            poll: false
        )

        def commit = steps.sh(
            script: 'git rev-parse HEAD',
            returnStdout: true
        ).trim()

        steps.echo("Git branch : ${config.gitBranch}")
        steps.echo("Git commit : ${commit}")
        
        return commit
    }
}