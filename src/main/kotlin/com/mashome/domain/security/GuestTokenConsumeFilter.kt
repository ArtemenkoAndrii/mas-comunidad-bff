package com.mashome.domain.security

import io.vertx.ext.web.RoutingContext
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.event.Observes
import jakarta.inject.Inject

/**
 * Guest token is stored in cookies so that subsequent authorization can be performed using cookies.
 */
@ApplicationScoped
class GuestTokenConsumeFilter {
    fun handle(ctx: RoutingContext) {
        val path = ctx.request().path()
        if (path.startsWith("/q/")) {
            ctx.next()
            return
        }

        val token = ctx.request().getParam(GUEST_PARAM_NAME)
            ?: return ctx.next()

        val hasCookie = ctx.request().cookies().any { it.name == SESSION_COOKIE_NAME }

        if (!hasCookie) {
            ctx.response().addCookie(
                io.vertx.core.http.Cookie.cookie(SESSION_COOKIE_NAME, token)
                    .setHttpOnly(true)
                    .setSecure(true)
                    .setSameSite(io.vertx.core.http.CookieSameSite.STRICT)
                    .setPath("/")
            )
        }

        ctx.next()
    }
}

@ApplicationScoped
class GuestTokenConsumeRoute @Inject constructor(
    private val filter: GuestTokenConsumeFilter
) {

    fun register(@Observes router: io.vertx.ext.web.Router) {
        router.route().handler(filter::handle)
    }
}
