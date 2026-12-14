package dk.foss.marvin.assist

import android.service.voice.VoiceInteractionService

/**
 * Marks Marvin as an available "digital assistant" the user can select in
 * Settings → Default apps. The real work happens in the session below.
 */
class MarvinInteractionService : VoiceInteractionService()
