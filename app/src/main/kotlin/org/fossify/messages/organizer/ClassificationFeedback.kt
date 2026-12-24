package org.fossify.messages.organizer

/** Where a future self-hosted backend would plug in. Nothing is sent anywhere today. */
fun interface ClassificationFeedback {
    fun report(preview: String, predicted: OrganizerFolder, corrected: OrganizerFolder)

    companion object {
        val NONE = ClassificationFeedback { _, _, _ -> }
    }
}
