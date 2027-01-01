# US-000130 — Notes

## Design
- `McpSession.registerAgent` now returns the set of accepted grants instead of a boolean, so `McpStartup` can judge the required grants (`fs:rw`, `https:r`, `userinfo:r`) apart from Maven: `GRANTED` when all required grants are accepted, whatever happened to `process:e:mvn`; a denied Maven grant is logged at INFO.
- New `RegistrationStatus.MAVEN_UNSUPPORTED`: the registration failed, Maven was requested and the error message contains `process:e:mvn`. `MainAppController` shows the registration-failed warning "Viber is connected to <server>, but registration failed: The server does not support mvn" and logs the server's error. Viber stays connected; it does not retry without the grant.
- A failure naming `process:e:mvn` when Maven was not requested stays `FAILED` with the server's reason.

## Open point
Recognising an unsupported grant relies on the server's error naming it; not yet checked against a server without Maven support.

## Tests
`McpStartupTest` (5 new: Maven denied alone is granted, another denial is denied, unsupported, other failure, failure naming Maven when not requested) and `MainAppControllerTest.startup_reports_a_server_that_does_not_support_maven_builds`. The controller wiring was written before its UI test.
