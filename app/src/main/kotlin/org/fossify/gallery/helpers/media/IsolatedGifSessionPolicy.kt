package org.fossify.gallery.helpers.media

/**
 * A GIF session lives only as long as the isolated decoder connection it was opened in. When the
 * app is backgrounded that connection is released and the process (with every session) dies, so
 * restarting the old drawable would only produce failing frame fetches. Kept as an extension to
 * avoid growing the `Drawable` class beyond the static-analysis function limit.
 */
internal fun IsolatedGifDrawable.isSessionCurrent(): Boolean =
    meta.sessionEpoch == IsolatedServiceBridge.connectionEpoch(meta.channel)
