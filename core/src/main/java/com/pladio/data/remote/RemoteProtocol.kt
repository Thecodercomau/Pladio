package com.pladio.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * (see [RemoteInvite]) talk over the home network, each message sealed with the key made at
 * pairing; this file is what they say to each other.
 */
object RemoteProtocol {
    /** Bumped when a message changes in a way an older app can't read. */
    const val VERSION = 1

    const val SERVICE_TYPE = "_pladio-tv._tcp."

    const val DEFAULT_PORT = 47731
}

/** A button on the remote. */
@Serializable
enum class RemoteKey { UP, DOWN, LEFT, RIGHT, OK, BACK, HOME, PLAY_PAUSE, NEXT, PREVIOUS, FORWARD, REWIND, VOLUME_UP, VOLUME_DOWN, MUTE }

@Serializable
sealed interface RemoteMessage {
    // ---- From the phone ----

    @Serializable @SerialName("hello") data class Hello(val name: String, val version: Int = RemoteProtocol.VERSION) : RemoteMessage

    /** Sent every few seconds, so each side notices when the other has gone. */
    @Serializable @SerialName("ping") data class Ping(val at: Long = 0) : RemoteMessage

    @Serializable @SerialName("move") data class Move(val dx: Float, val dy: Float) : RemoteMessage

    /** A click where the cursor is. */
    @Serializable @SerialName("click") data class Click(val double: Boolean = false) : RemoteMessage

    /** The button held down ([down]) or let go, for dragging. */
    @Serializable @SerialName("press") data class Press(val down: Boolean) : RemoteMessage

    /**
     * Scrolling under the cursor: how far two fingers moved on the trackpad, in dp. The content
     * follows the fingers, as on a phone, so fingers moving down ([dy] positive) bring the earlier
     * part of the page into view. A phone that scrolls the other way sends the opposite sign.
     */
    @Serializable @SerialName("scroll") data class Scroll(val dx: Float, val dy: Float) : RemoteMessage

    /** A remote button; [repeat] when it is being held. */
    @Serializable @SerialName("key") data class Key(val key: RemoteKey, val repeat: Boolean = false) : RemoteMessage

    @Serializable @SerialName("text") data class Text(val text: String) : RemoteMessage

    /** Show or hide the cursor (shown when the trackpad opens, hidden when the buttons do). */
    @Serializable @SerialName("cursor") data class Cursor(val shown: Boolean) : RemoteMessage

    /**
     * of it each time, so the last one sent is what the field holds. [submit] runs it (Enter).
     */
    @Serializable @SerialName("edit") data class Edit(val text: String, val submit: Boolean = false) : RemoteMessage


    @Serializable @SerialName("welcome") data class Welcome(val tv: String, val version: Int = RemoteProtocol.VERSION) : RemoteMessage

    /** What is playing, for the phone's remote to show. [volume] is 0 to 100. */
    @Serializable @SerialName("now")
    data class Now(
        val title: String? = null,
        val artist: String? = null,
        val artworkUrl: String? = null,
        val playing: Boolean = false,
        val positionMs: Long = 0,
        val durationMs: Long = 0,
        val volume: Int = 0,
    ) : RemoteMessage

    /**
     * itself, and to a phone that connects while a field has the focus. An older phone doesn't
     * know it and skips it (an unknown message is read as nothing, not an error).
     */
    @Serializable @SerialName("field")
    data class Field(val focused: Boolean, val text: String = "", val hint: String? = null) : RemoteMessage

    // ---- Pairing, only ever sent under a one-time invite's token ----

    @Serializable @SerialName("pair") data class PairRequest(val name: String) : RemoteMessage

    /** The key this phone will use from now on, and the id that says which one it is. */
    @Serializable @SerialName("granted") data class PairGranted(val id: String, val key: String, val tvId: String) : RemoteMessage
}

internal object RemoteCodec {
    private val json = Json { classDiscriminator = "t"; ignoreUnknownKeys = true }

    fun encode(message: RemoteMessage): String = json.encodeToString(RemoteMessage.serializer(), message)

    /** The message, or null when it's one this version of the app doesn't know (a newer app's). */
    fun decode(text: String): RemoteMessage? = try {
        json.decodeFromString(RemoteMessage.serializer(), text)
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}
