package com.test.compose.adslibrary.ui.pip

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.monetize.kit.sdk.core.utils.adtype.PipAdConfig
import io.monetize.kit.sdk.core.utils.adtype.PipAdPosition
import io.monetize.kit.sdk.core.utils.adtype.PipAdScope
import io.monetize.kit.sdk.core.utils.callbacks.AdCallBack
import io.monetize.kit.sdk.core.utils.init.AdKit
import io.monetize.kit.sdk.presentation.ui.pip.AdKitPictureInPictureAd

// Shown while the composable is on this screen; hidden when the user leaves it
private val screenPipConfig = PipAdConfig(placementKey = "pip_ad", scope = PipAdScope.SCREEN,
    position = PipAdPosition.BOTTOM_RIGHT,)

// Stays while the user moves between screens, until Hide or the user closes it
private val appPipConfig = PipAdConfig(
    placementKey = "pip_ad",
    position = PipAdPosition.TOP_RIGHT,
    scope = PipAdScope.APPLICATION,
)

@Composable
fun PipAdScreen() {
    val activity = LocalActivity.current as Activity
    var showOnThisScreen by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("No ad shown") }

    val adCallBack = remember {
        object : AdCallBack {
            override fun onAdFailed(reason: String) {
                status = "Failed: $reason"
            }

            override fun onAdShow() {
                status = "Ad shown (impression)"
            }

            override fun onAdClick() {
                status = "Ad clicked"
            }
        }
    }

    if (showOnThisScreen) {
        AdKitPictureInPictureAd(
            pipAdConfig = screenPipConfig,
            adCallBack = adCallBack,
            onAdHidden = {
                showOnThisScreen = false
                status = "Hidden"
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Picture-in-Picture Ad", style = MaterialTheme.typography.titleLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            Button(onClick = {
                status = "Loading..."
                showOnThisScreen = true
            }) { Text("Show on this screen") }
            Button(onClick = {
                showOnThisScreen = false
                status = "Loading..."
                AdKit.pipAdHelper.show(activity, appPipConfig, adCallBack) { status = "Hidden" }
            }) { Text("Show in whole app") }
            OutlinedButton(onClick = {
                showOnThisScreen = false
                AdKit.pipAdHelper.hide()
                status = "Hidden"
            }) { Text("Hide") }
        }
        Text(status, style = MaterialTheme.typography.bodyMedium)

        // Content for the floating ad to sit on top of
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(top = 12.dp)
        ) {
            items((1..30).toList()) { i ->
                Text(
                    "Paragraph $i. The picture-in-picture ad floats over content like articles, feeds or " +
                            "gameplay. The user can drag it to another corner or close it.",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}
