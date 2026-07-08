package com.steptracker.util

import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager

/**
 * Plays the device's default notification sound for the goal-reached
 * celebration. Uses the system sound rather than a bundled audio asset so
 * there's nothing to ship, license, or keep in sync with device volume/DND
 * settings — it behaves exactly like every other notification sound already
 * on the phone.
 */
object AchievementSound {
    fun play(context: Context) {
        runCatching {
            val uri = RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val ringtone = RingtoneManager.getRingtone(context, uri) ?: return
            ringtone.audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            ringtone.play()
        }
    }
}
