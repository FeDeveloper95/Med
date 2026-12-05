package com.fedeveloper95.med.services

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.NoDataComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.SmallImage
import androidx.wear.watchface.complications.data.SmallImageComplicationData
import androidx.wear.watchface.complications.data.SmallImageType
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.fedeveloper95.med.MainActivity
import com.fedeveloper95.med.R

class ComplicationIcon : SuspendingComplicationDataSourceService() {

    override fun getPreviewData(type: ComplicationType): ComplicationData? = build(type)

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? =
        build(request.complicationType) ?: NoDataComplicationData()

    private fun build(type: ComplicationType): ComplicationData? {
        if (type != ComplicationType.SMALL_IMAGE) return null

        val icon = Icon.createWithResource(this, R.drawable.ic_complication_med)
        val tapAction = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return SmallImageComplicationData.Builder(
            SmallImage.Builder(icon, SmallImageType.ICON).setAmbientImage(icon).build(),
            PlainComplicationText.Builder(getString(R.string.app_name)).build()
        ).setTapAction(tapAction).build()
    }
}