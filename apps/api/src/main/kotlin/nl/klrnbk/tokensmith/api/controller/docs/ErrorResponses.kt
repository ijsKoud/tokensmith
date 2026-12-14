package nl.klrnbk.tokensmith.api.controller.docs

import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import org.springframework.http.ProblemDetail

// The error answers of the API, for Swagger. The texts are the ones the services throw.

private const val PROBLEM = "application/problem+json"

@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@ApiResponse(
    responseCode = "401",
    description = "No valid bearer token",
    content = [
        Content(
            mediaType = PROBLEM,
            schema = Schema(implementation = ProblemDetail::class),
            examples = [
                ExampleObject(
                    name = "no token",
                    value = """{"title": "Unauthorized", "status": 401, "detail": "A valid bearer token is required.", "instance": "/v1/apps"}""",
                ),
            ],
        ),
    ],
)
annotation class UnauthorizedResponse

@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@ApiResponse(
    responseCode = "500",
    description = "Something broke, for example Authentik being unreachable",
    content = [
        Content(
            mediaType = PROBLEM,
            schema = Schema(implementation = ProblemDetail::class),
            examples = [
                ExampleObject(
                    name = "unexpected",
                    value = """{"title": "Internal Server Error", "status": 500, "detail": "An unexpected error occurred.", "instance": "/v1/apps"}""",
                ),
            ],
        ),
    ],
)
annotation class InternalErrorResponse

@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@ApiResponse(
    responseCode = "404",
    description = "The application does not exist, is not opted in, or is not yours",
    content = [
        Content(
            mediaType = PROBLEM,
            schema = Schema(implementation = ProblemDetail::class),
            examples = [
                ExampleObject(
                    name = "no such application",
                    value = """{"title": "Not Found", "status": 404, "detail": "No such application", "instance": "/v1/apps/argo-cd/history"}""",
                ),
            ],
        ),
    ],
)
annotation class AppNotFoundResponse

@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@ApiResponse(
    responseCode = "400",
    description = "This application cannot give you a machine token",
    content = [
        Content(
            mediaType = PROBLEM,
            schema = Schema(implementation = ProblemDetail::class),
            examples = [
                ExampleObject(
                    name = "public client",
                    value = """{"title": "Bad Request", "status": 400, "detail": "A public client has no secret, so it has no M2M token", "instance": "/v1/apps/argo-cd/tokens/m2m"}""",
                ),
                ExampleObject(
                    name = "no provider",
                    value = """{"title": "Bad Request", "status": 400, "detail": "This application has no OAuth2 provider", "instance": "/v1/apps/argo-cd/tokens/m2m"}""",
                ),
                ExampleObject(
                    name = "secret hidden",
                    value = """{"title": "Bad Request", "status": 400, "detail": "The tokensmith service account needs change permission on this provider to read its secret", "instance": "/v1/apps/argo-cd/tokens/m2m"}""",
                ),
            ],
        ),
    ],
)
annotation class MachineTokenRejectedResponse

@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@ApiResponse(
    responseCode = "400",
    description = "This application cannot give you a user token",
    content = [
        Content(
            mediaType = PROBLEM,
            schema = Schema(implementation = ProblemDetail::class),
            examples = [
                ExampleObject(
                    name = "no provider",
                    value = """{"title": "Bad Request", "status": 400, "detail": "This application has no OAuth2 provider", "instance": "/v1/apps/argo-cd/tokens/user"}""",
                ),
            ],
        ),
    ],
)
annotation class UserTokenRejectedResponse

@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@ApiResponse(
    responseCode = "502",
    description = "Authentik refused the token request",
    content = [
        Content(
            mediaType = PROBLEM,
            schema = Schema(implementation = ProblemDetail::class),
            examples = [
                ExampleObject(
                    name = "grant not enabled",
                    value = """{"title": "Bad Gateway", "status": 502, "detail": "Authentik refused: {\\"error\\": \\"invalid_grant\\"}", "instance": "/v1/apps/argo-cd/tokens/m2m"}""",
                ),
            ],
        ),
    ],
)
annotation class AuthentikRefusedResponse

@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@ApiResponse(
    responseCode = "400",
    description = "The state is unknown, used or older than 10 minutes",
    content = [
        Content(
            mediaType = PROBLEM,
            schema = Schema(implementation = ProblemDetail::class),
            examples = [
                ExampleObject(
                    name = "expired login",
                    value = """{"title": "Bad Request", "status": 400, "detail": "Unknown or expired login", "instance": "/v1/callback"}""",
                ),
            ],
        ),
    ],
)
annotation class LoginExpiredResponse

@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@ApiResponse(
    responseCode = "404",
    description = "The code is unknown, used, expired or someone else's",
    content = [
        Content(
            mediaType = PROBLEM,
            schema = Schema(implementation = ProblemDetail::class),
            examples = [
                ExampleObject(
                    name = "unknown code",
                    value = """{"title": "Not Found", "status": 404, "detail": "Unknown or expired code", "instance": "/v1/tokens/claim"}""",
                ),
            ],
        ),
    ],
)
annotation class CodeNotFoundResponse

@Target(AnnotationTarget.FUNCTION, AnnotationTarget.CLASS)
@Retention(AnnotationRetention.RUNTIME)
@ApiResponse(
    responseCode = "400",
    description = "The text is not a signed JWT",
    content = [
        Content(
            mediaType = PROBLEM,
            schema = Schema(implementation = ProblemDetail::class),
            examples = [
                ExampleObject(
                    name = "not a JWT",
                    value = """{"title": "Bad Request", "status": 400, "detail": "Not a signed JWT", "instance": "/v1/inspect"}""",
                ),
            ],
        ),
    ],
)
annotation class NotAJwtResponse
