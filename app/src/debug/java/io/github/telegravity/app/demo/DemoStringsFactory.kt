package io.github.telegravity.app.demo

import android.content.Context
import io.github.telegravity.app.R

/** Reads the demo fixture text from the debug-only string resources. */
internal object DemoStringsFactory {

    fun from(context: Context): DemoStrings = DemoStrings(
        channelTitle = context.getString(R.string.demo_channel_title),
        groupTitle = context.getString(R.string.demo_group_title),
        privateTitle = context.getString(R.string.demo_private_title),
        mediaTitle = context.getString(R.string.demo_media_title),
        archiveTitle = context.getString(R.string.demo_archive_title),
        watchFolder = context.getString(R.string.demo_watch_folder),
        socialFolder = context.getString(R.string.demo_social_folder),
        channelMessages = listOf(
            context.getString(R.string.demo_channel_message_1),
            context.getString(R.string.demo_channel_message_2),
            context.getString(R.string.demo_channel_message_3)
        ),
        groupMessages = listOf(
            context.getString(R.string.demo_group_message_1),
            context.getString(R.string.demo_group_message_2)
        ),
        privateMessages = listOf(
            context.getString(R.string.demo_private_message_1),
            context.getString(R.string.demo_private_message_2)
        ),
        archiveMessages = listOf(context.getString(R.string.demo_archive_message)),
        mediaText = context.getString(R.string.demo_media_text),
        videoCaption = context.getString(R.string.demo_video_caption),
        photoCaption = context.getString(R.string.demo_photo_caption),
        audioCaption = context.getString(R.string.demo_audio_caption),
        documentCaption = context.getString(R.string.demo_document_caption),
        accountNameFormat = context.getString(R.string.demo_account_name)
    )
}
