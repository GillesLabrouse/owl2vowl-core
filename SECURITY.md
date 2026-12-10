# Security maintenance

Report vulnerabilities through GitHub's private vulnerability reporting for
this repository when available. Otherwise open an issue without exploit details
or sensitive ontology data so that a private reporting channel can be arranged.

The maintained line is 1.1.x. CI scans resolved dependencies with OSV and Trivy
without suppressions. Consumers must scan their final packaged application too;
these checks cannot guarantee the absence of unknown vulnerabilities.

The workflow runs on pushes, pull requests, manual dispatch and Mondays at
06:17 UTC on the default branch. Each Java test job publishes its JUnit reports
and test counts. The security job checks that Trivy identifies the correct
package and version in every runtime JAR and uploads its JSON reports. A missing
JAR, incomplete scan or HIGH, CRITICAL or UNKNOWN finding fails the job.

Maintenance is provided by the repository owner on a best-effort basis, without
a guaranteed response time. Dependency and Java/OWLAPI changes require passing
conversion tests before a release. Published tags must not be moved or reused.
Release artifacts include SHA-256 checksums and sources.
