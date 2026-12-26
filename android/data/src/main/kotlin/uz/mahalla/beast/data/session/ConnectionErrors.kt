package uz.mahalla.beast.data.session

import uz.mahalla.beast.core.common.AppErrorKey

/**
 * Failures that mean "no connection right now". UNAUTHORIZED is here because an offline device cannot refresh an
 * expired token; when the account has really been signed out, the session state says so on its own.
 */
internal val CONNECTION_ERRORS = setOf(AppErrorKey.NETWORK, AppErrorKey.TIMEOUT, AppErrorKey.UNAUTHORIZED)
